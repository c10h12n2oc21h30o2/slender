package dev.two.slender.logic;

/** Algo quieto que está más cerca cada vez que dejas de mirarlo, y que de cerca es él (1.19). Puro. */
public final class Stalker {
    /** SHOW: que le salga delante, que no se ha girado. */
    public enum Move { WAIT, SHOW, CLOSER, REVEAL, LEAVE }

    /** A menos de esto ya no se acerca más: espera a que lo mire. */
    public static final double CLOSE = 5.2;
    /** Lo que tiene que verlo para que cuente, lo que tarda en moverse si no lo mira y lo que espera entre salto y salto (ticks). */
    private static final int NOTICE = 10;
    private static final int UNSEEN = 8;
    private static final int APART = 36;
    private static final int STARE = 6;
    /** Si no lo ve nunca, lo que dura como mucho, y a cuántos bloques lo ha dejado atrás. */
    private static final int PATIENCE = 300;
    private static final int LONGEST = 1200;
    private static final double LOST = 30;

    private final long start;
    private long next;
    private int seen;
    private int unseen;
    private int staring;
    private final StepOut out;

    public Stalker(long start) {
        this.start = start;
        this.out = new StepOut(start, PATIENCE);
    }

    /** Cada 2 ticks. @param watched lo tiene en pantalla, sin nada por medio */
    public Move step(long tick, boolean watched, double away) {
        this.seen += watched ? 2 : 0;
        this.unseen = watched ? 0 : this.unseen + 2;
        this.staring = watched ? this.staring + 2 : 0;
        if (!this.noticed()) {
            return switch (this.out.step(tick, watched)) {
                case SHOW -> Move.SHOW;
                case GIVE_UP -> Move.LEAVE;
                case WAIT -> Move.WAIT;
            };
        }
        if (!watched && (tick - this.start >= LONGEST || away > LOST)) {
            return Move.LEAVE;
        }
        if (away <= CLOSE) {
            return this.staring >= STARE ? Move.REVEAL : Move.WAIT;
        }
        if (this.unseen < UNSEEN || tick < this.next) {
            return Move.WAIT;
        }
        this.next = tick + APART;
        return Move.CLOSER;
    }

    /** Ya le ha salido delante; hasta que se diga, lo sigue pidiendo. */
    public void shown(long tick) {
        this.out.shown(tick);
    }

    public boolean noticed() {
        return this.seen >= NOTICE;
    }
}
