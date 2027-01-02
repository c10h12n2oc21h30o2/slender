package dev.two.slender.map;

import dev.two.slender.map.schem.Schematic;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.block.data.BlockData;

public class Builder {
    private final BlockQueue q;
    public final int ox;
    public final int oy;
    public final int oz;
    public final Random rnd;
    private final Map<String, BlockData> byString = new HashMap<>();
    private final Map<Material, BlockData> byMaterial = new EnumMap<>(Material.class);

    public Builder(BlockQueue q, int ox, int oy, int oz, Random random) {
        this.q = q;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.rnd = random;
    }

    public Builder shifted(int dx, int dy, int dz) {
        return new Builder(this.q, this.ox + dx, this.oy + dy, this.oz + dz, this.rnd);
    }

    public void paste(Schematic schematic, int x, int y, int z) {
        BlockData[] palette = new BlockData[schematic.palette().size()];

        for(int i = 0; i < palette.length; ++i) {
            if (!schematic.paletteIsAir(i)) {
                palette[i] = this.data(schematic.palette().get(i));
            }
        }

        this.q.add(BlockQueue.schematicJob(schematic, palette, this.ox + x, this.oy + y, this.oz + z), (long)schematic.solidCount());
    }

    /** Aplica los extras de un schematic pegado en (dx, dy, dz) relativo a este builder. Un fallo se avisa y se sigue. */
    public void extras(dev.two.slender.map.schem.SchematicExtras e, int dx, int dy, int dz) {
        int bx = this.ox + dx;
        int by = this.oy + dy;
        int bz = this.oz + dz;
        for (dev.two.slender.map.schem.SchematicExtras.SignText s : e.signs()) {
            this.q.add(BlockQueue.worldJob(w -> safely("cartel", () -> ExtrasApplier.sign(w, bx, by, bz, s))), 1L);
        }
        for (dev.two.slender.map.schem.SchematicExtras.BannerData b : e.banners()) {
            this.q.add(BlockQueue.worldJob(w -> safely("estandarte", () -> ExtrasApplier.banner(w, bx, by, bz, b))), 1L);
        }
        for (dev.two.slender.map.schem.SchematicExtras.HeadData h : e.heads()) {
            this.q.add(BlockQueue.worldJob(w -> safely("cabeza", () -> ExtrasApplier.head(w, bx, by, bz, h))), 1L);
        }
        for (dev.two.slender.map.schem.SchematicExtras.PaintingData p : e.paintings()) {
            this.q.add(BlockQueue.worldJob(w -> safely("cuadro", () -> ExtrasApplier.painting(w, bx, by, bz, p))), 1L);
        }
    }

    /** Bloque de adorno sin colisión (BlockDisplay) en (x, y, z), con una etiqueta de scoreboard. Bedrock no lo ve. */
    public void display(int x, int y, int z, String blockState, String tag) {
        org.bukkit.block.data.BlockData d = this.data(blockState);
        int ax = this.ox + x;
        int ay = this.oy + y;
        int az = this.oz + z;
        this.q.add(BlockQueue.worldJob(w -> safely("bloque decorativo", () -> w.spawn(new org.bukkit.Location(w, ax, ay, az),
                org.bukkit.entity.BlockDisplay.class, e -> {
                    e.setBlock(d);
                    e.addScoreboardTag(tag);
                    e.setPersistent(true);
                }))), 1L);
    }

    private static void safely(String what, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException ex) {
            LOG.warning("No se pudo poner un " + what + ": " + ex.getMessage());
        }
    }

    public BlockData data(String state) {
        String text = state.contains(":") ? state : "minecraft:" + state;
        return this.byString.computeIfAbsent(text, s -> SafeBlockData.resolve(s, Bukkit::createBlockData,
                Material.STONE.createBlockData(), WARNED, msg -> LOG.warning(msg)));
    }

    private static final java.util.Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger("Slender");

    public BlockData data(Material state) {
        return this.byMaterial.computeIfAbsent(state, Material::createBlockData);
    }

    public void set(int x, int y, int z, BlockData block) {
        this.q.set(this.ox + x, this.oy + y, this.oz + z, block);
    }

    public void set(int x, int y, int z, Material block) {
        this.set(x, y, z, this.data(block));
    }

    public void set(int x, int y, int z, String block) {
        this.set(x, y, z, this.data(block));
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockData block) {
        for(int x = Math.min(x1, x2); x <= Math.max(x1, x2); ++x) {
            for(int y = Math.min(y1, y2); y <= Math.max(y1, y2); ++y) {
                for(int z = Math.min(z1, z2); z <= Math.max(z1, z2); ++z) {
                    this.set(x, y, z, block);
                }
            }
        }

    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, Material block) {
        this.fill(x1, y1, z1, x2, y2, z2, this.data(block));
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        this.fill(x1, y1, z1, x2, y2, z2, this.data(block));
    }

    public void air(int x1, int y1, int z1, int x2, int y2, int z2) {
        this.fill(x1, y1, z1, x2, y2, z2, Material.AIR);
    }

    public void walls(int x1, int y1, int z1, int x2, int y2, int z2, Material block) {
        int x = Math.min(x1, x2);
        int n = Math.max(x1, x2);
        int z = Math.min(z1, z2);
        int z3 = Math.max(z1, z2);

        for(int y = Math.min(y1, y2); y <= Math.max(y1, y2); ++y) {
            int x3;
            for(x3 = x; x3 <= n; ++x3) {
                this.set(x3, y, z, block);
                this.set(x3, y, z3, block);
            }

            for(x3 = z; x3 <= z3; ++x3) {
                this.set(x, y, x3, block);
                this.set(n, y, x3, block);
            }
        }

    }

    public void wallsMixed(int x1, int y1, int z1, int x2, int y2, int z2, Material... blocks) {
        int x = Math.min(x1, x2);
        int n = Math.max(x1, x2);
        int z = Math.min(z1, z2);
        int z3 = Math.max(z1, z2);

        for(int y = Math.min(y1, y2); y <= Math.max(y1, y2); ++y) {
            int x3;
            for(x3 = x; x3 <= n; ++x3) {
                this.set(x3, y, z, this.pick(blocks));
                this.set(x3, y, z3, this.pick(blocks));
            }

            for(x3 = z; x3 <= z3; ++x3) {
                this.set(x, y, x3, this.pick(blocks));
                this.set(n, y, x3, this.pick(blocks));
            }
        }

    }

    public void room(int x1, int y1, int z1, int x2, int y2, int z2, Material floor, Material wall, Material ceiling) {
        this.fill(x1, y1, z1, x2, y1, z2, wall);
        this.fill(x1, y2, z1, x2, y2, z2, ceiling);
        this.walls(x1, y1 + 1, z1, x2, y2 - 1, z2, floor);
        this.air(Math.min(x1, x2) + 1, y1 + 1, Math.min(z1, z2) + 1, Math.max(x1, x2) - 1, y2 - 1, Math.max(z1, z2) - 1);
    }

    public void cylinder(int x, int y, int z, double radius, int height, Material block, boolean hollow) {
        int n = (int)Math.ceil(radius);

        for(int i = -n; i <= n; ++i) {
            for(int j = -n; j <= n; ++j) {
                double d = Math.sqrt((double)(i * i + j * j));
                if (!(d > radius + 0.3) && (!hollow || !(d < radius - 0.7))) {
                    for(int k = 0; k < height; ++k) {
                        this.set(x + i, y + k, z + j, block);
                    }
                }
            }
        }

    }

    public void path(int x1, int z1, int x2, int z2, int y, Material... blocks) {
        double length = (double)(x2 - x1);
        double d = (double)(z2 - z1);
        int n = (int)Math.max(Math.abs(length), Math.abs(d));
        double d2 = 0.0;

        for(int i = 0; i <= n; ++i) {
            double d3 = n == 0 ? 0.0 : (double)i / (double)n;
            d2 = Math.max(-2.5, Math.min(2.5, d2 + (this.rnd.nextDouble() - 0.5) * 0.6));
            int x = (int)Math.round(x1 + length * d3 + (Math.abs(d) > Math.abs(length) ? d2 : 0.0));
            int z = (int)Math.round(z1 + d * d3 + (Math.abs(length) >= Math.abs(d) ? d2 : 0.0));

            for(int j = -y / 2; j <= y / 2; ++j) {
                for(int k = -y / 2; k <= y / 2; ++k) {
                    this.set(x + j, 0, z + k, (Material)(this.pick(blocks)));
                }
            }
        }

    }

    public void tree(int x, int y, int z, TreeType type) {
        this.q.add(BlockQueue.treeJob(this.ox + x, this.oy + y, this.oz + z, type, this.rnd.nextLong()), 60L);
    }

    public void clear(int x1, int y1, int z1, int x2, int y2, int z2) {
        long n = (long)(Math.abs(x2 - x1) + 1) * (long)(Math.abs(y2 - y1) + 1) * (long)(Math.abs(z2 - z1) + 1);
        this.q.add(BlockQueue.clearJob(this.ox + Math.min(x1, x2), this.oy + Math.min(y1, y2), this.oz + Math.min(z1, z2), this.ox + Math.max(x1, x2), this.oy + Math.max(y1, y2), this.oz + Math.max(z1, z2)), n / 64L);
    }

    /** Llena de agua la caja desde esos sitios, sobre lo que haya construido hasta ahora (ver {@link Flood}). */
    public void flood(Zone box, List<BlockPos> from) {
        Zone at = new Zone(this.abs(box.min().x(), box.min().y(), box.min().z()), this.abs(box.max().x(), box.max().y(), box.max().z()));
        List<BlockPos> start = from.stream().map(p -> this.abs(p.x(), p.y(), p.z())).toList();
        long cells = (long) (at.max().x() - at.min().x() + 1) * (at.max().y() - at.min().y() + 1) * (at.max().z() - at.min().z() + 1);
        this.q.add(BlockQueue.floodJob(at, start, this::data), cells);
    }

    public void door(int x, int y, int z, String type, String facing) {
        this.set(x, y, z, type + "[facing=" + facing + ",half=lower,hinge=left,open=false]");
        this.set(x, y + 1, z, type + "[facing=" + facing + ",half=upper,hinge=left,open=false]");
    }

    public void stairs(int x, int y, int z, String type, String facing) {
        this.set(x, y, z, type + "[facing=" + facing + ",half=bottom,shape=straight]");
    }

    public void sign(int x, int y, int z, String block, DyeColor color, String... lines) {
        this.q.add(BlockQueue.signJob(this.ox + x, this.oy + y, this.oz + z, this.data("dark_oak_wall_sign[facing=" + block + "]"), List.of(lines), color), 1L);
    }

    /** Un cartel de cualquier madera, con su estado completo. */
    public void sign(int x, int y, int z, String state, DyeColor color, List<String> lines) {
        this.q.add(BlockQueue.signJob(this.ox + x, this.oy + y, this.oz + z, this.data(state), lines, color), 1L);
    }

    public BlockPos abs(int x, int y, int z) {
        return new BlockPos(this.ox + x, this.oy + y, this.oz + z);
    }

    public Loc loc(double x, double y, double z, float yaw) {
        return new Loc(this.ox + x + 0.5, this.oy + y, this.oz + z + 0.5, yaw);
    }

    public PageSpot page(int x, int y, int z, String face, String hint) {
        return new PageSpot(this.abs(x, y, z), face, hint);
    }

    public PageSpot pageOnWall(int x, int y, int z, String face, String hint) {
        byte b = 0;
        byte z2 = 0;
        switch (face) {
            case "NORTH" -> z2 = -1;
            case "SOUTH" -> z2 = 1;
            case "EAST" -> b = 1;
            case "WEST" -> b = -1;
            default -> throw new IllegalArgumentException("facing no válido: " + face);
        }

        this.set(x + b, y, z + z2, Material.AIR);
        return this.page(x + b, y, z + z2, face, hint);
    }

    public boolean chance(double chance) {
        return this.rnd.nextDouble() < chance;
    }

    public int range(int min, int max) {
        return min + this.rnd.nextInt(max - min + 1);
    }

    @SafeVarargs
    public final <T> T pick(T... options) {
        return options[this.rnd.nextInt(options.length)];
    }
}
