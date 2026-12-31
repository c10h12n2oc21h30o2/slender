package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Knock.Move;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.22: «nadie llamó a la puerta». */
class KnockTest {
    private static List<Long> knocks(Knock k, boolean watched, double away, Move end) {
        List<Long> out = new ArrayList<>();
        for (long t = 0; t < 1000; t += 2) {
            Move m = k.step(t, watched, away);
            if (m == Move.KNOCK) {
                out.add(t);
            } else if (m == end) {
                out.add(t);
                return out;
            }
        }
        throw new AssertionError("nunca " + end);
    }

    /** De canto, al fondo de un pasillo, no se la ve abrirse. */
    @Test
    void onlyDoorsSeenFromTheFront() {
        assertTrue(Knock.faces(1, 0, 6, 0));
        assertTrue(Knock.faces(-1, 0, 6, 0), "por los dos lados");
        assertTrue(Knock.faces(1, 0, 2, 4), "en diagonal");
        assertFalse(Knock.faces(1, 0, 1.5, 7));
    }

    /** Tres golpes, un silencio y otros tres; y si nadie mira, se va. */
    @Test
    void threeKnocksThreeTimes() {
        Knock k = new Knock(0);
        List<Long> at = knocks(k, false, 9, Move.LEAVE);
        assertEquals(10, at.size(), "nueve golpes y el final");
        assertTrue(at.get(1) - at.get(0) <= 12 && at.get(2) - at.get(1) <= 12);
        assertTrue(at.get(3) - at.get(2) >= 30, "entre tanda y tanda se espera");
        assertFalse(k.noticed());
    }

    /** Mirando la puerta, después de la segunda tanda se abre sola. */
    @Test
    void itOpensWhenYouLook() {
        Knock k = new Knock(0);
        List<Long> at = knocks(k, true, 9, Move.OPEN);
        assertEquals(7, at.size());
        assertTrue(k.noticed());
    }

    /** A quien va a abrir no le hacen esperar. */
    @Test
    void itOpensAtOnceIfYouGoToIt() {
        Knock k = new Knock(0);
        assertEquals(4, knocks(k, true, 3, Move.OPEN).size());
    }

    /** Abierta y vacía un momento; se va la luz; y ha entrado. */
    @Test
    void thenHeIsInside() {
        Knock k = new Knock(0);
        long open = knocks(k, true, 9, Move.OPEN).getLast();
        long dark = -1;
        for (long t = open + 2; ; t += 2) {
            Move m = k.step(t, true, 9);
            if (m == Move.DARK) {
                dark = t;
            } else if (m == Move.REVEAL) {
                assertTrue(dark - open >= 20 && t - dark >= 16, open + " " + dark + " " + t);
                return;
            }
            assertTrue(t < open + 200);
        }
    }
}
