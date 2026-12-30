package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.19: la niebla, a elegir. */
class MistTest {
    /** 1.15: la niebla se cierra con las páginas, pero ya no hasta no ver el mapa. */
    @Test
    void normalClosesInWithoutHidingTheMap() {
        assertEquals(7, Mist.NORMAL.chunks(0, false));
        assertEquals(5, Mist.NORMAL.chunks(4, false));
        assertEquals(4, Mist.NORMAL.chunks(8, false));
        assertEquals(4, Mist.NORMAL.chunks(12, false));
        assertEquals(3, Mist.NORMAL.chunks(3, true), "en la huida, algo más cerrada");
    }

    @Test
    void lessAndMoreMist() {
        for (int pages = 0; pages <= 14; pages++) {
            for (boolean escape : new boolean[]{false, true}) {
                assertTrue(Mist.POCA.chunks(pages, escape) > Mist.NORMAL.chunks(pages, escape), pages + " " + escape);
                assertTrue(Mist.MUCHA.chunks(pages, escape) <= Mist.NORMAL.chunks(pages, escape), pages + " " + escape);
                assertTrue(Mist.MUCHA.chunks(pages, escape) >= 3, "ni con mucha se deja de ver el mapa");
            }
        }
        assertFalse(Mist.POCA.haze());
        assertTrue(Mist.NORMAL.haze() && Mist.MUCHA.haze());
    }

    @Test
    void readsTheConfigWord() {
        assertEquals(Mist.POCA, Mist.of("poca"));
        assertEquals(Mist.MUCHA, Mist.of(" MUCHA "));
        assertEquals(Mist.NORMAL, Mist.of("mucho"), "lo que no se entienda, normal");
        assertEquals(Mist.NORMAL, Mist.of(null));
    }
}
