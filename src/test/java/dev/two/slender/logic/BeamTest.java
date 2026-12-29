package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.15: la linterna no «baila». El ojo está en (0,5, 1,62, 0,5) y mira hacia +x. */
class BeamTest {
    private static final double EYE = 1.62;

    private static long aim(Beam beam, double degrees, double hit) {
        double a = Math.toRadians(degrees);
        return beam.aim(0.5, EYE, 0.5, Math.cos(a), 0, Math.sin(a), hit, c -> true).orElseThrow();
    }

    @Test
    void aShakyHandKeepsTheLightStill() {
        Beam beam = new Beam();
        long first = aim(beam, 0, 12);
        for (int i = 1; i <= 40; i++) {
            assertEquals(first, aim(beam, (i % 5) - 2, 12 + (i % 3) * 0.4), "paso " + i);
        }
    }

    @Test
    void turningMovesIt() {
        Beam beam = new Beam();
        long first = aim(beam, 0, 12);
        assertNotEquals(first, aim(beam, 45, 12));
    }

    @Test
    void aDoorFrameDoesNotMakeItJump() {
        Beam beam = new Beam();
        long first = aim(beam, 0, 12);
        for (int i = 0; i < 20; i++) {
            assertEquals(first, aim(beam, 0, i % 2 == 0 ? 3 : 12), "paso " + i);
        }
    }

    @Test
    void aWallThatStaysBringsItCloserAndACorridorSendsItFar() {
        Beam beam = new Beam();
        aim(beam, 0, 12);
        aim(beam, 0, 3);
        assertEquals(3, LightDiff.unpackX(aim(beam, 0, 3)), "a la segunda, delante de la pared");
        aim(beam, 0, 12);
        aim(beam, 0, 12);
        assertEquals(12, LightDiff.unpackX(aim(beam, 0, 12)), "a la tercera, al fondo");
    }

    @Test
    void walkingTakesTheLightAlong() {
        Beam beam = new Beam();
        int last = 14;
        for (int step = 0; step <= 30; step++) {
            double x = 0.5 + step * 0.43;   // andando, 10 pasos por segundo
            long cell = beam.aim(x, EYE, 0.5, 1, 0, 0, 14, c -> true).orElseThrow();
            double ahead = LightDiff.unpackX(cell) + 0.5 - x;
            assertTrue(ahead >= 12 && ahead <= 15, "paso " + step + ": a " + ahead);
            int moved = LightDiff.unpackX(cell) - last;
            assertTrue(moved >= 0 && moved <= 1, "paso " + step + ": salta " + moved);
            last = LightDiff.unpackX(cell);
        }
    }

    @Test
    void solidCellsAreSkipped() {
        long cell = new Beam().aim(0.5, EYE, 0.5, 1, 0, 0, 12, c -> LightDiff.unpackX(c) < 10).orElseThrow();
        assertEquals(9, LightDiff.unpackX(cell));
        assertFalse(new Beam().aim(0.5, EYE, 0.5, 1, 0, 0, 12, c -> false).isPresent());
    }

    /** Antes parpadeaba en el 8 % de los pasos con la pila baja: cada segundo y pico. */
    @Test
    void aLowBatteryOnlyBlinksNowAndThen() {
        BatteryModel b = new BatteryModel(1);
        assertFalse(b.lowFlicker(0.0), "con pila no parpadea");
        b.set(10);
        assertTrue(b.lowFlicker(0.005));
        assertFalse(b.lowFlicker(0.05));
    }
}
