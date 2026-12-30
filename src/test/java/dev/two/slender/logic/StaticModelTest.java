package dev.two.slender.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StaticModelTest {
    private StaticModel model() { return new StaticModel(18, 25, 6, 10); }

    private void run(StaticModel m, double seconds, boolean looking, double dist) {
        for (int i = 0; i < Math.round(seconds / 0.1); i++) m.update(0.1, looking, dist);
    }

    /** 1.17: el siseo de tele sin señal sube con ella. */
    @Test
    void theHissGrowsWithIt() {
        StaticModel m = model();
        assertEquals(0, m.hiss(), 1e-9);
        double before = 0;
        for (int i = 0; i < 10; i++) {
            m.bump(10);
            assertTrue(m.hiss() > before, "a " + m.value());
            before = m.hiss();
        }
        assertEquals(1, before, 1e-9);
    }

    @Test
    void staringAtCloseRangeKillsInAFewSeconds() {
        StaticModel m = model();
        run(m, 2.0, true, 8);
        assertFalse(m.lethal());
        run(m, 2.0, true, 8);
        assertTrue(m.lethal());
        assertEquals(4, m.level());
    }

    @Test
    void decaysWhenNotLookingAndNeverGoesNegative() {
        StaticModel m = model();
        m.bump(50);
        run(m, 2.0, false, 30);
        assertEquals(30, m.value(), 1e-6);
        run(m, 10.0, false, 30);
        assertEquals(0, m.value(), 1e-6);
    }

    @Test
    void proximityRaisesStaticWithoutLooking() {
        StaticModel m = model();
        run(m, 1.0, false, 3);
        assertEquals(12.5, m.value(), 1e-6);
    }

    @Test
    void clampedAtHundredAndLevels() {
        StaticModel m = model();
        m.bump(500);
        assertEquals(100, m.value(), 1e-6);
        m.reset();
        m.bump(20); assertEquals(1, m.level());
        m.bump(25); assertEquals(2, m.level());
        m.bump(25); assertEquals(3, m.level());
    }

    @Test
    void distanceFactorIsBounded() {
        assertEquals(1.8, StaticModel.distanceFactor(0), 1e-9);
        assertEquals(0.4, StaticModel.distanceFactor(200), 1e-9);
        assertEquals(1.6, StaticModel.distanceFactor(8), 1e-9);
    }

    /** Casas y objetos: la subida se multiplica por un factor por jugador; la bajada no. */
    @Test
    void rateScalesOnlyTheBuildUp() {
        StaticModel a = new StaticModel(10, 0, 5, 4);
        StaticModel b = new StaticModel(10, 0, 5, 4);
        for (int i = 0; i < 20; i++) {
            a.update(0.1, true, 20, 1.0);
            b.update(0.1, true, 20, 0.5);
        }
        assertEquals(a.value() / 2, b.value(), 1e-9);
        double av = a.value();
        double bv = b.value();
        for (int i = 0; i < 10; i++) {
            a.update(0.1, false, 50, 1.0);
            b.update(0.1, false, 50, 0.25);
        }
        assertEquals(av - a.value(), bv - b.value(), 1e-9);
    }

    @Test
    void relieveCutsAFraction() {
        StaticModel m = new StaticModel(10, 0, 5, 4);
        m.bump(50);
        m.relieve(0.4);
        assertEquals(30, m.value(), 1e-9);
        m.relieve(1.0);
        assertEquals(0, m.value(), 1e-9);
    }
}
