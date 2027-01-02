package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.AtTheGlass.Move;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** «Detrás del cristal»: cuándo llama, cuándo cuenta que lo has visto y cuándo ya no está. */
class AtTheGlassTest {
    private final AtTheGlass mind = new AtTheGlass(0);
    private long tick;

    private List<Move> until(long end, boolean watched, double away) {
        List<Move> out = new ArrayList<>();
        for (; this.tick < end; this.tick += 2) {
            Move m = this.mind.step(this.tick, watched, away);
            if (m != Move.WAIT) {
                out.add(m);
            }
        }
        return out;
    }

    /** Da en el cristal hasta que lo miran; si no, se cansa. */
    @Test
    void itTapsUntilSomebodyLooks() {
        List<Move> all = until(600, false, 9);
        assertEquals(Move.LEAVE, all.getLast());
        assertEquals(9, all.stream().filter(m -> m == Move.TAP).count(), "tres veces, de tres en tres");
        assertFalse(this.mind.noticed());
    }

    /** Lo ve, y deja de dar golpes. Al acercarse, no está. */
    @Test
    void goneOnApproach() {
        assertEquals(List.of(Move.TAP), until(8, false, 9));
        assertEquals(List.of(Move.SEEN), until(40, true, 9).stream().filter(m -> m != Move.TAP).toList());
        assertTrue(this.mind.noticed());
        assertEquals(List.of(), until(80, true, 6));
        assertEquals(List.of(Move.GONE), until(82, true, 3));
    }

    /** Si se queda mirándolo desde lejos, tampoco se queda para siempre. */
    @Test
    void goneIfStaredAt() {
        until(40, true, 9);
        List<Move> rest = until(200, true, 9);
        assertEquals(List.of(Move.GONE), rest.subList(0, 1));
    }

    /** Que dé tiempo a verlo: nunca desaparece nada más verlo, por cerca que esté. */
    @Test
    void longEnoughToBelieveIt() {
        long seen = -1;
        for (this.tick = 0; this.tick < 100; this.tick += 2) {
            Move m = this.mind.step(this.tick, true, 2.5);
            if (m == Move.SEEN) {
                seen = this.tick;
            } else if (m == Move.GONE) {
                break;
            }
        }
        assertTrue(seen >= 0 && this.tick - seen >= 14 && this.tick - seen <= 30, "se ve " + (this.tick - seen));
    }
}
