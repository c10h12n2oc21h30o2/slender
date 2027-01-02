package dev.two.slender.map;

import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * El agua de la laguna: desde unas casillas de fuera llena todo a lo que llega dentro de una caja. La paran las paredes, las puertas
 * y los cristales; las rejas, no: se quedan anegadas. Se puede ir haciendo por partes. Puro.
 */
public final class Flood {
    /** El mundo que se inunda: cada bloque, con su estado. */
    public interface Cells {
        String state(int x, int y, int z);

        void set(int x, int y, int z, String state);
    }

    enum Kind { EMPTY, POROUS, SHUT }

    public static final String WATER = "minecraft:water";
    private static final Set<String> GIVES_WAY = Set.of("air", "cave_air", "void_air", "light", "water", "short_grass", "tall_grass", "fern", "large_fern",
            "dead_bush", "bush", "firefly_bush", "leaf_litter", "sugar_cane", "seagrass");
    private static final List<String> SOAKS = List.of("iron_bars", "_fence", "_leaves", "_slab", "_stairs", "_sign", "_chain", "chain", "lantern", "ladder",
            "_candle", "candle", "lightning_rod", "scaffolding", "_trapdoor");

    /** Se llaman farol y son bloques enteros. */
    private static final Set<String> WHOLE = Set.of("sea_lantern", "jack_o_lantern");

    private final Cells cells;
    private final Zone box;
    private final int w;
    private final int l;
    private final Map<String, Kind> kinds = new HashMap<>();
    private final BitSet seen;
    private int[] pending = new int[1024];
    private int count;

    public Flood(Cells cells, Zone box, List<BlockPos> from) {
        this.cells = cells;
        this.box = box;
        this.w = box.max().x() - box.min().x() + 1;
        this.l = box.max().z() - box.min().z() + 1;
        this.seen = new BitSet(this.w * this.l * (box.max().y() - box.min().y() + 1));
        for (BlockPos p : from) {
            this.reach(p.x(), p.y(), p.z());
        }
    }

    static Kind kind(String state) {
        int cut = state.indexOf('[');
        String name = (cut < 0 ? state : state.substring(0, cut)).replace("minecraft:", "");
        if (GIVES_WAY.contains(name)) {
            return Kind.EMPTY;
        }
        return !state.contains("type=double") && !WHOLE.contains(name) && SOAKS.stream().anyMatch(name::endsWith) ? Kind.POROUS : Kind.SHUT;
    }

    private static String soaked(String state) {
        if (state.contains("waterlogged=")) {
            return state.replace("waterlogged=false", "waterlogged=true");
        }
        return state.endsWith("]") ? state.substring(0, state.length() - 1) + ",waterlogged=true]" : state + "[waterlogged=true]";
    }

    /** Sigue desde donde iba, como mucho esas casillas. @return si ya no queda nada por llenar */
    public boolean run(int most) {
        for (int n = 0; n < most && this.count > 0; n++) {
            int i = this.pending[--this.count];
            int x = this.box.min().x() + i % this.w;
            int z = this.box.min().z() + i / this.w % this.l;
            int y = this.box.min().y() + i / this.w / this.l;
            this.reach(x + 1, y, z);
            this.reach(x - 1, y, z);
            this.reach(x, y, z + 1);
            this.reach(x, y, z - 1);
            this.reach(x, y + 1, z);
            this.reach(x, y - 1, z);
        }
        return this.count == 0;
    }

    private void reach(int x, int y, int z) {
        BlockPos a = this.box.min();
        BlockPos b = this.box.max();
        if (x < a.x() || x > b.x() || y < a.y() || y > b.y() || z < a.z() || z > b.z()) {
            return;
        }
        int i = ((y - a.y()) * this.l + z - a.z()) * this.w + x - a.x();
        if (this.seen.get(i)) {
            return;
        }
        this.seen.set(i);
        String state = this.cells.state(x, y, z);
        Kind kind = this.kinds.computeIfAbsent(state, Flood::kind);
        if (kind == Kind.SHUT) {
            return;
        }
        this.cells.set(x, y, z, kind == Kind.POROUS ? soaked(state) : WATER);
        if (y == b.y() && this.cells.state(x, y + 1, z).contains("half=upper") && state.contains("half=lower")) {
            this.cells.set(x, y + 1, z, "minecraft:air");
        }
        if (this.count == this.pending.length) {
            this.pending = Arrays.copyOf(this.pending, this.count * 2);
        }
        this.pending[this.count++] = i;
    }
}
