package dev.two.slender.game;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * La corriente del lago de Terrenos, por jugador: fuera de la zona avisa (como mucho cada warnEvery s) y empuja;
 * tras returnSeconds fuera, o a más de returnDistance del límite, lo devuelve a la orilla. Puro.
 */
public final class LakeCurrent {
    public enum Action { NONE, PUSH, WARN_PUSH, RETURN }

    /** Cada cuántos ticks de partida va la corriente (Game avanza de 2 en 2) y los segundos que cuenta cada paso. */
    public static final long EVERY_TICKS = 4;
    public static final double DT = EVERY_TICKS / 20.0;

    public static boolean due(long tick) {
        return tick % EVERY_TICKS == 0;
    }

    private final double returnSeconds;
    private final double returnDistance;
    private final double warnEvery;
    private final Map<UUID, double[]> state = new HashMap<>();

    public LakeCurrent(double returnSeconds, double returnDistance, double warnEvery) {
        this.returnSeconds = returnSeconds;
        this.returnDistance = returnDistance;
        this.warnEvery = warnEvery;
    }

    /** {segundos fuera, segundos desde el último aviso}. */
    public Action step(UUID id, boolean outside, double distanceOutside, double dt) {
        double[] s = this.state.computeIfAbsent(id, k -> new double[]{0, Double.MAX_VALUE / 2});
        s[1] += dt;
        if (!outside) {
            s[0] = 0;
            return Action.NONE;
        }
        s[0] += dt;
        if (s[0] >= this.returnSeconds || distanceOutside > this.returnDistance) {
            s[0] = 0;
            return Action.RETURN;
        }
        if (s[1] >= this.warnEvery) {
            s[1] = 0;
            return Action.WARN_PUSH;
        }
        return Action.PUSH;
    }

    public void forget(UUID id) {
        this.state.remove(id);
    }

    public void clear() {
        this.state.clear();
    }
}
