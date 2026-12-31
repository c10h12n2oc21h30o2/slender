package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Crowd.Move;
import org.junit.jupiter.api.Test;

/** 1.22: «los espantapájaros miran». */
class CrowdTest {
    private long t;

    private Move until(Crowd c, boolean watched, double away, int most) {
        for (long end = this.t + most; this.t < end;) {
            Move m = c.step(this.t, watched, away);
            this.t += 2;
            if (m != Move.WAIT && m != Move.SOB) {
                return m;
            }
        }
        return Move.WAIT;
    }

    /** Le da tiempo a contarlos; luego se giran, se va la luz y ya está ahí. */
    @Test
    void theyAllTurnAndThenTheLightGoes() {
        Crowd c = new Crowd(0);
        assertEquals(Move.TURN, this.until(c, true, 12, 200));
        assertTrue(this.t >= 24, "sin tiempo de verlos de espaldas: " + this.t);
        assertTrue(c.noticed());
        long turned = this.t;
        assertEquals(Move.DARK, this.until(c, true, 12, 200));
        assertTrue(this.t - turned >= 20 && this.t - turned <= 50);
        long dark = this.t;
        assertEquals(Move.REVEAL, this.until(c, false, 12, 200));
        assertTrue(this.t - dark >= 16, "" + (this.t - dark));
    }

    /** Si aparta la vista, se giran sin que lo vea, y esperan a que vuelva a mirar. */
    @Test
    void theyTurnBehindYourBack() {
        Crowd c = new Crowd(0);
        this.until(c, true, 12, 14);
        assertTrue(c.noticed());
        assertEquals(Move.TURN, this.until(c, false, 12, 60));
        assertEquals(Move.WAIT, this.until(c, false, 12, 60));
        assertEquals(Move.DARK, this.until(c, true, 12, 60));
    }

    @Test
    void walkingUpToThemMakesThemTurnAtOnce() {
        Crowd c = new Crowd(0);
        this.until(c, true, 12, 14);
        assertEquals(Move.TURN, this.until(c, true, 4, 4));
    }

    /** Nadie los ve: se le ponen delante, y si ni así, se van y ya volverán. */
    @Test
    void nobodyLooks() {
        Crowd c = new Crowd(0);
        assertEquals(Move.SHOW, this.until(c, false, 12, 300));
        c.shown(this.t);
        assertEquals(Move.LEAVE, this.until(c, false, 12, 600));
        assertFalse(c.noticed());
    }

    /** Se giraron, pero no ha vuelto a mirar: la luz se va igual. */
    @Test
    void itDoesNotWaitForever() {
        Crowd c = new Crowd(0);
        this.until(c, true, 12, 14);
        this.until(c, false, 12, 60);
        assertEquals(Move.DARK, this.until(c, false, 12, 200));
    }
}
