package dev.two.slender.logic;

public final class EscapeTime {
    public static final double PACE = 1.8;
    /** Con el camino andando ya medido (1.16): la flecha lo sigue, así que basta con menos margen por bloque. */
    public static final double PATH_PACE = 2.5;

    private EscapeTime() {
    }

    public static int seconds(int base, double walk) {
        return Math.max(base, (int)Math.ceil(walk / PACE));
    }

    /** Según lo que hay que andar (0 = no se sabe); nunca menos que con la línea recta. */
    public static int seconds(int minimum, double straight, double walking) {
        return Math.max(seconds(minimum, straight), (int) Math.ceil(walking / PATH_PACE));
    }
}
