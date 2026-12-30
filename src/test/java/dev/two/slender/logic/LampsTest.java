package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.19: cómo se ve cada luz cuando se apaga. */
class LampsTest {
    @Test
    void lanternsTurnBlue() {
        assertEquals("minecraft:soul_lantern[hanging=true,waterlogged=false]",
                Lamps.out("minecraft:lantern[hanging=true,waterlogged=false]"));
        assertEquals("minecraft:soul_lantern[hanging=false,waterlogged=true]",
                Lamps.out("minecraft:waxed_weathered_copper_lantern[hanging=false,waterlogged=true]"));
    }

    @Test
    void torchesGoOutOnTheirWall() {
        assertEquals("minecraft:redstone_torch[lit=false]", Lamps.out("minecraft:torch"));
        assertEquals("minecraft:redstone_torch[lit=false]", Lamps.out("minecraft:soul_torch"));
        assertEquals("minecraft:redstone_wall_torch[facing=west,lit=false]", Lamps.out("minecraft:wall_torch[facing=west]"));
        assertEquals("minecraft:redstone_wall_torch[facing=east,lit=false]", Lamps.out("minecraft:copper_wall_torch[facing=east]"));
        assertEquals("minecraft:redstone_wall_torch[facing=east,lit=false]",
                Lamps.out("minecraft:redstone_wall_torch[facing=east,lit=true]"));
    }

    @Test
    void whatIsLitStopsBeingLit() {
        assertEquals("minecraft:white_candle[candles=3,lit=false,waterlogged=false]",
                Lamps.out("minecraft:white_candle[candles=3,lit=true,waterlogged=false]"));
        assertEquals("minecraft:campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]",
                Lamps.out("minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"));
        assertEquals("minecraft:redstone_lamp[lit=false]", Lamps.out("minecraft:redstone_lamp[lit=true]"));
        assertEquals("minecraft:oxidized_copper_bulb[lit=false,powered=false]",
                Lamps.out("minecraft:oxidized_copper_bulb[lit=true,powered=false]"));
        assertEquals("minecraft:carved_pumpkin[facing=south]", Lamps.out("minecraft:jack_o_lantern[facing=south]"));
        assertEquals("minecraft:air", Lamps.out("minecraft:fire[age=0,east=false,north=false,south=false,up=false,west=false]"));
        assertEquals("minecraft:air", Lamps.out("minecraft:soul_fire"));
    }

    @Test
    void theRestStaysAsItIs() {
        for (String s : List.of("minecraft:stone", "minecraft:light[level=8,waterlogged=false]", "minecraft:sea_lantern",
                "minecraft:soul_lantern[hanging=true,waterlogged=false]", "minecraft:redstone_lamp[lit=false]",
                "minecraft:white_candle[candles=1,lit=false,waterlogged=false]", "minecraft:redstone_ore[lit=true]",
                "minecraft:fire_coral", "minecraft:glowstone")) {
            assertNull(Lamps.out(s), s);
        }
        assertNull(Lamps.out("minecraft:soul_campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"),
                "la del caldero de la noche tiene que verse");
    }

    @Test
    void floatingCandlesAreLeftAsTheirCopperRod() {
        assertTrue(Lamps.candidate("end_rod"));
        assertEquals("minecraft:lightning_rod[facing=up]", Lamps.out("minecraft:end_rod[facing=up]"));
        assertEquals("minecraft:lightning_rod[facing=down]", Lamps.out("minecraft:end_rod[facing=down]"));
    }
}
