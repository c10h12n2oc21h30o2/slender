package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FogTest {
    /** 1.15: la niebla se cierra con las páginas, pero ya no hasta no ver el mapa. */
    @Test
    void fogClosesInWithoutHidingTheMap() {
        assertEquals(7, Atmosphere.viewDistance(0, false));
        assertEquals(5, Atmosphere.viewDistance(4, false));
        assertEquals(4, Atmosphere.viewDistance(8, false));
        assertEquals(4, Atmosphere.viewDistance(12, false));
        assertEquals(3, Atmosphere.viewDistance(3, true), "en la huida, algo más cerrada");
    }
}
