package dev.two.slender.logic;

/** La hora de una partida (1.19): empieza al anochecer, cada página baja el sol y la huida es con el cielo rojo. Puro. */
public final class Dusk {
    public static final long START = 12300;
    public static final long NIGHT = 13650;
    public static final long RED = 12900;
    /** Lo que se mueve el sol cada segundo, en ticks de reloj: bajando con las páginas y al abrirse la salida. */
    private static final long SINKING = 12;
    private static final long REDDENING = 120;
    private static final int PHASES = 7;

    private Dusk() {
    }

    /** @param done cuánto se lleva hecho, de 0 a 1 */
    public static long target(double done, boolean escape) {
        return escape ? RED : START + Math.round((NIGHT - START) * Math.max(0, Math.min(1, done)));
    }

    /** La hora un segundo después: hacia la que toca, sin saltos. */
    public static long towards(long now, long target, boolean escape) {
        long step = escape ? REDDENING : SINKING;
        return now + Math.max(-step, Math.min(step, target - now));
    }

    /** Lo que va de la noche entera, con {@code done} de 0 a 1 en esta fase. */
    public static double night(int phase, double done) {
        return (phase - 1 + Math.max(0, Math.min(1, done))) / PHASES;
    }
}
