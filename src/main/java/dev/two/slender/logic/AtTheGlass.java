package dev.two.slender.logic;

/** Alguien de pie al otro lado de una ventana: da en el cristal hasta que lo miran y, al acercarse, ya no está. Puro. */
public final class AtTheGlass {
    public enum Move { WAIT, TAP, SEEN, GONE, LEAVE }

    /** Los golpes de cada tanda, cada cuántos ticks, y cada cuánto empieza una. */
    private static final int TAPS = 3;
    private static final int GAP = 10;
    private static final int ROUND = 70;
    private static final int ROUNDS = 3;
    private static final int PATIENCE = 260;
    /** Lo que hay que verlo para que cuente, lo que se queda como poco y como mucho (ticks), y a cuántos bloques ya no está. */
    private static final int NOTICE = 6;
    private static final int LEAST = 16;
    private static final int MOST = 90;
    private static final double NEAR = 3.6;

    private final long start;
    private int taps;
    private int watched;
    private long seen = -1;

    public AtTheGlass(long start) {
        this.start = start;
    }

    /** Cada 2 ticks. @param watched lo tiene a la vista @param away a cuántos bloques está del cristal */
    public Move step(long tick, boolean watched, double away) {
        if (this.seen >= 0) {
            long since = tick - this.seen;
            return since >= MOST || since >= LEAST && away <= NEAR ? Move.GONE : Move.WAIT;
        }
        this.watched += watched ? 2 : 0;
        if (this.watched >= NOTICE) {
            this.seen = tick;
            return Move.SEEN;
        }
        if (tick - this.start >= PATIENCE) {
            return Move.LEAVE;
        }
        if (this.taps < ROUNDS * TAPS && tick >= this.start + (long) ROUND * (this.taps / TAPS) + (long) GAP * (this.taps % TAPS)) {
            this.taps++;
            return Move.TAP;
        }
        return Move.WAIT;
    }

    public boolean noticed() {
        return this.seen >= 0;
    }
}
