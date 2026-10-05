package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
