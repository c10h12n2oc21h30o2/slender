package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.StepOut.Next;
import org.junit.jupiter.api.Test;

/** 1.19: a quien solo mira al frente, lo que tenía a un lado le sale delante. */
class StepOutTest {
    /** Lo primero que pide en esos ticks que no sea esperar. */
    private static Next during(StepOut s, long from, long to, boolean watched) {
        for (long t = from; t < to; t += 2) {
            Next n = s.step(t, watched);
            if (n != Next.WAIT) {
                return n;
            }
        }
        return Next.WAIT;
    }

    @Test
    void firstItWaitsForHimToTurn() {
        assertEquals(Next.WAIT, during(new StepOut(1000, 300), 1000, 1100, false));
    }

    @Test
    void thenItStepsOut() {
        assertEquals(Next.SHOW, during(new StepOut(1000, 300), 1000, 1200, false));
    }

    /** Lo tiene en pantalla: que no salte delante de sus ojos. */
    @Test
    void neverWhileHeIsLooking() {
        assertEquals(Next.WAIT, during(new StepOut(0, 300), 0, 298, true));
    }

    @Test
    void itKeepsTryingUntilThereIsRoom() {
        StepOut s = new StepOut(0, 300);
        int tries = 0;
        for (long t = 0; t < 300; t += 2) {
            tries += s.step(t, false) == Next.SHOW ? 1 : 0;
        }
        assertTrue(tries >= 10 && tries <= 20, "" + tries);
        assertEquals(Next.GIVE_UP, s.step(300, false), "si no hay manera, otra vez será");
    }

    @Test
    void onceOutHeHasTimeToSeeIt() {
        StepOut early = new StepOut(0, 300);
        early.shown(148);
        assertEquals(Next.WAIT, during(early, 148, 300, false), "una sola vez");
        assertEquals(Next.GIVE_UP, early.step(300, false));
        StepOut late = new StepOut(0, 300);
        late.shown(298);
        assertEquals(Next.WAIT, during(late, 298, 390, false));
        assertEquals(Next.GIVE_UP, during(late, 390, 410, false));
    }
}
