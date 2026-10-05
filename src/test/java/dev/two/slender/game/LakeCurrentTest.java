package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** La corriente del lago: avisa y empuja; a los 4 s fuera o a más de 6 bloques, de vuelta a la orilla. */
class LakeCurrentTest {
    private final UUID a = UUID.randomUUID();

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
