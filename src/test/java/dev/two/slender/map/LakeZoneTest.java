package dev.two.slender.map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Zona del lago de Terrenos: columnas x + z·W del schem, desplazadas al mundo. */
class LakeZoneTest {
    /** Un cuadrado de 10×10 (x 5..14, z 5..14) en un schem de 30×30 con origen en el mundo (100, 200). */
    private static LakeZone square() {
        List<Integer> cells = new ArrayList<>();
        for (int z = 5; z <= 14; z++) {
            for (int x = 5; x <= 14; x++) {
                cells.add(x + z * 30);
            }
        }
        return new LakeZone(cells.stream().mapToInt(Integer::intValue).sorted().toArray(), 30, 30, 100, 200);
    }

    @Test
    void containsInWorldCoordinates() {
        LakeZone z = square();
        assertTrue(z.contains(105.5, 205.5));
        assertTrue(z.contains(114.9, 214.9));
        assertFalse(z.contains(115.0, 210));
        assertFalse(z.contains(99, 210), "fuera del schem");
    }

    @Test
    void nearestInsideAndDistance() {
        LakeZone z = square();
        assertArrayEquals(new int[]{114, 210}, z.nearestInside(120.5, 210.5, 20).orElseThrow());
        assertEquals(0, z.distanceOutside(110, 210, 20), 1e-9);
        assertEquals(6, z.distanceOutside(120.5, 210.5, 20), 1e-9);
        assertTrue(z.nearestInside(160, 210, 20).isEmpty(), "más allá del radio de búsqueda");
        assertEquals(21, z.distanceOutside(160, 210, 20), 1e-9);
    }

    /** Muro de niebla (1.12): columnas del borde (dentro, con un vecino fuera) cerca del jugador. */
    @Test
    void edgeNearThePlayer() {
        LakeZone z = square();
        assertTrue(z.edgeNear(110, 210, 3).isEmpty(), "en el centro no hay borde cerca");
        List<int[]> e = z.edgeNear(113.5, 210.5, 3);
        assertFalse(e.isEmpty());
        for (int[] c : e) {
            assertTrue(c[0] == 114 || c[0] == 105 || c[1] == 205 || c[1] == 214, "no es borde: " + c[0] + "," + c[1]);
            assertTrue(Math.hypot(c[0] + 0.5 - 113.5, c[1] + 0.5 - 210.5) <= 3, "lejos");
        }
        assertTrue(e.stream().anyMatch(c -> c[0] == 114 && c[1] == 210));
        assertEquals(0, z.edgeNear(160, 210, 3).size(), "fuera y lejos");
    }
}
