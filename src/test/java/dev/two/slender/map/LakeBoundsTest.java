package dev.two.slender.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A dónde devuelve la corriente: a la celda de suelo más cercana al punto de la zona más cercano. */
class LakeBoundsTest {
    @Test
    void shoreIsTheNearestFloorToTheZoneEdge() {
        int[] cells = new int[100];
        for (int i = 0; i < 100; i++) {
            cells[i] = (i % 10) + (i / 10) * 30;  // x 0..9, z 0..9 en un schem de 30 de ancho
        }
        LakeZone zone = new LakeZone(cells, 30, 30, 0, 0);
        List<BlockPos> floor = List.of(new BlockPos(1, 64, 1), new BlockPos(8, 70, 5), new BlockPos(5, 66, 9));
        LakeBounds b = new LakeBounds(zone, floor);
        assertEquals(new BlockPos(8, 70, 5), b.shore(15, 5).orElseThrow());
        assertEquals(new BlockPos(5, 66, 9), b.shore(5, 14).orElseThrow());
        assertTrue(new LakeBounds(zone, List.of()).shore(15, 5).isEmpty());
    }
}
