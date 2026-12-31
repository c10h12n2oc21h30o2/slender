package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Yaw de Minecraft: 0 = sur (+z), 90 = oeste (−x), 180 = norte (−z), 270 = este (+x). */
class MapArrowTest {
    @Test
    void relativeToWhereYouLook() {
        assertEquals("↑", MapArrow.arrow(0, 0, 10));
        assertEquals("↓", MapArrow.arrow(0, 0, -10));
        assertEquals("←", MapArrow.arrow(0, 10, 0), "mirando al sur, el este queda a la izquierda");
        assertEquals("→", MapArrow.arrow(0, -10, 0));
        assertEquals("↑", MapArrow.arrow(90, -10, 0));
        assertEquals("↗", MapArrow.arrow(180, 10, -10), "mirando al norte, el noreste");
        assertEquals("↑", MapArrow.arrow(-90, 10, 0), "yaw negativo: -90 es el este");
    }

    /** 1.22: sin camino conocido, la de su piso antes que la de encima. */
    @Test
    void theNearestOnTheSameFloorBeatsTheOneOverhead() {
        double[] overhead = {2, 78, 0};
        double[] sameFloor = {20, 70, 0};
        assertSame(sameFloor, MapArrow.nearest(List.of(overhead, sameFloor), 0, 70, 0).orElseThrow());
        assertSame(overhead, MapArrow.nearest(List.of(overhead, new double[]{60, 70, 0}), 0, 70, 0).orElseThrow());
        assertTrue(MapArrow.nearest(List.of(), 0, 70, 0).isEmpty());
    }
}
