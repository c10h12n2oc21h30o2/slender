package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.two.slender.logic.WayOut;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** 1.13: flecha y distancia a la salida durante la huida. */
class ExitHintTest {
    /** Centro y suelo de la salida, como los da EscapeBeacon.center. */
    private static final double[] EXIT = {0.0, 58.0, 100.0};

    @Test
    void pointsToTheExitFromWhereThePlayerLooks() {
        ExitHint h = ExitHint.from(0, 58, 4, 0F, EXIT); // yaw 0 = mirando al sur, hacia la salida
        assertEquals("↑", h.arrow());
        assertEquals(96, h.distance());
        assertEquals("↓", ExitHint.from(0, 58, 4, 180F, EXIT).arrow());
        assertEquals("→", ExitHint.from(0, 58, 4, -90F, EXIT).arrow()); // mirando al este, el sur queda a la derecha
    }

    @Test
    void theDistanceIsOnTheGround() {
        assertEquals(96, ExitHint.from(0, 89, 4, 0F, EXIT).distance());
    }

    @Test
    void saysWhenTheExitIsWellBelowOrAbove() {
        ExitHint below = ExitHint.from(0, 89, 4, 0F, EXIT);
        assertEquals("salida-abajo", below.heightKey());
        assertEquals(31, below.height());
        ExitHint above = ExitHint.from(0, 52, 4, 0F, EXIT);
        assertEquals("salida-arriba", above.heightKey());
        assertEquals(6, above.height());
        assertEquals("", ExitHint.from(0, 61, 4, 0F, EXIT).heightKey());
    }

    /** 1.21: lo mismo vale para ir a por la cabeza. */
    @Test
    void byTheWayIfKnownAndStraightIfNot() {
        WayOut.Way way = new WayOut.Way(240.4, 240.4, 6.5, 58, 4.0);
        assertEquals(ExitHint.along(0, 58, 4, 0F, EXIT, 6.5, 4.0, 240.4), ExitHint.to(0, 58, 4, 0F, EXIT, Optional.of(way)));
        assertEquals(ExitHint.from(0, 58, 4, 0F, EXIT), ExitHint.to(0, 58, 4, 0F, EXIT, Optional.empty()));
    }

    @Test
    void followsTheCorridorWhenItKnowsTheWay() {
        // la salida queda al sur, pero el camino sale hacia el este
        ExitHint h = ExitHint.along(0, 58, 4, 0F, EXIT, 6.5, 4.0, 240.4);
        assertEquals("←", h.arrow()); // mirando al sur, el este queda a la izquierda
        assertEquals(240, h.distance());
        assertEquals("salida-abajo", ExitHint.along(0, 89, 4, 0F, EXIT, 6.5, 4.0, 240.4).heightKey());
    }
}
