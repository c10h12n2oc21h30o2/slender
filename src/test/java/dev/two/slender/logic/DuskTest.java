package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.19: empieza al anochecer y se hace de noche con las páginas. */
class DuskTest {
    @Test
    void nightFallsWithThePages() {
        assertEquals(Dusk.START, Dusk.target(0, false));
        assertEquals(Dusk.NIGHT, Dusk.target(1, false));
        long before = 0;
        for (int i = 0; i <= 10; i++) {
            long t = Dusk.target(i / 10.0, false);
            assertTrue(t > before, "cada página, más tarde");
            before = t;
        }
        assertEquals(Dusk.NIGHT, Dusk.target(3, false), "no se pasa");
    }

    @Test
    void theSkyTurnsRedForTheEscape() {
        for (double done : new double[]{0.1, 0.5, 1}) {
            assertEquals(Dusk.RED, Dusk.target(done, true));
        }
        assertTrue(Dusk.RED > Dusk.START && Dusk.RED < Dusk.NIGHT);
    }

    /** La luz del cielo está al mínimo desde las 13140: antes de eso se ve mejor que con la noche de siempre. */
    @Test
    void itStartsAndEndsLighterThanMidnight() {
        assertTrue(Dusk.START < 12600 && Dusk.RED < 13140);
    }

    @Test
    void theSunMovesLittleByLittle() {
        long t = Dusk.START;
        long target = Dusk.target(0.25, false);
        int seconds = 0;
        while (t != target && seconds < 1000) {
            long next = Dusk.towards(t, target, false);
            assertTrue(next > t && next - t <= 20, "sin saltos");
            t = next;
            seconds++;
        }
        assertEquals(target, t);
        assertTrue(seconds >= 15 && seconds <= 60, "se nota, pero tarda: " + seconds);
        assertEquals(target, Dusk.towards(target, target, false));
    }

    @Test
    void theRedSkyComesInAFewSeconds() {
        long t = Dusk.NIGHT;
        int seconds = 0;
        while (t != Dusk.RED) {
            t = Dusk.towards(t, Dusk.RED, true);
            seconds++;
        }
        assertTrue(seconds >= 4 && seconds <= 10, "" + seconds);
    }

    /** En LA NOCHE ENTERA solo hay una noche: cada fase sigue donde lo dejó la anterior. */
    @Test
    void oneNightForAllThePhases() {
        for (int phases : new int[]{5, 7}) {
            assertEquals(0, Dusk.night(1, phases, 0), 1e-9);
            assertEquals(1, Dusk.night(phases, phases, 1), 1e-9);
            for (int phase = 1; phase < phases; phase++) {
                assertEquals(Dusk.night(phase, phases, 1), Dusk.night(phase + 1, phases, 0), 1e-9);
            }
        }
    }
}
