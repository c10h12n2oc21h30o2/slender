package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Impostor.Move;
import org.junit.jupiter.api.Test;

/** 1.19: «al acercarme ya no era un alumno». */
class ImpostorTest {
    private static Move during(Impostor i, long from, int ticks, boolean watched, double away) {
        for (long t = from; t < from + ticks; t += 2) {
            Move m = i.step(t, watched, away);
            if (m != Move.WAIT && m != Move.SOB) {
                return m;
            }
        }
        return Move.WAIT;
    }

    @Test
    void itTurnsWhenYouComeClose() {
        Impostor i = new Impostor(0);
        assertEquals(Move.WAIT, during(i, 0, 50, true, 15));
        assertEquals(Move.REVEAL, during(i, 50, 10, true, 6.5));
        assertTrue(i.noticed());
    }

    @Test
    void orWhenYouStareTooLong() {
        Impostor i = new Impostor(0);
        assertEquals(Move.WAIT, during(i, 0, 60, true, 15));
        assertEquals(Move.REVEAL, during(i, 60, 60, true, 15));
    }

    @Test
    void ifYouLookAwayItIsGone() {
        Impostor i = new Impostor(0);
        during(i, 0, 30, true, 15);
        assertEquals(Move.WAIT, during(i, 30, 40, false, 15));
        assertEquals(Move.LEAVE, during(i, 70, 60, false, 15));
        assertTrue(i.noticed(), "lo ha visto, y ya no está");
    }

    /** Solloza para que lo busquen; si nadie lo encuentra, se va. */
    @Test
    void itSobsUntilSomeoneLooks() {
        Impostor i = new Impostor(0);
        int sobs = 0;
        Move last = Move.WAIT;
        for (long t = 0; t < 1000 && last != Move.LEAVE; t += 2) {
            last = i.step(t, false, 15);
            sobs += last == Move.SOB ? 1 : 0;
        }
        assertEquals(Move.LEAVE, last);
        assertTrue(sobs >= 4 && sobs <= 10, "" + sobs);
        assertFalse(i.noticed());
    }

    /** A quien no busca de dónde viene el llanto, le sale delante. */
    @Test
    void itStepsOutIfYouDoNotLookForIt() {
        Impostor i = new Impostor(0);
        assertEquals(Move.SHOW, during(i, 0, 200, false, 15));
        i.shown(150);
        assertEquals(Move.SOB, i.step(150, false, 15), "se le oye donde está ahora");
        assertEquals(Move.LEAVE, during(i, 152, 400, false, 15), "una sola vez");
    }

    /** 1.20: el que tiene algo que decir empieza con tiempo de acabar antes de que le llegue uno andando. */
    @Test
    void whoSpeaksHasTimeToFinish() {
        double walk = 4.317 / 20;
        for (String line : new String[]{"voz.pupil", "voz.filch"}) {
            long says = Tones.PACK.get(line).orElseThrow().saying();
            Impostor i = new Impostor(0, says);
            double away = 15;
            long t = 0;
            while (i.step(t, true, away) != Move.REVEAL) {
                t += 2;
                away -= 2 * walk;
            }
            assertTrue(away < 10, line + ", nada más aparecer: " + away);
            assertTrue(away - says * walk >= Impostor.TOUCH, line + " desde " + away);
        }
    }

    /** Detrás de él, a su lado: aunque no lo mire, no puede quedarse ahí como si nada. */
    @Test
    void beingRightNextToItShowsHim() {
        assertEquals(Move.REVEAL, during(new Impostor(0), 0, 20, false, 3));
    }
}
