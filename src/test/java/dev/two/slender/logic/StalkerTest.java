package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Stalker.Move;
import org.junit.jupiter.api.Test;

/** 1.19: la armadura, el espantapájaros y el árbol que están más cerca cada vez que dejas de mirarlos. */
class StalkerTest {
    /** Lo que hace en esos ticks, a esa distancia, mirándolo o no: lo primero que no sea esperar. */
    private static Move during(Stalker s, long from, int ticks, boolean watched, double away) {
        for (long t = from; t < from + ticks; t += 2) {
            Move m = s.step(t, watched, away);
            if (m != Move.WAIT) {
                return m;
            }
        }
        return Move.WAIT;
    }

    @Test
    void itNeverMovesWhileYouWatch() {
        Stalker s = new Stalker(0);
        assertEquals(Move.WAIT, during(s, 0, 400, true, 15));
        assertTrue(s.noticed());
    }

    @Test
    void itIsCloserWhenYouLookBack() {
        Stalker s = new Stalker(0);
        during(s, 0, 40, true, 15);
        assertEquals(Move.WAIT, during(s, 40, 6, false, 15), "un parpadeo no basta");
        assertEquals(Move.CLOSER, during(s, 46, 40, false, 15));
        during(s, 90, 30, true, 11.5);
        assertEquals(Move.CLOSER, during(s, 120, 60, false, 11.5));
    }

    /** Si nunca lo ha visto, moverse no asusta a nadie. */
    @Test
    void firstYouHaveToSeeIt() {
        Stalker s = new Stalker(0);
        assertEquals(Move.WAIT, during(s, 0, 100, false, 15));
        assertFalse(s.noticed());
    }

    /** Quien solo mira al frente también se lo encuentra. */
    @Test
    void ifYouNeverTurnItStepsIntoView() {
        Stalker s = new Stalker(0);
        assertEquals(Move.SHOW, during(s, 0, 200, false, 15));
        assertFalse(s.noticed());
        s.shown(150);
        assertEquals(Move.LEAVE, during(s, 150, 400, false, 15), "una sola vez; y si ni así lo ve, se va");
    }


    @Test
    void onceSeenItDoesNotNeedToShowItself() {
        Stalker s = new Stalker(0);
        during(s, 0, 40, true, 15);
        for (long t = 40; t < 600; t += 2) {
            assertNotEquals(Move.SHOW, s.step(t, false, 15));
        }
    }

    @Test
    void upCloseItIsHim() {
        Stalker s = new Stalker(0);
        during(s, 0, 40, true, 15);
        assertEquals(Move.WAIT, during(s, 40, 100, false, 4.8), "ya está al lado: ahora espera a que se gire");
        assertEquals(Move.REVEAL, during(s, 140, 20, true, 4.8));
    }

    @Test
    void walkingUpToItAlsoShowsHim() {
        Stalker s = new Stalker(0);
        during(s, 0, 40, true, 15);
        assertEquals(Move.REVEAL, during(s, 40, 20, true, 4));
    }

    @Test
    void itDoesNotLastForever() {
        Stalker s = new Stalker(0);
        during(s, 0, 40, true, 15);
        long t = 40;
        while (t < 3000 && s.step(t, t % 100 < 50, 12) != Move.LEAVE) {
            t += 2;
        }
        assertTrue(t < 1400, "" + t);
        Stalker lost = new Stalker(0);
        during(lost, 0, 40, true, 15);
        assertEquals(Move.LEAVE, during(lost, 40, 20, false, 40), "si lo deja atrás, se acabó");
    }
}
