package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Último sitio seguro (1.12): al salirse del mapa o caer, de vuelta a donde estaba hace unos segundos. */
class SafeSpotsTest {
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Test
    void backGoesAFewSecondsBack() {
        SafeSpots s = new SafeSpots();
        for (int x = 1; x <= 6; x++) {
            s.record(this.a, x, 64, 0, 90F, 10F, true);
        }
        double[] p = s.back(this.a).orElseThrow();
        assertEquals(6 - SafeSpots.KEEP + 1, p[0], 1e-9, "el más antiguo de los últimos segundos");
        assertEquals(64, p[1], 1e-9);
        assertEquals(90F, p[3], 1e-6);
        assertEquals(10F, p[4], 1e-6);
    }

    @Test
    void unsafeSpotsAreNotRemembered() {
        SafeSpots s = new SafeSpots();
        s.record(this.a, 1, 64, 0, 0F, 0F, true);
        s.record(this.a, 2, 70, 0, 0F, 0F, false);   // en el aire o en el agua
        assertEquals(1, s.back(this.a).orElseThrow()[0], 1e-9);
    }

    @Test
    void perPlayerAndForgettable() {
        SafeSpots s = new SafeSpots();
        assertTrue(s.back(this.a).isEmpty(), "sin nada apuntado: al spawn de siempre");
        s.record(this.a, 1, 64, 0, 0F, 0F, true);
        s.record(this.b, 9, 64, 0, 0F, 0F, true);
        assertEquals(9, s.back(this.b).orElseThrow()[0], 1e-9);
        s.forget(this.a);
        assertTrue(s.back(this.a).isEmpty());
        s.clear();
        assertTrue(s.back(this.b).isEmpty());
    }

    @Test
    void oneSpotPerSecondOfGame() {
        // Game avanza de 2 en 2 ticks: un apunte por segundo
        int n = 0;
        for (long t = 2; t <= 200; t += 2) {
            if (SafeSpots.due(t)) {
                n++;
            }
        }
        assertEquals(10, n);
    }
}
