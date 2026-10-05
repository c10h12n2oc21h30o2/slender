package dev.two.slender.game;

import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.List;

/**
 * Pista de la salida en la huida (1.11): una campana que suena desde la salida (se oye lejos y del lado de donde
 * viene) y chispas de alma en la reja y en una columna que sube hasta por encima del suelo. Puro.
 */
public final class EscapeBeacon {
    /** Chispas cada medio segundo; campana cada 5 s. */
    public static final long SPARK_TICKS = 10;
    public static final long BELL_TICKS = 100;
    /** El sonido llega a 16 bloques por unidad de volumen: unos 160 bloques. */
    public static final float BELL_VOLUME = 10F;
    /** La columna acaba estos bloques por encima del suelo, y nunca sube más de MAX_HEIGHT desde la salida. */
    public static final int ABOVE = 6;
    public static final int MAX_HEIGHT = 48;

    private final long start;

    public EscapeBeacon(long startTick) {
        this.start = startTick;
    }

    /** Game avanza de STEP en STEP ticks. */
    public static final long STEP = 2;

    /**
     * La reja se abre entre dos pasos de Game (al coger la última página), así que su tick es el del paso anterior:
     * se empieza en el siguiente para que la campana y las chispas salgan ya, no 5 s después.
     */
    public static EscapeBeacon openedAfter(long lastStepTick) {
        return new EscapeBeacon(lastStepTick + STEP);
    }

    public boolean sparks(long tick) {
        return tick >= this.start && (tick - this.start) % SPARK_TICKS == 0;
    }

    public boolean bell(long tick) {
        return tick >= this.start && (tick - this.start) % BELL_TICKS == 0;
    }

    /** Alturas de la columna, de la salida hacia arriba cada `step`, hasta ABOVE sobre el suelo (o sobre la salida). */
    public static List<Double> column(double fromY, int surfaceY, double step) {
        double top = Math.min(Math.max(surfaceY, Math.floor(fromY)) + ABOVE, fromY + MAX_HEIGHT);
        List<Double> out = new ArrayList<>();
        for (double y = fromY; y <= top + 1e-9; y += step) {
            out.add(y);
        }
        return out;
    }

    /** {x, y, z}: centro de la caja de la salida en planta, a la altura de su suelo. */
    public static double[] center(BlockPos a, BlockPos b) {
        return new double[]{(Math.min(a.x(), b.x()) + Math.max(a.x(), b.x()) + 1) / 2.0, Math.min(a.y(), b.y()),
            (Math.min(a.z(), b.z()) + Math.max(a.z(), b.z()) + 1) / 2.0};
    }
}
