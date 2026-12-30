package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.bukkit.Sound;
import org.junit.jupiter.api.Test;

/** 1.17: las ambientaciones largas, todas al mismo volumen y con su duración de verdad. */
class DroneTest {
    @Test
    void theyAllExistInTheGame() {
        for (Drone d : Drone.values()) {
            assertDoesNotThrow(() -> Sound.class.getField(d.sound), d.sound);
        }
    }

    @Test
    void theyAllReachThePlayerAtTheSameLevel() {
        for (Drone d : Drone.values()) {
            assertTrue(d.volume() > 0 && d.volume() <= 1, d + " " + d.volume());
            assertTrue(Math.abs(Loudness.reach(d.level, d.volume(), d.blocks) - Drone.LEVEL) < 0.5, d + "");
        }
    }

    @Test
    void variedFromTheStartAndMoreAsThePagesAdd() {
        assertTrue(Arrays.stream(Drone.values()).filter(d -> d.from <= 0).count() >= 4);
        assertTrue(Arrays.stream(Drone.values()).filter(d -> d.from <= 0.5).count() >= 7);
        assertTrue(Arrays.stream(Drone.values()).allMatch(d -> d.from < 1));
    }

    /** Más grave es más lento: a la mitad de tono, el doble de largo. */
    @Test
    void theNextOneWaitsForTheWholeSound() {
        for (Drone d : Drone.values()) {
            assertTrue(d.ticks() >= d.seconds / d.pitch * 20 - 1, d + "");
        }
    }
}
