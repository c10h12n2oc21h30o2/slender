package dev.two.slender.logic;

/** Llaman a una puerta (1.22): tres golpes, un silencio y otros tres; si la mira, se abre sola. Puro. */
public final class Knock {
    public enum Move { WAIT, KNOCK, OPEN, DARK, REVEAL, LEAVE }

    /** Los golpes de cada tanda, cada cuántos ticks, y cada cuánto empieza una. */
    private static final int KNOCKS = 3;
    private static final int GAP = 9;
    private static final int ROUND = 70;
    private static final int ROUNDS = 3;
    /** Desde aquí va a abrir él: con una tanda basta. */
    private static final double NEAR = 4;
    private static final int NOTICE = 8;
    /** Coseno del ángulo desde el que una puerta se ve de canto: unos 68 grados. */
    private static final double FACING = 0.37;
    /** Después del último golpe, lo que tarda en abrirse; abierta y vacía; y a oscuras (ticks). */
    private static final int LATCH = 14;
    private static final int EMPTY = 26;
    private static final int BLACK = 20;

    private final long start;
    private int knocks;
    private long last;
    private int seen;
    private long open = -1;
    private long dark = -1;

    public Knock(long start) {
        this.start = start;
    }

    /** Cada 2 ticks. @param watched ve la puerta @param away a cuántos bloques está de ella */
    public Move step(long tick, boolean watched, double away) {
        if (this.dark >= 0) {
            return tick - this.dark >= BLACK ? Move.REVEAL : Move.WAIT;
        }
        if (this.open >= 0) {
            if (tick - this.open < EMPTY) {
                return Move.WAIT;
            }
            this.dark = tick;
            return Move.DARK;
        }
        this.seen += watched ? 2 : 0;
        boolean between = this.knocks > 0 && this.knocks % KNOCKS == 0;
        if (between && tick - this.last >= LATCH) {
            if (this.noticed() && watched && this.knocks >= (away <= NEAR ? KNOCKS : 2 * KNOCKS)) {
                this.open = tick;
                return Move.OPEN;
            }
            if (this.knocks >= ROUNDS * KNOCKS && tick - this.last >= ROUND) {
                return Move.LEAVE;
            }
        }
        if (this.knocks < ROUNDS * KNOCKS && tick >= this.start + (long) ROUND * (this.knocks / KNOCKS) + (long) GAP * (this.knocks % KNOCKS)) {
            this.knocks++;
            this.last = tick;
            return Move.KNOCK;
        }
        return Move.WAIT;
    }

    public boolean noticed() {
        return this.seen >= NOTICE;
    }

    /** Si se ve de frente y no de canto. @param nx hacia dónde da la puerta @param dx de la puerta a él */
    public static boolean faces(double nx, double nz, double dx, double dz) {
        return Math.abs(nx * dx + nz * dz) >= FACING * Math.hypot(dx, dz);
    }
}
