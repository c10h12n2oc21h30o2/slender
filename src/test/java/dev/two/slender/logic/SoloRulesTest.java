package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.13: quien juega solo se enfrenta a un Slender menos agresivo. */
class SoloRulesTest {
    private static final SoloRules SOLO = new SoloRules(0.5, false, 8, 6.0, 3.0);

    private static final SoloRules DUO = new SoloRules(0.75, false, 4, 8.0, 5.0);

    /** 1.22: cuentan los que quedan vivos; dos ya no se enfrentan a lo mismo que ocho. */
    @Test
    void theRulesFollowHowManyAreLeft() {
        assertSame(SOLO, SoloRules.forPlayers(1, SOLO, DUO));
        assertSame(DUO, SoloRules.forPlayers(2, SOLO, DUO));
        assertSame(SoloRules.GROUP, SoloRules.forPlayers(3, SOLO, DUO));
        assertSame(SoloRules.GROUP, SoloRules.forPlayers(8, SOLO, DUO));
    }

    @Test
    void twoAreHalfwayBetweenOneAndAGroup() {
        assertEquals(1.5, DirectorMath.aggression(2, 0, false, DUO, 90), 1e-9);
        assertEquals(5.0, DirectorMath.aggression(0, 1800, false, DUO, 90), 1e-9);
        assertEquals(8.0, DirectorMath.aggression(8, 0, true, DUO, 90), 1e-9);
        assertEquals(0.0, DirectorMath.frontAppearChance(10, DUO), 1e-9);
        assertTrue(DirectorMath.creepSpeedPerTick(8) * 20 < 4.3, "huyendo, tampoco a dos los alcanza si andan");
    }

    @Test
    void aloneEachPageWeighsHalfAndTheEscapeIsSofter() {
        assertEquals(1.0, DirectorMath.aggression(2, 0, false, SOLO, 90), 1e-9);
        assertEquals(3.0, DirectorMath.aggression(2, 185, false, SOLO, 90), 1e-9); // +1 por cada 90 s sin páginas
        assertEquals(6.0, DirectorMath.aggression(8, 0, true, SOLO, 90), 1e-9);
    }

    /** 1.17: perderse no lo convierte en cazador; por tiempo, en solitario, no pasa de 3. */
    @Test
    void gettingLostAloneDoesNotMakeHimHunt() {
        assertEquals(3.0, DirectorMath.aggression(0, 1800, false, SOLO, 90), 1e-9);
        assertEquals(4.0, DirectorMath.aggression(2, 1800, false, SOLO, 90), 1e-9);
    }

    /** Cuántos segundos sin páginas lo enfadan un punto se elige en el config. */
    @Test
    void theAngerStepIsConfigurable() {
        assertEquals(1.0, DirectorMath.aggression(0, 130, false, SoloRules.GROUP, 125), 1e-9);
        assertEquals(0.0, DirectorMath.aggression(0, 120, false, SoloRules.GROUP, 125), 1e-9);
    }

    @Test
    void groupRulesKeepTheOldNumbers() {
        assertEquals(3.0, DirectorMath.aggression(2, 95, false, SoloRules.GROUP, 90), 1e-9);
        assertEquals(8.0, DirectorMath.aggression(2, 3600, false, SoloRules.GROUP, 90), 1e-9);
        assertEquals(10.0, DirectorMath.aggression(8, 0, true, SoloRules.GROUP, 90), 1e-9);
        assertEquals(0.6, DirectorMath.frontAppearChance(10, SoloRules.GROUP), 1e-9);
    }

    @Test
    void aloneHeNeverAppearsInFront() {
        assertEquals(0.0, DirectorMath.frontAppearChance(10, SOLO), 1e-9);
    }

    @Test
    void aloneHeIsSlowerThanWalkingDuringTheEscape() {
        // andando se va a 4,3 bloques/s; Slender avanza creepSpeedPerTick bloques por tick
        double blocksPerSecond = DirectorMath.creepSpeedPerTick(DirectorMath.aggression(2, 0, true, SOLO, 90)) * 20;
        assertTrue(blocksPerSecond < 4.3, "va a " + blocksPerSecond);
    }
}
