package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.16: por dónde se anda (las mismas formas que tools/hogwarts/hogwarts/reach.py, más el agua para nadar). */
class BlockShapeTest {
    private static void shape(String state, int lo, int hi, boolean climb, boolean blocks) {
        int s = BlockShape.of(state);
        assertEquals(lo, BlockShape.lo(s), state + " desde");
        assertEquals(hi, BlockShape.hi(s), state + " hasta");
        assertEquals(climb, BlockShape.climbable(s), state + " trepable");
        assertEquals(blocks, BlockShape.blocks(s), state + " corta el paso");
    }

    @Test
    void airAndThingsYouWalkThroughAreEmpty() {
        for (String s : new String[]{"minecraft:air", "minecraft:cave_air", "minecraft:light[level=8,waterlogged=false]",
                "minecraft:torch", "minecraft:spruce_wall_sign[facing=east,waterlogged=false]",
                "minecraft:oak_door[half=lower,open=false]", "minecraft:vine[south=true]", "minecraft:short_grass"}) {
            shape(s, 0, 0, false, true);
        }
    }

    @Test
    void solidBlocksFillTheCellAndFencesAreTaller() {
        shape("minecraft:stone", 0, 16, false, true);
        shape("minecraft:oak_stairs[facing=east,half=bottom]", 0, 16, false, true);
        shape("minecraft:iron_bars[north=true,south=true]", 0, 16, false, true);
        shape("minecraft:iron_door[half=lower,open=false]", 0, 16, false, true);
        shape("minecraft:oak_fence[north=false]", 0, 24, false, true);
        shape("minecraft:cobblestone_wall[up=true]", 0, 24, false, true);
        shape("minecraft:oak_fence_gate[open=false]", 0, 24, false, true);
    }

    @Test
    void lowShapesKeepTheirHeight() {
        shape("minecraft:oak_slab[type=bottom]", 0, 8, false, true);
        shape("minecraft:oak_slab[type=top]", 8, 16, false, true);
        shape("minecraft:oak_slab[type=double]", 0, 16, false, true);
        shape("minecraft:red_carpet", 0, 1, false, true);
        shape("minecraft:chest[facing=north]", 0, 14, false, true);
        shape("minecraft:lantern[hanging=true]", 1, 10, false, true);
        shape("minecraft:snow[layers=1]", 0, 0, false, true);
        shape("minecraft:snow[layers=3]", 0, 4, false, true);
        shape("minecraft:skeleton_skull[rotation=0]", 0, 8, false, true);
    }

    @Test
    void trapdoorsAreSteppedOnOrPassedThrough() {
        shape("minecraft:oak_trapdoor[half=bottom,open=false]", 0, 3, false, false);
        shape("minecraft:oak_trapdoor[half=top,open=true]", 0, 0, false, false);
        shape("minecraft:iron_trapdoor[half=top,open=false]", 13, 16, false, true);
    }

    @Test
    void laddersAndWaterCanBeClimbed() {
        shape("minecraft:ladder[facing=north]", 0, 0, true, true);
        shape("minecraft:water[level=0]", 0, 0, true, true);
        shape("minecraft:kelp_plant", 0, 0, true, true);
        assertTrue(BlockShape.wet(BlockShape.of("minecraft:water[level=0]")));
        int waterlogged = BlockShape.of("minecraft:oak_slab[type=bottom,waterlogged=true]");
        assertTrue(BlockShape.wet(waterlogged));
        assertEquals(8, BlockShape.hi(waterlogged));
        assertFalse(BlockShape.wet(BlockShape.of("minecraft:stone")));
    }
}
