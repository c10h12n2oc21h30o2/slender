package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.FigureShape.Pose;
import dev.two.slender.logic.PhonePose.Angles;
import org.junit.jupiter.api.Test;

class PhonePoseTest {
    @Test
    void headCarriesTiltHandsAndStoop() {
        assertEquals(new Angles(74, 0, 0), PhonePose.head(Pose.FOLDED));
        assertEquals(new Angles(26, 99, 99), PhonePose.head(new Pose(1, 0, -24, 1, 1)));
        assertEquals(new Angles(50, 50, 37), PhonePose.head(new Pose(1, 0, 0, 0.5, 0.375)));
    }

    @Test
    void bodyCarriesTentaclesAndHurry() {
        assertEquals(new Angles(50, 14, 0), PhonePose.body(new Pose(1, 0, 0, 0, 0), 14));
        assertEquals(new Angles(6, 0, 0), PhonePose.body(Pose.FOLDED, 0));
        assertEquals(new Angles(60, 99, 0), PhonePose.body(new Pose(1.2, 0, 0, 0, 0), 400));
    }

    /** El móvil los lee todos juntos en un número, y solo si ninguno pasa de 99 (Geyser les quita las centenas). */
    @Test
    void nothingGoesOver99() {
        for (double wild : new double[]{-9, 0, 0.3, 1, 1.2, 9, 80}) {
            for (Angles a : new Angles[]{PhonePose.head(new Pose(wild, 0, wild * 20, wild, wild)), PhonePose.body(new Pose(wild, 0, 0, 0, 0), (int) wild)}) {
                assertTrue(a.x() >= 0 && a.x() <= 99 && a.y() >= 0 && a.y() <= 99 && a.z() >= 0 && a.z() <= 99, a.toString());
            }
        }
        assertEquals(503712, new Angles(50, 37, 12).number());
    }

    /** Un cero es que todavía no ha llegado nada, y la figura no se pinta. */
    @Test
    void theHeadIsNeverZero() {
        assertTrue(PhonePose.head(new Pose(0, 0, -90, 0, 0)).number() > 0);
    }
}
