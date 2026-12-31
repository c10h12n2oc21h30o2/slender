package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Circling.Kind;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** 1.22: «está en el círculo». */
class CirclingTest {
    /** Da más de una vuelta, siempre por el mismo lado, cada vez más cerca y más deprisa. */
    @Test
    void itRunsAroundYouGettingCloser() {
        for (int seed = 0; seed < 20; seed++) {
            Circling c = new Circling(0, new Random(seed));
            double turned = 0;
            double before = Double.NaN;
            double near = 99;
            int sign = 0;
            int steps = 0;
            for (long t = 0; ; t += 2) {
                Circling.Event e = c.step(t);
                if (e.kind() == Kind.STOP) {
                    assertTrue(t >= 80 && t <= 200, "" + t);
                    break;
                }
                assertFalse(c.noticed(), "hasta que se para, no cuenta");
                if (e.kind() != Kind.STEP) {
                    continue;
                }
                steps++;
                assertTrue(e.away() < near && e.away() >= 4, e.away() + " tras " + near);
                near = e.away();
                if (!Double.isNaN(before)) {
                    double d = Math.IEEEremainder(e.angle() - before, 360);
                    assertTrue(sign == 0 || Math.signum(d) == sign, "cambia de lado");
                    sign = (int) Math.signum(d);
                    turned += Math.abs(d);
                }
                before = e.angle();
            }
            assertTrue(turned >= 400, "" + turned);
            assertTrue(steps >= 24, "" + steps);
            assertTrue(c.noticed());
        }
    }

    /** Parado, espera a que lo mire; si no lo busca, le da un rato y sale igual. */
    @Test
    void thenItWaits() {
        Circling c = new Circling(0, new Random(1));
        long t = 0;
        while (c.step(t).kind() != Kind.STOP) {
            t += 2;
        }
        long stopped = t;
        while (c.step(t += 2).kind() != Kind.LATE) {
            assertTrue(t - stopped < 200);
        }
        assertTrue(t - stopped >= 40);
        assertEquals(Kind.NONE, c.step(t + 2).kind(), "una sola vez");
    }
}
