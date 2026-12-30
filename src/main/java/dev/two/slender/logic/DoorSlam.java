package dev.two.slender.logic;

import dev.two.slender.map.BlockPos;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/** Qué puerta se cierra a tu espalda, y cuándo (1.19): la que acabas de cruzar, de vez en cuando y sin que la veas. Puro. */
public final class DoorSlam {
    /** Ticks desde el principio de la partida hasta la primera, y entre una y otra. */
    private static final int FIRST = 600;
    private static final int LEAST = 800;
    private static final int EXTRA = 800;
    /** Lo que se recuerda por dónde has pasado. */
    private static final int MEMORY = 80;

    private static final class Walker {
        BlockPos crossed;
        long at;
        long next = FIRST;
    }

    private final Random rnd;
    private final Map<UUID, Walker> walkers = new HashMap<>();

    public DoorSlam(Random rnd) {
        this.rnd = rnd;
    }

    /** ¿Es una puerta de las que se abren con la mano? */
    public static boolean door(String name) {
        return name.endsWith("_door") && !name.equals("iron_door");
    }

    /**
     * Cada pocos ticks.
     *
     * @param open las puertas abiertas de alrededor (su mitad de abajo)
     * @param tick desde el principio de la partida
     */
    public Optional<BlockPos> step(UUID id, double x, double y, double z, double yaw, Collection<BlockPos> open, long tick) {
        Walker w = this.walkers.computeIfAbsent(id, k -> new Walker());
        for (BlockPos d : open) {
            if (Math.hypot(d.x() + 0.5 - x, d.z() + 0.5 - z) < 0.9 && Math.abs(d.y() - y) < 1.5) {
                w.crossed = d;
                w.at = tick;
                return Optional.empty();
            }
        }
        if (w.crossed == null || tick < w.next || tick - w.at > MEMORY || !open.contains(w.crossed)) {
            return Optional.empty();
        }
        double dx = w.crossed.x() + 0.5 - x;
        double dz = w.crossed.z() + 0.5 - z;
        double d = Math.hypot(dx, dz);
        double facing = (-Math.sin(Math.toRadians(yaw)) * dx + Math.cos(Math.toRadians(yaw)) * dz) / d;
        if (d < 1.8 || d > 4.5 || facing > -0.2) {
            return Optional.empty();
        }
        BlockPos slammed = w.crossed;
        w.crossed = null;
        w.next = tick + LEAST + this.rnd.nextInt(EXTRA);
        return Optional.of(slammed);
    }
}
