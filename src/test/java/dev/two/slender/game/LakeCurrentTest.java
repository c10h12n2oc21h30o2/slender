package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** La corriente del lago: avisa y empuja; a los 4 s fuera o a más de 6 bloques, de vuelta a la orilla. */
class LakeCurrentTest {
    private final UUID a = UUID.randomUUID();

    /** Game avanza de 2 en 2 ticks: el paso de la corriente tiene que contar el tiempo de verdad (1.10.1 iba a la mitad). */
    @Test
    void cadenceCountsRealTimeWithTheGameStep() {
        double sum = 0;
        for (long t = 2; t <= 200; t += 2) {
            if (LakeCurrent.due(t)) {
                sum += LakeCurrent.DT;
            }
        }
        assertEquals(10.0, sum, 1e-9, "10 s de partida");
        LakeCurrent c = new LakeCurrent(4, 6, 3);
        long returned = -1;
        for (long t = 2; t <= 400 && returned < 0; t += 2) {
            if (LakeCurrent.due(t) && c.step(this.a, true, 1, LakeCurrent.DT) == LakeCurrent.Action.RETURN) {
                returned = t;
            }
        }
        assertEquals(4.0, returned / 20.0, 0.25, "a la orilla a los 4 s fuera");
    }

    @Test
    void warnsOnceThenPushesThenReturns() {
        LakeCurrent c = new LakeCurrent(4, 6, 3);
        assertEquals(LakeCurrent.Action.NONE, c.step(this.a, false, 0, 0.25));
        assertEquals(LakeCurrent.Action.WARN_PUSH, c.step(this.a, true, 1, 0.25));
        assertEquals(LakeCurrent.Action.PUSH, c.step(this.a, true, 1, 0.25));
        LakeCurrent.Action last = null;
        for (int i = 0; i < 13; i++) {
            last = c.step(this.a, true, 1, 0.25);
        }
        assertEquals(LakeCurrent.Action.PUSH, last, "3,75 s fuera");
        assertEquals(LakeCurrent.Action.RETURN, c.step(this.a, true, 1, 0.25), "4 s fuera");
        assertEquals(LakeCurrent.Action.NONE, c.step(this.a, false, 0, 0.25));
    }

    @Test
    void tooFarReturnsAtOnce() {
        LakeCurrent c = new LakeCurrent(4, 6, 3);
        assertEquals(LakeCurrent.Action.RETURN, c.step(this.a, true, 6.5, 0.25));
    }

    @Test
    void backInsideResetsTheClockAndWarnCooldown() {
        LakeCurrent c = new LakeCurrent(4, 6, 3);
        c.step(this.a, true, 1, 0.25);
        for (int i = 0; i < 8; i++) {
            c.step(this.a, true, 1, 0.25);
        }
        c.step(this.a, false, 0, 0.25);
        assertEquals(LakeCurrent.Action.PUSH, c.step(this.a, true, 1, 0.25), "aviso hace menos de 3 s");
        for (int i = 0; i < 12; i++) {
            c.step(this.a, false, 0, 0.25);
        }
        assertEquals(LakeCurrent.Action.WARN_PUSH, c.step(this.a, true, 1, 0.25));
    }
}
