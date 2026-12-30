package dev.two.slender.logic;

import java.util.Optional;

/**
 * El guion de la muerte (1.17), tick a tick: te gira la cabeza, lo ves plantado en lo oscuro, se te echa encima, te
 * mira y todo se va a negro. Las distancias, del ojo al centro de la figura. Puro.
 */
public final class DeathShot {
    /** Aparece, se lanza, te alcanza, negro, se enseña el resultado y se acaba. */
    public static final int SEEN = 6;
    public static final int LUNGE = 13;
    public static final int HIT = 17;
    public static final int BLACK = 47;
    public static final int RESULT = BLACK + 8;
    public static final int END = BLACK + 30;
    public static final double FAR = 2.3;
    public static final double NEAR = 0.88;
    public static final double CLOSEST = 0.74;
    /** Cada cuántos ticks tuerce la cabeza cuando ya lo tiene. */
    private static final int SPASM = 6;
    /** Lo que ocupa la cabeza por detrás de su centro, para no meterla en la pared. */
    public static final double HEAD = 0.4;

    private DeathShot() {
    }

    /** Hacia dónde se le pone (yaw, 0..360) y a qué distancia empieza. */
    public record Side(double yaw, double start) {
    }

    /** Cuánto del giro lleva la cabeza (0..1): un tirón de una quinta parte de segundo. */
    public static double turn(int t) {
        double left = Math.max(0, 1 - (t + 1) / 5.0);
        return 1 - left * left;
    }

    public static double distance(int t, double start) {
        double near = Math.min(NEAR, start);
        if (t <= LUNGE) {
            return start;
        }
        if (t <= HIT) {
            double k = (t - LUNGE) / (double) (HIT - LUNGE);
            return start + (near - start) * k * k;
        }
        double k = Math.min(1, (t - HIT) / (double) (BLACK - HIT));
        return near + (Math.min(CLOSEST, start) - near) * k;
    }

    /** La luz que le da en la cara. Los dos parpadeos van separados: más de tres destellos por segundo son peligrosos. */
    public static int light(int t) {
        if (t >= BLACK) {
            return 0;
        }
        if (t < LUNGE) {
            return 6;
        }
        return t == 27 || t == 28 || t == 37 || t == 38 ? 3 : 15;
    }

    /** La postura que empieza en ese tick (1.18): abre los tentáculos, se lanza con las manos por delante y da espasmos. */
    public static Optional<FigureMotion.Step> pose(int t) {
        if (t == SEEN + 1) {
            return step(new FigureShape.Pose(1, 0, 24, 0, 0), LUNGE - t);
        }
        if (t == LUNGE) {
            return step(new FigureShape.Pose(1.2, 1, 12, 1, 0), HIT - t);
        }
        int held = t - HIT;
        if (held > 0 && t < BLACK && held % SPASM == 0) {
            int n = held / SPASM;
            return step(new FigureShape.Pose(1.2, 1 + n * 1.3, n % 2 == 0 ? 20 : -22, 1, 0), 3);
        }
        return Optional.empty();
    }

    private static Optional<FigureMotion.Step> step(FigureShape.Pose pose, int ticks) {
        return Optional.of(new FigureMotion.Step(pose, ticks));
    }

    /**
     * El sitio más cercano a donde se quiere en el que quepa entero; si no hay ninguno, donde más hueco haya.
     *
     * @param room   hueco libre desde los ojos hacia i·360/n grados
     * @param wanted yaw preferido
     */
    public static Side side(double[] room, double wanted) {
        int best = 0;
        for (int i = 1; i < room.length; i++) {
            double a = Math.min(room[i], FAR + HEAD);
            double b = Math.min(room[best], FAR + HEAD);
            if (a > b || a == b && turnTo(yaw(i, room), wanted) < turnTo(yaw(best, room), wanted)) {
                best = i;
            }
        }
        return new Side(yaw(best, room), Math.max(CLOSEST, Math.min(FAR, room[best] - HEAD)));
    }

    private static double yaw(int i, double[] room) {
        return i * 360.0 / room.length;
    }

    /** Grados que hay de un yaw a otro por el lado corto. */
    private static double turnTo(double a, double b) {
        return Math.abs(shortest(a, b));
    }

    /** De a hasta b por el lado corto, en −180..180. */
    public static double shortest(double a, double b) {
        double d = (b - a) % 360;
        return d > 180 ? d - 360 : d < -180 ? d + 360 : d;
    }
}
