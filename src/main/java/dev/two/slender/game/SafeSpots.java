package dev.two.slender.game;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Último sitio seguro de cada jugador (1.12): una vez por segundo se apunta dónde está si pisa suelo firme dentro del
 * mapa; al salirse o caer al vacío vuelve al más antiguo de los últimos KEEP segundos, no a un spawn al azar. Puro.
 */
public final class SafeSpots {
    public static final long EVERY_TICKS = 20;
    public static final int KEEP = 4;

    private final Map<UUID, ArrayDeque<double[]>> spots = new HashMap<>();

    /** ¿Toca apuntar en este paso de Game? */
    public static boolean due(long tick) {
        return tick % EVERY_TICKS == 0;
    }

    public void record(UUID id, double x, double y, double z, float yaw, float pitch, boolean safe) {
        if (!safe) {
            return;
        }
        ArrayDeque<double[]> q = this.spots.computeIfAbsent(id, k -> new ArrayDeque<>());
        q.addLast(new double[]{x, y, z, yaw, pitch});
        while (q.size() > KEEP) {
            q.removeFirst();
        }
    }

    /** {x, y, z, yaw, pitch} de hace unos segundos; vacío si no hay nada apuntado. */
    public Optional<double[]> back(UUID id) {
        ArrayDeque<double[]> q = this.spots.get(id);
        return q == null || q.isEmpty() ? Optional.empty() : Optional.of(q.peekFirst().clone());
    }

    public void forget(UUID id) {
        this.spots.remove(id);
    }

    public void clear() {
        this.spots.clear();
    }
}
