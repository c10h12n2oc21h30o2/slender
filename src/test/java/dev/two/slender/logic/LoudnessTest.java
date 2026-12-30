package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class LoudnessTest {
    /** 1.17: en hierba los pasos que te siguen llegaban a -47 dB (mudos) y en piedra a -36. */
    @Test
    void theStepsBehindYouAreHeardOnAnyFloor() {
        for (String floor : List.of("BLOCK_GRASS_STEP", "BLOCK_STONE_STEP", "BLOCK_DEEPSLATE_STEP", "BLOCK_WOOD_STEP", "BLOCK_WOOL_STEP",
                "BLOCK_GRAVEL_STEP", "BLOCK_NETHER_WOOD_STEP", "BLOCK_MOSS_STEP", "BLOCK_MOSS_CARPET_STEP", "BLOCK_SNOW_STEP")) {
            Loudness.Placing step = Loudness.step(floor);
            assertEquals(-29, Loudness.reach(Loudness.of(step.sound()), step.volume(), 0), 2, floor + " -> " + step.sound());
        }
    }

    @Test
    void anUnknownFloorSoundsAsItIs() {
        assertEquals(new Loudness.Placing("BLOCK_ALGO_NUEVO_STEP", 1, 0), Loudness.step("BLOCK_ALGO_NUEVO_STEP"));
    }
}
