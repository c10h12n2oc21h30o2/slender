package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Twin.Event;
import org.junit.jupiter.api.Test;

/** 1.21: el doble que repite su camino. */
class TwinTest {
    private static final double DT = 0.1;
    private double now = 500;
    private double end = 122;
    private final Twin twin = new Twin(100, 4, 2, 30, 500);

    /** Un paso; lo que le separa es lo que le queda de camino. */
    private Event step(boolean lit, double hisSpeed) {
        this.now += DT;
        this.end += hisSpeed * DT;
        return this.twin.step(this.now, lit, this.end - this.twin.along());
    }

    private Event steps(double seconds, boolean lit, double hisSpeed) {
        Event last = null;
        for (int i = 0; i < Math.round(seconds / DT); i++) {
            last = this.step(lit, hisSpeed);
        }
        return last;
    }

    /** Andando sin pararse no lo alcanza; parado, en lo que tarda en andar lo que le sacaba. */
    @Test
    void walkersKeepAheadAndStandersDoNot() {
        assertEquals(Event.WALK, this.steps(10, false, 4.3));
        assertTrue(this.end - this.twin.along() > 22, "cada vez más lejos");
        double before = this.now;
        Event e = Event.WALK;
        while (e == Event.WALK) {
            e = this.step(false, 0);
        }
        assertEquals(Event.TOUCH, e);
        assertEquals((25 - Twin.TOUCH) / 4, this.now - before, 0.2);
    }

    @Test
    void lightStopsItAndTwoSecondsUndoIt() {
        this.steps(1, false, 0);
        double at = this.twin.along();
        assertEquals(Event.LIT, this.steps(1.8, true, 0));
        assertEquals(at, this.twin.along(), 1e-9, "alumbrado no anda");
        assertEquals(0.9, this.twin.fading(), 0.06);
        assertEquals(Event.FADE, this.steps(0.3, true, 0));
    }

    /** Si aparta la luz, vuelve a andar y se va recuperando, a la mitad de deprisa. */
    @Test
    void lookingAwayGivesItTimeBack() {
        assertEquals(Event.LIT, this.steps(1.5, true, 0));
        double at = this.twin.along();
        assertEquals(Event.WALK, this.steps(1, false, 0));
        assertEquals(at + 4, this.twin.along(), 1e-6);
        assertEquals(0.5, this.twin.fading(), 0.06);
        assertEquals(Event.LIT, this.steps(0.8, true, 0));
        assertEquals(Event.FADE, this.steps(0.4, true, 0));
    }

    /** Aunque corra y salte sin parar, el camino llega hasta donde va el doble mientras dura. */
    @Test
    void theTrailLastsAsLongAsHeDoes() {
        Trail trail = Twin.trail(22, 4, 30, DT);
        double x = 0;
        for (; x < 30; x += 0.7) {
            trail.add(new Trail.Step(x, 64, 0, 0F, 0F, false));
        }
        Twin runner = new Twin(trail.end() - 22, 4, 2, 30, 0);
        for (double t = DT; t < 30; t += DT) {
            trail.add(new Trail.Step(x += 0.7, 64, 0, 0F, 0F, false));
            assertEquals(Event.WALK, runner.step(t, false, trail.end() - runner.along()));
            assertTrue(trail.start() <= runner.along(), "a los " + t + " s se ha olvidado de " + (trail.start() - runner.along()) + " bloques");
        }
    }

    @Test
    void itGivesUp() {
        assertEquals(Event.WALK, this.steps(29.8, false, 4.3));
        assertEquals(Event.GONE, this.steps(0.3, false, 4.3));
    }

    /** Lo alcanza: +30 de estática, pero nunca tanta que lo mate. */
    @Test
    void itCannotKill() {
        assertEquals(30, Twin.bump(0, 30), 1e-9);
        assertEquals(80, Twin.bump(50, 30), 1e-9);
        assertEquals(90, Twin.bump(75, 30), 1e-9);
        assertEquals(95, Twin.bump(95, 30), 1e-9, "si ya tenía más, se queda como estaba");
    }
}
