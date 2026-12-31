package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Prints.Move;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.22: «las huellas van hacia el agua». */
class PrintsTest {
    /** Una L: un pasillo de 12 hacia +x y otro de 8 hacia +z desde su punta. */
    private static List<double[]> corner() {
        List<double[]> out = new ArrayList<>();
        for (int x = 0; x <= 12; x++) {
            out.add(new double[]{x + 0.5, 64, 0.5});
        }
        for (int z = 1; z <= 8; z++) {
            out.add(new double[]{12.5, 64, z + 0.5});
        }
        return out;
    }

    @Test
    void theyComeAroundTheCornerOneByOne() {
        Prints.Toward way = Prints.toward(corner(), 0.5, 64, 0.5);
        double[] at = {12.5, 64, 8.5};
        assertEquals(20, way.steps(at));
        int n = 0;
        while (way.steps(at) > 0) {
            double[] next = way.next(at).orElseThrow();
            assertEquals(1, Math.abs(next[0] - at[0]) + Math.abs(next[2] - at[2]), 1e-9);
            at = next;
            n++;
        }
        assertEquals(20, n);
        assertTrue(way.next(at).isEmpty(), "ya ha llegado");
    }

    @Test
    void noWayNoPrints() {
        List<double[]> cells = corner();
        cells.add(new double[]{30.5, 64, 30.5});
        cells.add(new double[]{1.5, 70, 0.5});
        Prints.Toward way = Prints.toward(cells, 0.5, 64, 0.5);
        assertEquals(-1, way.steps(new double[]{30.5, 64, 30.5}));
        assertEquals(-1, way.steps(new double[]{1.5, 70, 0.5}), "otro piso");
        assertTrue(way.next(new double[]{30.5, 64, 30.5}).isEmpty());
    }

    /** Unas pocas, y espera a que las vea. */
    @Test
    void itWaitsUntilYouSeeThem() {
        Prints p = new Prints(0);
        int steps = 0;
        long t = 0;
        Move m;
        while ((m = p.step(t, false, 10)) != Move.LEAVE) {
            steps += m == Move.STEP ? 1 : 0;
            t += 2;
            assertTrue(t < 600);
        }
        assertEquals(4, steps);
        assertFalse(p.noticed());
    }

    /** Vistas, siguen viniendo cada vez más deprisa; al llegar, un silencio, y él. */
    @Test
    void thenTheyComeForYou() {
        Prints p = new Prints(0);
        double away = 12;
        List<Long> when = new ArrayList<>();
        long t = 0;
        Move m;
        while ((m = p.step(t, true, away)) != Move.STOP) {
            if (m == Move.STEP) {
                when.add(t);
                away--;
            }
            t += 2;
            assertTrue(t < 600, "no llega");
        }
        assertTrue(p.noticed());
        assertTrue(away <= Prints.REACH && away > 1, "" + away);
        long first = when.get(1) - when.get(0);
        long last = when.getLast() - when.get(when.size() - 2);
        assertTrue(last < first && last >= 4, first + " " + last);
        long stopped = t;
        while (p.step(t += 2, true, away) != Move.REVEAL) {
            assertTrue(t - stopped < 60);
        }
        assertTrue(t - stopped >= 12, "sin silencio no hay susto");
    }

    /** A quien sale corriendo no lo persiguen por medio mapa. */
    @Test
    void itGivesUpIfYouRunFarAway() {
        Prints p = new Prints(0);
        for (long t = 0; t < 40; t += 2) {
            p.step(t, true, 10);
        }
        assertEquals(Move.LEAVE, p.step(40, false, 30));
        assertTrue(p.noticed());
    }
}
