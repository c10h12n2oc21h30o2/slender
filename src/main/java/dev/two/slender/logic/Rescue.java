package dev.two.slender.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Cuándo hay que sacar a alguien de donde no hay salida (1.19): tras unos segundos seguidos allí. Puro. */
public final class Rescue {
    /** Cada cuántos ticks de partida se mira, y los segundos que cuenta cada vez. */
    public static final long EVERY_TICKS = 10;
    public static final double DT = EVERY_TICKS / 20.0;

    private final double seconds;
    private final Map<UUID, Double> trapped = new HashMap<>();

    /** @param seconds 0 = nunca */
    public Rescue(double seconds) {
        this.seconds = seconds;
    }

    public static boolean due(long tick) {
        return tick % EVERY_TICKS == 0;
    }

    /** true: sácalo ya. En el aire no se sabe dónde está: quien salta en un hoyo sigue en él, y nadie empieza a contar ahí. */
    public boolean step(UUID id, WayOut.Place at, double dt) {
        if (this.seconds <= 0 || at == WayOut.Place.OUT) {
            this.trapped.remove(id);
            return false;
        }
        if (at == WayOut.Place.UNKNOWN && !this.trapped.containsKey(id)) {
            return false;
        }
        double t = this.trapped.merge(id, dt, Double::sum);
        if (t < this.seconds - 1e-9) {
            return false;
        }
        this.trapped.remove(id);
        return true;
    }

    public void forget(UUID id) {
        this.trapped.remove(id);
    }

    public void clear() {
        this.trapped.clear();
    }
}
