package dev.two.slender.map;

import dev.two.slender.map.schem.Schematic;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Random;
import net.kyori.adventure.text.Component;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;

public final class BlockQueue {
    private static final int CHUNK = 4096;
    private final ArrayDeque<Job> jobs = new ArrayDeque<>();
    private Placement current;
    private long total;
    private long done;

    public void set(int x, int y, int z, BlockData block) {
        if (this.current == null || this.current.size == 4096) {
            this.current = new Placement();
            this.jobs.add(this.current);
        }

        this.current.add(x, y, z, block);
        ++this.total;
    }

    public void add(Job job, long cost) {
        this.current = null;
        this.jobs.add(job);
        this.total += cost;
    }

    public boolean tick(World world, int maxBlocks, long maxNanos) {
        Budget budget = new Budget(System.nanoTime() + maxNanos, maxBlocks);

        while(!this.jobs.isEmpty() && !budget.spent()) {
            Job peek = this.jobs.peek();
            if (peek.run(world, budget)) {
                this.jobs.poll();
            }
        }

        this.done += (long)budget.used;
        return this.jobs.isEmpty();
    }

    public double progress() {
        return this.total == 0L ? 1.0 : Math.min(1.0, (double)this.done / (double)this.total);
    }

    /** Trabajo de una sola vez sobre el mundo (carteles, estandartes, cuadros…), después de los bloques encolados antes. */
    public static Job worldJob(java.util.function.Consumer<World> action) {
        return (world, budget) -> {
            budget.use(1);
            action.accept(world);
            return true;
        };
    }

    public static Job clearJob(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2) {
        return new Job() {
            int x = x1;
            int y = y1;
            int z = z1;
            boolean entitiesCleared;
            int checks;

            public boolean run(World world, Budget budget) {
                if (!this.entitiesCleared) {
                    for (Entity entity : world.getNearbyEntities(new BoundingBox((double)x1, (double)y1, (double)z1, (double)(x2 + 1), (double)(y2 + 1), (double)(z2 + 1)))) {
                        if (!(entity instanceof Player)) {
                            entity.remove();
                        }
                    }

                    this.entitiesCleared = true;
                }

                while(!budget.spent()) {
                    Block blockAt = world.getBlockAt(this.x, this.y, this.z);
                    if (!blockAt.getType().isAir()) {
                        blockAt.setType(Material.AIR, false);
                        budget.use(1);
                    }

                    if (++this.checks % 64 == 0) {
                        budget.use(1);
                    }

                    if (++this.y > y2) {
                        this.y = y1;
                        if (++this.z > z2) {
                            this.z = z1;
                            if (++this.x > x2) {
                                return true;
                            }
                        }
                    }
                }

                return false;
            }
        };
    }

    public static Job schematicJob(final Schematic schematic, final BlockData[] palette, final int x, final int y, final int z) {
        return new Job() {
            int i;
            int skipped;
            final int w = schematic.width();
            final int layer = schematic.width() * schematic.length();
            final int n = schematic.size();

            public boolean run(World world, Budget budget) {
                for(; this.i < this.n && !budget.spent(); ++this.i) {
                    BlockData data = palette[schematic.paletteAt(this.i)];
                    if (data != null) {
                        int i = this.i / this.layer;
                        int n = this.i - i * this.layer;
                        int n2 = n / this.w;
                        int n3 = n - n2 * this.w;
                        world.getBlockAt(x + n3, y + i, z + n2).setBlockData(data, false);
                        budget.use(1);
                    } else if (++this.skipped % 512 == 0) {
                        budget.use(1);
                    }
                }

                return this.i >= this.n;
            }
        };
    }

    /** El agua, por tandas: cada una sigue donde se quedó la anterior. Lee el mundo, así que va después de lo que la para. */
    public static Job floodJob(Zone box, List<BlockPos> from, java.util.function.Function<String, BlockData> data) {
        return new Job() {
            private static final int BATCH = 64;
            Flood flood;

            public boolean run(World world, Budget budget) {
                if (this.flood == null) {
                    this.flood = new Flood(new Flood.Cells() {
                        @Override
                        public String state(int x, int y, int z) {
                            Block b = world.getBlockAt(x, y, z);
                            return b.getType() == Material.AIR ? "minecraft:air" : b.getBlockData().getAsString();
                        }

                        @Override
                        public void set(int x, int y, int z, String state) {
                            world.getBlockAt(x, y, z).setBlockData(data.apply(state), false);
                        }
                    }, box, from);
                }
                while (!budget.spent()) {
                    if (this.flood.run(BATCH)) {
                        return true;
                    }
                    budget.use(BATCH);
                }
                return false;
            }
        };
    }

    public static Job treeJob(int x, int y, int z, TreeType type, long seed) {
        return (world, budget) -> {
            budget.use(60);
            Random random = new Random(seed);
            if (world.generateTree(new Location(world, (double)x, (double)y, (double)z), random, type)) {
                return true;
            } else {
                int n = 6 + random.nextInt(4);
                BlockData blockData = Material.SPRUCE_LOG.createBlockData();
                BlockData data = Material.SPRUCE_LEAVES.createBlockData((data2) -> {
                    ((Leaves)data2).setPersistent(true);
                });

                int n2;
                for(n2 = 0; n2 < n; ++n2) {
                    world.getBlockAt(x, y + n2, z).setBlockData(blockData, false);
                }

                for(n2 = 3; n2 <= n; ++n2) {
                    int n3 = Math.max(0, (n - n2) / 2);

                    for(int j = -n3; j <= n3; ++j) {
                        for(int k = -n3; k <= n3; ++k) {
                            if ((j != 0 || k != 0) && Math.abs(j) + Math.abs(k) <= n3 + 1) {
                                Block blockAt = world.getBlockAt(x + j, y + n2, z + k);
                                if (blockAt.getType().isAir()) {
                                    blockAt.setBlockData(data, false);
                                }
                            }
                        }
                    }
                }

                world.getBlockAt(x, y + n, z).setBlockData(data, false);
                return true;
            }
        };
    }

    public static Job signJob(int x, int y, int z, BlockData block, List<String> lines, DyeColor color) {
        return (world, budget) -> {
            budget.use(1);
            Block blockAt = world.getBlockAt(x, y, z);
            blockAt.setBlockData(block, false);
            BlockState state = blockAt.getState();
            if (state instanceof Sign sign) {
                SignSide side = sign.getSide(Side.FRONT);

                for(int i = 0; i < 4 && i < lines.size(); ++i) {
                    side.line(i, Component.text(lines.get(i)));
                }

                side.setColor(color);
                side.setGlowingText(true);
                sign.setWaxed(true);
                sign.update(true, false);
            }

            return true;
        };
    }

    private static final class Placement implements Job {
        final int[] xs = new int[4096];
        final int[] ys = new int[4096];
        final int[] zs = new int[4096];
        final BlockData[] data = new BlockData[4096];
        int size;
        int idx;

        void add(int n, int n2, int n3, BlockData data) {
            this.xs[this.size] = n;
            this.ys[this.size] = n2;
            this.zs[this.size] = n3;
            this.data[this.size] = data;
            ++this.size;
        }

        public boolean run(World world, Budget budget) {
            while(this.idx < this.size && !budget.spent()) {
                world.getBlockAt(this.xs[this.idx], this.ys[this.idx], this.zs[this.idx]).setBlockData(this.data[this.idx], false);
                ++this.idx;
                budget.use(1);
            }

            return this.idx >= this.size;
        }
    }

    public static final class Budget {
        private final long deadline;
        private final int maxBlocks;
        private int used;

        Budget(long deadline, int maxBlocks) {
            this.deadline = deadline;
            this.maxBlocks = maxBlocks;
        }

        public void use(int n) {
            this.used += n;
        }

        public boolean spent() {
            return this.used >= this.maxBlocks || System.nanoTime() >= this.deadline;
        }
    }

    public interface Job {
        boolean run(World world, Budget budget);
    }
}
