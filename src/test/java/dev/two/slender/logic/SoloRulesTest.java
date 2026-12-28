package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.13: quien juega solo se enfrenta a un Slender menos agresivo. */
class SoloRulesTest {
    private static final SoloRules SOLO = new SoloRules(0.5, false, 8, 6.0);

    @Test
    void onlyAStartWithOneSurvivorGetsTheSoloRules() {
        assertSame(SOLO, SoloRules.forPlayers(1, SOLO));
        assertSame(SoloRules.GROUP, SoloRules.forPlayers(2, SOLO));
        assertSame(SoloRules.GROUP, SoloRules.forPlayers(8, SOLO));
    }

    @Test
    void aloneEachPageWeighsHalfAndTheEscapeIsSofter() {
        assertEquals(1.0, DirectorMath.aggression(2, 0, false, SOLO), 1e-9);
        assertEquals(3.0, DirectorMath.aggression(2, 185, false, SOLO), 1e-9); // +1 por cada 90 s sin páginas
        assertEquals(6.0, DirectorMath.aggression(8, 0, true, SOLO), 1e-9);
    }

    @Test
    void groupRulesKeepTheOldNumbers() {
        assertEquals(3.0, DirectorMath.aggression(2, 95, false, SoloRules.GROUP), 1e-9);
        assertEquals(10.0, DirectorMath.aggression(8, 0, true, SoloRules.GROUP), 1e-9);
        assertEquals(0.6, DirectorMath.frontAppearChance(10, SoloRules.GROUP), 1e-9);
    }

    @Test
    void aloneHeNeverAppearsInFront() {
        assertEquals(0.0, DirectorMath.frontAppearChance(10, SOLO), 1e-9);
    }

    @Test
    void aloneHeIsSlowerThanWalkingDuringTheEscape() {
        // andando se va a 4,3 bloques/s; Slender avanza creepSpeedPerTick bloques por tick
        double blocksPerSecond = DirectorMath.creepSpeedPerTick(DirectorMath.aggression(2, 0, true, SOLO)) * 20;
        assertTrue(blocksPerSecond < 4.3, "va a " + blocksPerSecond);
    }
}
