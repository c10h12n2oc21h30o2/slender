package dev.two.slender.game;

import java.util.List;
import java.util.Random;

/**
 * Pista de la página perdida (1.12): si pasan `hintSeconds` sin que nadie coja una página, la que queda más cerca de
 * algún superviviente susurra (papel) cada 12–20 s al azar, y solo se oye a 18 bloques. Se calla al coger una. Puro.
 */
public final class PageWhisper {
    public static final double RANGE = 18.0;
    /** El sonido llega a 16 bloques por unidad de volumen. */
    public static final float VOLUME = (float) (RANGE / 16.0);
    public static final double MIN_EVERY = 12.0;
    public static final double MAX_EVERY = 20.0;

    private final long silentTicks;
    private long lastPage;
    private long next = -1;

    /** hintSeconds ≤ 0: quitada. */
    public PageWhisper(int hintSeconds, long nowTick) {
        this.silentTicks = hintSeconds <= 0 ? -1 : hintSeconds * 20L;
        this.lastPage = nowTick;
    }

    public void pageFound(long tick) {
        this.lastPage = tick;
        this.next = -1;
    }

    /** ¿Susurra en este paso? Si sí, deja programado el siguiente (12–20 s). */
    public boolean due(long tick, Random rnd) {
        if (this.silentTicks < 0 || tick - this.lastPage < this.silentTicks) {
            return false;
        }
        if (this.next < 0) {
            this.next = tick;
        }
        if (tick < this.next) {
            return false;
        }
        this.next = tick + Math.round((MIN_EVERY + rnd.nextDouble() * (MAX_EVERY - MIN_EVERY)) * 20.0);
        return true;
    }

    /** Índice de la página (x, y, z) más cercana a cualquiera de los jugadores; -1 si no hay páginas o jugadores. */
    public static int nearest(List<double[]> pages, List<double[]> players) {
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < pages.size(); i++) {
            double[] p = pages.get(i);
            for (double[] q : players) {
                double d = (p[0] - q[0]) * (p[0] - q[0]) + (p[1] - q[1]) * (p[1] - q[1]) + (p[2] - q[2]) * (p[2] - q[2]);
                if (d < bd) {
                    bd = d;
                    best = i;
                }
            }
        }
        return best;
    }
}
