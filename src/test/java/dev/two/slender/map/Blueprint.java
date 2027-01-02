package dev.two.slender.map;

import dev.two.slender.map.schem.Schematic;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.DyeColor;
import org.bukkit.Material;

/** Una obra sin servidor: recibe lo mismo que el mundo y lo guarda, para mirar lo construido tal cual quedaría. */
public final class Blueprint extends Builder {
    /** Lo construido, en coordenadas de quien lo mira: x de 0 a W, y de LOW a LOW + H, z de 0 a L. */
    public static final class World {
        public static final int W = 420;
        public static final int H = 56;
        public static final int L = 460;
        public static final int LOW = -12;
        private final short[] cells = new short[W * H * L];
        private final List<String> palette = new ArrayList<>(List.of("minecraft:air"));
        private final Map<String, Short> index = new HashMap<>(Map.of("minecraft:air", (short) 0));
        public final Map<BlockPos, List<String>> signs = new HashMap<>();
        public final List<BlockPos> outside = new ArrayList<>();

        private static int at(int x, int y, int z) {
            return x >= 0 && x < W && z >= 0 && z < L && y >= LOW && y < LOW + H ? ((y - LOW) * L + z) * W + x : -1;
        }

        public String state(int x, int y, int z) {
            int i = at(x, y, z);
            return i < 0 ? "minecraft:air" : this.palette.get(this.cells[i]);
        }

        /** El número del bloque en la paleta: para mirar millones de celdas sin comparar textos. */
        public int id(int x, int y, int z) {
            int i = at(x, y, z);
            return i < 0 ? 0 : this.cells[i];
        }

        public List<String> palette() {
            return this.palette;
        }

        void put(int x, int y, int z, String state) {
            String s = state.contains(":") ? state : "minecraft:" + state;
            int i = at(x, y, z);
            if (i < 0) {
                this.outside.add(new BlockPos(x, y, z));
                return;
            }
            this.cells[i] = this.index.computeIfAbsent(s, k -> {
                this.palette.add(k);
                return (short) (this.palette.size() - 1);
            });
            if (!this.signs.isEmpty()) {
                this.signs.remove(new BlockPos(x, y, z));
            }
        }

        /** Una huella de todo lo construido: cambia si cambia un solo bloque o una palabra de un cartel. */
        public String print() {
            int[] hash = this.palette.stream().mapToInt(String::hashCode).toArray();
            long h = 7;
            long n = 0;
            for (int i = 0; i < this.cells.length; i++) {
                if (this.cells[i] != 0 && !this.palette.get(this.cells[i]).equals("minecraft:air")) {
                    h = h * 1099511628211L + i * 31L + hash[this.cells[i]];
                    n++;
                }
            }
            long s = 0;
            for (Map.Entry<BlockPos, List<String>> e : this.signs.entrySet()) {
                s += (e.getKey().hashCode() * 1000003L) ^ e.getValue().hashCode();
            }
            return n + " bloques " + Long.toHexString(h) + ", " + this.signs.size() + " carteles " + Long.toHexString(s);
        }
    }

    public final World world;

    public Blueprint(World world, int ox, int oy, int oz, Random random) {
        super(new BlockQueue(), ox, oy, oz, random);
        this.world = world;
    }

    /** La misma semilla con la que BuildManager construye ese mapa. */
    public static Random random(String id) {
        return new Random(seed(id));
    }

    public static long seed(String id) {
        return (long) id.hashCode() * 31L + 1234L;
    }

    @Override
    public Builder shifted(int dx, int dy, int dz) {
        return new Blueprint(this.world, this.ox + dx, this.oy + dy, this.oz + dz, this.rnd);
    }

    @Override
    public void paste(Schematic s, int x, int y, int z) {
        for (int i = 0; i < s.size(); i++) {
            int p = s.paletteAt(i);
            if (!s.paletteIsAir(p)) {
                int layer = s.width() * s.length();
                this.set(x + i % s.width(), y + i / layer, z + i % layer / s.width(), s.palette().get(p));
            }
        }
    }

    @Override
    public void set(int x, int y, int z, Material block) {
        this.set(x, y, z, block.name().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public void set(int x, int y, int z, String block) {
        this.world.put(this.ox + x, this.oy + y, this.oz + z, block);
    }

    @Override
    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, Material block) {
        this.fill(x1, y1, z1, x2, y2, z2, block.name().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    this.set(x, y, z, block);
                }
            }
        }
    }

    @Override
    public void flood(Zone box, List<BlockPos> from) {
        Zone at = new Zone(this.abs(box.min().x(), box.min().y(), box.min().z()), this.abs(box.max().x(), box.max().y(), box.max().z()));
        new Flood(new Flood.Cells() {
            @Override
            public String state(int x, int y, int z) {
                return Blueprint.this.world.state(x, y, z);
            }

            @Override
            public void set(int x, int y, int z, String state) {
                Blueprint.this.world.put(x, y, z, state);
            }
        }, at, from.stream().map(p -> this.abs(p.x(), p.y(), p.z())).toList()).run(Integer.MAX_VALUE);
    }

    @Override
    public void sign(int x, int y, int z, String facing, DyeColor color, String... lines) {
        this.sign(x, y, z, "dark_oak_wall_sign[facing=" + facing + "]", color, List.of(lines));
    }

    @Override
    public void sign(int x, int y, int z, String state, DyeColor color, List<String> lines) {
        this.set(x, y, z, state);
        this.world.signs.put(new BlockPos(this.ox + x, this.oy + y, this.oz + z), List.copyOf(lines));
    }
}
