package dev.two.slender.logic;

import java.util.Random;

/** Algo que corre a su alrededor, cada vez más cerca, y se para (1.22): por dónde va. Puro. */
public final class Circling {
    /** LATE: no lo ha buscado, que salga igual. */
    public enum Kind { NONE, STEP, STOP, LATE }

    /** @param angle hacia dónde está, en grados de los del mapa @param away a cuántos bloques */
    public record Event(Kind kind, double angle, double away) {
    }

    /** Lo que corre (ticks), las vueltas que da y de dónde a dónde. */
    private static final int RUNS = 130;
    private static final double TURNS = 1.35;
    private static final double FAR = 11;
    private static final double CLOSE = 5.5;
    /** Entre pisada y pisada, y lo que espera parado (ticks). */
    private static final int STRIDE = 4;
    private static final int WAITS = 70;

    private final long start;
    private final double from;
    private final int side;
    private long stopped = -1;
    private boolean late;

    public Circling(long start, Random rnd) {
        this.start = start;
        this.from = rnd.nextDouble(360);
        this.side = rnd.nextBoolean() ? 1 : -1;
    }

    /** Cada 2 ticks. */
    public Event step(long tick) {
        long t = tick - this.start;
        if (this.stopped >= 0) {
            this.late = !this.late && tick - this.stopped == WAITS;
            return this.at(RUNS, this.late ? Kind.LATE : Kind.NONE);
        }
        if (t >= RUNS) {
            this.stopped = tick;
            return this.at(RUNS, Kind.STOP);
        }
        return this.at(t, t % STRIDE == 0 ? Kind.STEP : Kind.NONE);
    }

    private Event at(long t, Kind kind) {
        double k = (double) t / RUNS;
        // va cogiendo carrera
        double turned = 360 * TURNS * (0.75 * k + 0.25 * k * k);
        return new Event(kind, this.from + this.side * turned, FAR - (FAR - CLOSE) * k);
    }

    /** Ya se ha parado: lo ha oído correr, seguro. */
    public boolean noticed() {
        return this.stopped >= 0;
    }
}
