package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.BlockPos;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 1.19: la puerta que se cierra a tu espalda. */
class DoorSlamTest {
    private static final BlockPos DOOR = new BlockPos(0, 64, 0);
    private final UUID id = UUID.randomUUID();
    private final DoorSlam slam = new DoorSlam(new Random(1));

    /** Cruza la puerta hacia +z (yaw 0) desde el tick dado y sigue andando; qué puerta se cierra, y a qué distancia. */
    private double walk(long tick, float yaw, Collection<BlockPos> open) {
        for (int i = 0; i < 40; i++) {
            double z = -1 + 0.4 * i;
            if (this.slam.step(this.id, 0.5, 64, z, yaw, open, tick + 2L * i).filter(DOOR::equals).isPresent()) {
                return z - 0.5;
            }
        }
        return -1;
    }

    @Test
    void itSlamsBehindYouOnceYouAreThrough() {
        double d = this.walk(10_000, 0, List.of(DOOR));
        assertTrue(d > 1.5 && d < 4.5, "ni en la cara ni cuando ya no se nota: " + d);
    }

    @Test
    void onlyWithYourBackToIt() {
        assertEquals(-1, this.walk(10_000, 180, List.of(DOOR)), "andando de espaldas la está viendo");
    }

    @Test
    void aDoorYouDidNotCrossDoesNotMove() {
        assertEquals(-1, this.walk(10_000, 0, List.of(new BlockPos(3, 64, 0))));
        assertEquals(-1, this.walk(10_000, 0, List.of(new BlockPos(0, 69, 0))), "ni la del piso de arriba");
        assertEquals(-1, this.walk(10_000, 0, List.of()));
    }

    /** Si pasara con todas, a la tercera ya no asusta. */
    @Test
    void notEveryDoor() {
        assertEquals(-1, this.walk(0, 0, List.of(DOOR)), "nada más empezar, no");
        assertTrue(this.walk(10_000, 0, List.of(DOOR)) > 0);
        assertEquals(-1, this.walk(10_300, 0, List.of(DOOR)), "la siguiente, no");
        assertTrue(this.walk(13_000, 0, List.of(DOOR)) > 0);
    }
}
