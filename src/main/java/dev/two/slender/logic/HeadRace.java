package dev.two.slender.logic;

/**
 * La carrera por tu cabeza (1.21): te llama desde donde se quedó hasta que la recoges o él vuelve a por ella. Los tiempos,
 * en segundos de partida. Puro.
 */
public final class HeadRace {
    public enum Kind { NOTHING, CALL, FOUND, LOST }

    /** @param line lo que dice al llamar; null si no llama */
    public record Event(Kind kind, String line) {
    }

    /** A esto (bloques) ya la tiene: se recoge pasando por encima. */
    public static final double TOUCH = 1.6;

    private static final Event NOTHING = new Event(Kind.NOTHING, null);
    private static final String COME = "susurro.2";
    private static final String HERE = "susurro.5";
    private static final String CLOSER = "susurro.9";
    private static final String SOON = "susurro.14";
    /** Andando a menos de esto, está cerca. */
    private static final double CLOSE = 8;
    private static final double GAP = 4.5;
    private static final double GAP_CLOSE = 3.5;
    /** Cuándo empieza a quedar poco. */
    private static final double LAST = 10;
    /** Entre latido y latido, al empezar y al acabar. */
    private static final double CALM = 1.1;
    private static final double RACING = 0.45;

    private final double seconds;
    private final double end;
    private double nextCall;
    private double nextBeat;
    private double lastBeat;
    private String said;
    private boolean warned;
    private boolean over;

    public HeadRace(double seconds, double start) {
        this.seconds = seconds;
        this.end = start + seconds;
        this.nextCall = start;
        this.nextBeat = start;
        this.lastBeat = start;
    }

    /**
     * @param away lo que le separa de ella, en línea recta
     * @param walk lo que le queda por andar
     * @param spokenTo si ya le está hablando alguien
     */
    public Event step(double now, double away, double walk, boolean spokenTo) {
        if (this.over) {
            return NOTHING;
        }
        if (away <= TOUCH || now >= this.end) {
            this.over = true;
            return new Event(away <= TOUCH ? Kind.FOUND : Kind.LOST, null);
        }
        if (now < this.nextCall || spokenTo) {
            return NOTHING;
        }
        boolean close = walk <= CLOSE;
        this.nextCall = now + (close ? GAP_CLOSE : GAP);
        this.said = this.line(this.last(now), close);
        return new Event(Kind.CALL, this.said);
    }

    private String line(boolean last, boolean close) {
        if (last && !this.warned) {
            this.warned = true;
            return SOON;
        }
        if (close && !CLOSER.equals(this.said)) {
            return CLOSER;
        }
        return HERE.equals(this.said) ? COME : HERE;
    }

    /** ¿Late ahora? Al empezar, como al andar; al final, desbocado. */
    public boolean beat(double now) {
        if (now < this.nextBeat) {
            return false;
        }
        this.lastBeat = now;
        this.nextBeat = now + CALM - (CALM - RACING) * this.urgency(now);
        return true;
    }

    /** Lo rojos que van los bordes, de 0 a 1: cada vez más, y con cada latido dan un golpe. */
    public double edges(double now) {
        double u = this.urgency(now);
        return 0.15 + 0.4 * u + (0.2 + 0.25 * u) * Math.exp((this.lastBeat - now) / 0.2);
    }

    /** ¿Queda ya poco? */
    public boolean last(double now) {
        return this.end - now <= LAST;
    }

    /** Cuánto apremia: de 0 al empezar a 1 al acabarse. */
    private double urgency(double now) {
        return Math.max(0, Math.min(1, 1 - (this.end - now) / this.seconds));
    }

    /** Los segundos que quedan, redondeados hacia arriba. */
    public int left(double now) {
        return (int) Math.ceil(Math.max(0, this.end - now));
    }
}
