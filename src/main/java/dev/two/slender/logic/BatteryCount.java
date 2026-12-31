package dev.two.slender.logic;

/** Cuántas pilas salen en una partida: las de la config y, en un mapa muy grande, hasta el doble (1.22). Puro. */
public final class BatteryCount {
    /** Hasta aquí, en bloques de planta, un mapa es de los de siempre. */
    private static final double USUAL = 200 * 200;

    private BatteryCount() {
    }

    /** Como mucho la mitad de los sitios, para que no salgan siempre en los mismos; nunca menos que las de la config. */
    public static int of(int perGame, int spots, int width, int depth) {
        double bigger = Math.clamp(Math.sqrt(width * (double) depth / USUAL), 1.0, 2.0);
        return Math.max(perGame, Math.min((int) Math.round(perGame * bigger), (spots + 1) / 2));
    }
}
