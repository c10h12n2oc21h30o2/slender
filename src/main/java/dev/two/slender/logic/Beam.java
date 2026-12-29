package dev.two.slender.logic;

import java.util.OptionalLong;
import java.util.function.LongPredicate;

/**
 * El foco de una linterna, estabilizado. La celda iluminada se queda quieta mientras la mirada no se aparte de ella
 * (unos 10°), no se haya andado casi un bloque hacia ella y la distancia a la que llega la vista no cambie de
 * verdad: dos pasos seguidos más corta (una pared) o tres más larga (así el marco de una puerta no la hace saltar).
 * Puro.
 */
public final class Beam {
    private static final double CHANGE = 1.5;
    /** Andando, el foco avanza de bloque en bloque. */
    private static final double FOLLOW = 0.8;
    private static final int NEARER_STEPS = 2;
    private static final int FARTHER_STEPS = 3;
    private Long held;
    private double pickHit;
    private double pickAhead;
    private int nearer;
    private int farther;

    /**
     * @param e    ojo (x, y, z) y d dirección unitaria
     * @param hit  distancia a la que llega la vista (o el alcance)
     * @param free qué celdas pueden llevar la luz
     */
    public OptionalLong aim(double ex, double ey, double ez, double dx, double dy, double dz, double hit, LongPredicate free) {
        this.nearer = hit < this.pickHit - CHANGE ? this.nearer + 1 : 0;
        this.farther = hit > this.pickHit + CHANGE ? this.farther + 1 : 0;
        if (this.held != null && this.nearer < NEARER_STEPS && this.farther < FARTHER_STEPS && free.test(this.held)) {
            double[] at = ahead(this.held, ex, ey, ez, dx, dy, dz);
            if (at[1] <= Math.max(1.2, at[0] * 0.18) && Math.abs(at[0] - this.pickAhead) <= FOLLOW) {
                return OptionalLong.of(this.held);
            }
        }
        this.held = null;
        this.pickHit = hit;
        this.nearer = 0;
        this.farther = 0;
        for (int back = 0; back <= 4 && this.held == null; back++) {
            double d = Math.max(0.5, hit - back);
            long cell = LightDiff.pack(floor(ex + dx * d), floor(ey + dy * d), floor(ez + dz * d));
            if (free.test(cell)) {
                this.held = cell;
                this.pickAhead = ahead(cell, ex, ey, ez, dx, dy, dz)[0];
            }
        }
        return this.held == null ? OptionalLong.empty() : OptionalLong.of(this.held);
    }

    public void forget() {
        this.held = null;
    }

    /** {cuánto queda por delante el centro de la celda, cuánto se aparta de la línea de la mirada}. */
    private static double[] ahead(long cell, double ex, double ey, double ez, double dx, double dy, double dz) {
        double x = LightDiff.unpackX(cell) + 0.5 - ex;
        double y = LightDiff.unpackY(cell) + 0.5 - ey;
        double z = LightDiff.unpackZ(cell) + 0.5 - ez;
        double along = x * dx + y * dy + z * dz;
        return new double[] {along, Math.sqrt(Math.max(0.0, x * x + y * y + z * z - along * along))};
    }

    private static int floor(double v) {
        return (int) Math.floor(v);
    }
}
