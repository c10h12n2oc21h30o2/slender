package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import org.bukkit.Sound;
import org.junit.jupiter.api.Test;

/** 1.17: las ambientaciones largas, todas al mismo volumen y con su duración de verdad. */
class DroneTest {
    @Test
    void theyAllExistInTheGame() {
        for (Drone d : Drone.values()) {
            if (!d.own()) {
                assertDoesNotThrow(() -> Sound.class.getField(d.sound), d.sound);
            }
        }
    }

    /** 1.20: los propios son los fondos del paquete, y miden lo que dice su lista. */
    @Test
    void theOwnOnesAreAllTheOnesInThePack() {
        List<Drone> own = Arrays.stream(Drone.values()).filter(Drone::own).toList();
        assertEquals(new TreeSet<>(Tones.PACK.group("fondo")), new TreeSet<>(own.stream().map(d -> d.sound).toList()));
        for (Drone d : own) {
            Tones.Tone t = Tones.PACK.get(d.sound).orElseThrow();
            assertEquals(t.level(), d.level, d.sound);
            assertEquals(t.seconds(), d.seconds, d.sound);
        }
        assertTrue(own.stream().anyMatch(d -> d.from == 0), "alguno desde el principio");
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
        assertTrue(Arrays.stream(Drone.values()).filter(d -> !d.own() && d.from <= 0).count() >= 4);
        assertTrue(Arrays.stream(Drone.values()).filter(d -> !d.own() && d.from <= 0.5).count() >= 7);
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
