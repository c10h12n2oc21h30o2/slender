package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.21: los bordes rojos, más o menos fuertes. */
class RedEdgesTest {
    /** Como lo pinta el juego: 1 menos la distancia al límite entre la de aviso. */
    private static double seen(double strength) {
        return 1 - RedEdges.HALF / RedEdges.warning(strength);
    }

    @Test
    void theClientPaintsWhatIsAsked() {
        for (double strength : new double[]{0, 0.25, 0.5, 0.9}) {
            assertEquals(strength, seen(strength), 0.001);
        }
        assertTrue(seen(1) > 0.99);
        assertEquals(0, seen(-3), 0.001);
        assertTrue(RedEdges.warning(50) > 0, "ni de más se pasa de vueltas");
    }
}
