package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.WayOut.Place;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 1.19: a quien se queda donde no hay salida lo sacan de ahí. */
class RescueTest {
    private final UUID id = UUID.randomUUID();

    /** Pasos de medio segundo hasta que lo sacan; -1 si no lo sacan en ese rato. */
    private int until(Rescue r, Place place, int steps) {
        for (int i = 1; i <= steps; i++) {
            if (r.step(this.id, place, 0.5)) {
                return i;
            }
        }
        return -1;
    }

    @Test
    void pullsYouOutAfterFiveSecondsInATrap() {
        Rescue r = new Rescue(5);
        assertEquals(10, this.until(r, Place.TRAPPED, 40));
        assertEquals(10, this.until(r, Place.TRAPPED, 40), "si vuelve a caer, otra vez cinco segundos");
    }

    @Test
    void neverWhereThereIsAWayOutOrNobodyKnows() {
        Rescue r = new Rescue(5);
        assertEquals(-1, this.until(r, Place.OUT, 400));
        assertEquals(-1, this.until(r, Place.UNKNOWN, 400), "si no se sabe, no se mueve a nadie");
    }

    @Test
    void gettingOutStartsOver() {
        Rescue r = new Rescue(5);
        assertEquals(-1, this.until(r, Place.TRAPPED, 9));
        assertFalse(r.step(this.id, Place.OUT, 0.5));
        assertEquals(-1, this.until(r, Place.TRAPPED, 9), "salió: vuelve a contar desde cero");
        assertTrue(r.step(this.id, Place.TRAPPED, 0.5));
    }

    /** Quien está atrapado no para de saltar: en el aire no se sabe dónde está, pero sigue atrapado. */
    @Test
    void jumpingInThePitCountsToo() {
        Rescue r = new Rescue(5);
        assertFalse(r.step(this.id, Place.TRAPPED, 0.5));
        assertEquals(9, this.until(r, Place.UNKNOWN, 40));
        assertEquals(-1, this.until(r, Place.UNKNOWN, 40), "ya fuera, el aire no cuenta");
    }

    @Test
    void zeroSecondsTurnsItOff() {
        assertEquals(-1, this.until(new Rescue(0), Place.TRAPPED, 400));
    }

    @Test
    void eachPlayerHasTheirOwnClock() {
        Rescue r = new Rescue(5);
        assertEquals(-1, this.until(r, Place.TRAPPED, 9));
        assertFalse(r.step(UUID.randomUUID(), Place.TRAPPED, 0.5));
        r.forget(this.id);
        assertFalse(r.step(this.id, Place.TRAPPED, 0.5));
    }
}
