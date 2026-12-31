package dev.two.slender.logic;

/**
 * El doble de quien juega solo (1.21): anda por donde ha pasado él, un poco más despacio. Alumbrado se para y, si le dura, se
 * deshace; si lo alcanza, es Slender. Los tiempos, en segundos de partida. Puro.
 */
public final class Twin {
    /** Anda, alumbrado, deshecho, lo ha alcanzado o se ha cansado. */
    public enum Event { WALK, LIT, FADE, TOUCH, GONE }

    /** A esto lo ha alcanzado (bloques). */
    public static final double TOUCH = 1.4;
    /** Lo más que se corre, saltando (bloques por segundo). */
    private static final double RUN = 7.5;
    /** Lo que se recupera por cada segundo sin luz. */
    private static final double RECOVERS = 0.5;
    /** Hasta dónde le sube la estática: asusta, no mata. */
    private static final double CAP = 90;

    private final double speed;
    private final double light;
    private final double end;
    private double along;
    private double lit;
    private double last;

    /**
     * @param along en qué punto del camino empieza
     * @param light los segundos de luz que lo deshacen
     * @param lasts lo que tarda en cansarse
     */
    public Twin(double along, double speed, double light, double lasts, double now) {
        this.along = along;
        this.speed = speed;
        this.light = light;
        this.end = now + lasts;
        this.last = now;
    }

    /** El camino que hace falta recordar para que, mientras dure, no se quede sin él aunque el jugador no pare de correr. */
    public static Trail trail(double behind, double speed, double lasts, double every) {
        return new Trail(behind + lasts * Math.max(0, RUN - speed), speed * every);
    }

    /** @param away lo que le separa del jugador, en línea recta */
    public Event step(double now, boolean lit, double away) {
        double dt = now - this.last;
        this.last = now;
        if (away <= TOUCH) {
            return Event.TOUCH;
        }
        if (now >= this.end) {
            return Event.GONE;
        }
        if (lit) {
            this.lit += dt;
            return this.lit >= this.light ? Event.FADE : Event.LIT;
        }
        this.lit = Math.max(0, this.lit - RECOVERS * dt);
        this.along += this.speed * dt;
        return Event.WALK;
    }

    /** Por qué punto del camino va. */
    public double along() {
        return this.along;
    }

    /** Lo deshecho que está, de 0 a 1. */
    public double fading() {
        return Math.min(1, this.lit / this.light);
    }

    /** La estática que se le queda al alcanzarlo. */
    public static double bump(double value, double wanted) {
        return Math.max(value, Math.min(CAP, value + wanted));
    }
}
