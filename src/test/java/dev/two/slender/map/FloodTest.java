package dev.two.slender.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FloodTest {
    private static final Zone BOX = Zone.of(new BlockPos(0, 2, 0), new BlockPos(8, 3, 4));
    private static final List<BlockPos> CORNER = List.of(new BlockPos(0, 2, 0));

    /** Un mundo de aire; lo demás, lo que se diga. */
    private static final class Small implements Flood.Cells {
        final Map<BlockPos, String> world = new HashMap<>();

        Small with(int x, int y, int z, String state) {
            this.world.put(new BlockPos(x, y, z), state);
            return this;
        }

        /** Un muro de lado a lado en x. */
        Small wall(int x, String state) {
            for (int y = 2; y <= 3; y++) {
                for (int z = 0; z <= 4; z++) {
                    this.with(x, y, z, state);
                }
            }
            return this;
        }

        @Override
        public String state(int x, int y, int z) {
            return this.world.getOrDefault(new BlockPos(x, y, z), "minecraft:air");
        }

        @Override
        public void set(int x, int y, int z, String state) {
            this.with(x, y, z, state);
        }

        long water() {
            return this.world.values().stream().filter(s -> s.equals("minecraft:water")).count();
        }
    }

    private static Small flooded(Small w) {
        new Flood(w, BOX, CORNER).run(Integer.MAX_VALUE);
        return w;
    }

    @Test
    void fillsTheBoxAndNotOneBlockMore() {
        Small w = flooded(new Small());
        assertEquals(9 * 2 * 5, w.water());
        assertTrue(w.world.keySet().stream().allMatch(p -> p.y() >= 2 && p.y() <= 3 && p.x() >= 0 && p.x() <= 8));
    }

    @Test
    void glassDoorsAndWallsStopIt() {
        for (String s : List.of("minecraft:white_concrete", "minecraft:glass", "minecraft:glass_pane[east=false,north=true,south=true,waterlogged=false,west=false]",
                "birch_door[facing=east,half=lower,hinge=left,open=false]", "minecraft:barrier", "minecraft:smooth_stone_slab[type=double]")) {
            Small w = flooded(new Small().wall(4, s));
            assertEquals(4 * 2 * 5, w.water(), s);
            assertEquals(s, w.state(4, 2, 2), s);
        }
    }

    /** Las rejas, las losas y las hojas no lo paran: se quedan anegadas, sin perder sus uniones. */
    @Test
    void itGoesThroughBarsAndLeavesThemSoaked() {
        Map<String, String> soaked = Map.of(
                "minecraft:iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]", "minecraft:iron_bars[east=false,north=true,south=true,waterlogged=true,west=false]",
                "minecraft:spruce_fence[north=true,south=true]", "minecraft:spruce_fence[north=true,south=true,waterlogged=true]",
                "minecraft:iron_bars", "minecraft:iron_bars[waterlogged=true]",
                "minecraft:smooth_stone_slab[type=bottom]", "minecraft:smooth_stone_slab[type=bottom,waterlogged=true]",
                "minecraft:oak_leaves[distance=7,persistent=true,waterlogged=false]", "minecraft:oak_leaves[distance=7,persistent=true,waterlogged=true]");
        soaked.forEach((dry, wet) -> {
            Small w = flooded(new Small().wall(4, dry));
            assertEquals(8 * 2 * 5, w.water(), dry);
            assertEquals(wet, w.state(4, 3, 1));
        });
    }

    /** Un farol se anega; una lámpara marina o una calabaza son bloques enteros: con «waterlogged», el servidor no las conoce y pone piedra. */
    @Test
    void wholeBlocksCalledLanternStopIt() {
        assertEquals("minecraft:lantern[hanging=false,waterlogged=true]", flooded(new Small().wall(4, "minecraft:lantern[hanging=false]")).state(4, 3, 1));
        for (String whole : List.of("minecraft:sea_lantern", "minecraft:jack_o_lantern[facing=north]")) {
            Small w = flooded(new Small().wall(4, whole));
            assertEquals(whole, w.state(4, 3, 1));
            assertEquals(4 * 2 * 5, w.water(), whole);
        }
    }

    /** La hierba se va con el agua; de la alta no queda la mitad de arriba flotando. */
    @Test
    void plantsGiveWay() {
        Small w = flooded(new Small().with(3, 2, 2, "minecraft:short_grass").with(5, 3, 2, "minecraft:tall_grass[half=lower]").with(5, 4, 2, "minecraft:tall_grass[half=upper]"));
        assertEquals("minecraft:water", w.state(3, 2, 2));
        assertEquals("minecraft:water", w.state(5, 3, 2));
        assertEquals("minecraft:air", w.state(5, 4, 2));
    }

    @Test
    void bitByBitIsTheSameAsAllAtOnce() {
        Small dry = new Small().wall(4, "minecraft:stone").with(4, 3, 4, "minecraft:air");
        Small one = new Small();
        one.world.putAll(dry.world);
        flooded(one);
        Flood slow = new Flood(dry, BOX, CORNER);
        int turns = 0;
        while (!slow.run(3)) {
            turns++;
        }
        assertEquals(one.world, dry.world);
        assertTrue(turns > 10);
        assertTrue(slow.run(3));
        assertFalse(one.state(6, 2, 2).equals("minecraft:air"), "pasa por el hueco de arriba y baja al otro lado");
    }
}
