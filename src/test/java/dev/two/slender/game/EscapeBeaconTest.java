package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.BlockPos;
import java.util.List;
import org.junit.jupiter.api.Test;

class EscapeBeaconTest {
    /** Cuántas veces salta en `seconds` segundos de partida (Game avanza de 2 en 2 ticks). */
    private static int count(EscapeBeacon b, long start, int seconds, boolean bell) {
        int n = 0;
        for (long t = start; t < start + seconds * 20L; t += 2) {
            if (bell ? b.bell(t) : b.sparks(t)) {
                n++;
            }
        }
        return n;
    }

    @Test
    void bellEveryFiveSecondsStartingAtOnce() {
        EscapeBeacon b = new EscapeBeacon(1234);
        assertTrue(b.bell(1234), "suena nada más abrirse la reja");
        assertEquals(4, count(b, 1234, 20, true));
    }

    /**
     * La reja se abre al coger la última página, entre dos pasos de Game: el tick que se ve es el del paso anterior.
     * El primer paso que viene (2 ticks después) ya tiene que tocar la campana y echar chispas, no 5 s más tarde.
     */
    @Test
    void firstStepAfterTheGateOpensRingsTheBell() {
        long lastStep = 1234;
        EscapeBeacon b = EscapeBeacon.openedAfter(lastStep);
        assertTrue(b.bell(lastStep + 2), "campana en el primer paso");
        assertTrue(b.sparks(lastStep + 2), "chispas en el primer paso");
        assertEquals(4, count(b, lastStep + 2, 20, true));
        assertFalse(b.bell(lastStep));
    }

    @Test
    void sparksTwicePerSecond() {
        EscapeBeacon b = new EscapeBeacon(400);
        assertEquals(20, count(b, 400, 10, false));
    }

    @Test
    void nothingBeforeTheGateOpens() {
        EscapeBeacon b = new EscapeBeacon(1000);
        assertFalse(b.bell(900));
        assertFalse(b.sparks(990));
    }

    @Test
    void bellIsHeardFromAfar() {
        // el sonido de Minecraft llega a 16 bloques por unidad de volumen
        assertTrue(EscapeBeacon.BELL_VOLUME * 16 >= 150);
    }

    @Test
    void columnRisesFromTheExitToAboveTheGround() {
        List<Double> ys = EscapeBeacon.column(28.0, 60, 2.0);
        assertEquals(28.0, ys.get(0), 1e-9);
        double top = ys.get(ys.size() - 1);
        assertTrue(top >= 60 + EscapeBeacon.ABOVE - 2 && top <= 60 + EscapeBeacon.ABOVE, "cima: " + top);
        for (int i = 1; i < ys.size(); i++) {
            assertTrue(ys.get(i) > ys.get(i - 1));
        }
    }

    @Test
    void columnInTheOpenStillRises() {
        // salida al aire libre: el suelo más alto está por debajo de la salida
        List<Double> ys = EscapeBeacon.column(60.0, 55, 2.0);
        assertTrue(ys.get(ys.size() - 1) >= 60 + EscapeBeacon.ABOVE - 2);
    }

    @Test
    void columnIsCapped() {
        // salida bajo el castillo: no sube 150 bloques
        List<Double> ys = EscapeBeacon.column(10.0, 200, 2.0);
        assertTrue(ys.get(ys.size() - 1) <= 10 + EscapeBeacon.MAX_HEIGHT);
    }

    @Test
    void centerOfTheExitBoxOnItsFloor() {
        double[] c = EscapeBeacon.center(new BlockPos(-107, 28, 504), new BlockPos(-104, 36, 505));
        assertEquals(-105.0, c[0], 1e-9);
        assertEquals(28.0, c[1], 1e-9);
        assertEquals(505.0, c[2], 1e-9);
        double[] d = EscapeBeacon.center(new BlockPos(5, 40, 9), new BlockPos(3, 38, 7));
        assertEquals(4.5, d[0], 1e-9);
        assertEquals(38.0, d[1], 1e-9);
        assertEquals(8.5, d[2], 1e-9);
    }
}
