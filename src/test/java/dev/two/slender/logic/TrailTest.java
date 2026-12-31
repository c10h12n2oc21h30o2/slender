package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Trail.Step;
import org.junit.jupiter.api.Test;

/** 1.21: por dónde ha pasado, para que su doble lo repita. */
class TrailTest {
    /** Lo que anda el doble entre dos apuntes. */
    private static final double PACE = 0.4;

    private final Trail trail = new Trail(60, PACE);

    private static Step at(double x, double y, double z) {
        return new Step(x, y, z, 0F, 0F, false);
    }

    /** Dobla la esquina por donde la dobló, no la corta. */
    @Test
    void itWalksTheSamePath() {
        for (int i = 0; i <= 20; i++) {
            this.trail.add(at(i * 0.5, 64, 0));
        }
        for (int i = 1; i <= 20; i++) {
            this.trail.add(at(10, 64, i * 0.5));
        }
        assertEquals(20, this.trail.end(), 1e-9);
        assertEquals(0, this.trail.start(), 1e-9);
        for (double along = 0; along <= 20; along += 0.13) {
            Step s = this.trail.at(along);
            assertEquals(Math.min(10, along), s.x(), 1e-9);
            assertEquals(Math.max(0, along - 10), s.z(), 1e-9);
        }
        assertEquals(10, this.trail.at(99).z(), 1e-9, "más allá, el último sitio");
    }

    @Test
    void standingStillAddsNothing() {
        for (int i = 0; i < 50; i++) {
            this.trail.add(new Step(3, 64, 3, i * 7F, i, false));
        }
        assertEquals(this.trail.start(), this.trail.end(), 1e-9);
        assertEquals(3, this.trail.at(this.trail.end()).x(), 1e-9);
    }

    /** Si lo mueven de golpe, el doble no atraviesa medio mapa detrás: el camino empieza de nuevo. */
    @Test
    void aJumpAcrossTheMapStartsOver() {
        this.trail.add(at(0, 64, 0));
        this.trail.add(at(0.4, 64, 0));
        assertEquals(0, this.trail.breaks());
        this.trail.add(at(25, 70, 9));
        assertEquals(1, this.trail.breaks());
        assertEquals(this.trail.start(), this.trail.end(), 1e-9);
        assertEquals(25, this.trail.at(this.trail.start()).x(), 1e-9);
    }

    @Test
    void itOnlyRemembersTheLastBlocks() {
        for (int i = 0; i <= 1000; i++) {
            this.trail.add(at(i * 0.4, 64, 0));
        }
        assertEquals(400, this.trail.end(), 1e-6);
        assertEquals(60, this.trail.end() - this.trail.start(), PACE);
        assertEquals(350, this.trail.at(350).x(), 1e-6, "y lo que recuerda, en su sitio");
    }

    /** Subir una escala o caer le lleva lo mismo que a él: ni lo adelanta trepando ni baja flotando. */
    @Test
    void climbingAndFallingTakeAsLongAsTheyTook() {
        for (int i = 0; i <= 10; i++) {
            this.trail.add(at(0, 64 + i * 0.235, 0));
        }
        assertEquals(10 * PACE, this.trail.end(), 1e-9);
        for (int i = 1; i <= 3; i++) {
            this.trail.add(at(0, 66.35 - i * 1.5, 0));
        }
        assertEquals(13 * PACE, this.trail.end(), 1e-9);
    }

    @Test
    void itTurnsTheShortWayAndCrouchesWhereHeDid() {
        this.trail.add(new Step(0, 64, 0, 170F, 0F, false));
        this.trail.add(new Step(1, 64, 0, -170F, 40F, true));
        this.trail.add(new Step(2, 64, 0, -170F, 40F, false));
        Step half = this.trail.at(0.5);
        assertEquals(180, Math.abs(half.yaw()), 1e-3);
        assertEquals(20, half.pitch(), 1e-3);
        assertTrue(half.crouched(), "va a donde estaba agachado");
        assertFalse(this.trail.at(1.5).crouched());
    }
}
