package dev.two.slender.logic;

/** Alguien de espaldas que no es quien parece (1.19): se descubre al acercarse o al mirarlo demasiado. Puro. */
public final class Impostor {
    public enum Move { WAIT, SOB, SHOW, REVEAL, LEAVE }

    private static final int NOTICE = 8;
    /** A cuántos bloques se vuelve si lo mira, y a cuántos aunque no. */
    private static final double NEAR = 7;
    private static final double BESIDE = 4.5;
    /** Desde aquí ya se le puede tocar: se vuelve, haya acabado de hablar o no. */
    public static final double TOUCH = 2.2;
    /** Lo que anda uno sin correr (bloques por tick), y lo que se tarda en darse cuenta de que está cerca (ticks). */
    private static final double WALK = 4.317 / 20;
    private static final int LATE = 2;
    /** Lo que aguanta que lo miren, lo que tarda en irse si dejan de mirarlo y si no lo ve nadie, y cada cuánto solloza (ticks). */
    private static final int STARE = 90;
    private static final int GONE = 60;
    private static final int PATIENCE = 360;
    private static final int SOBS = 54;

    private final StepOut out;
    private final double near;
    private long nextSob;
    private int seen;
    private int unseen;

    public Impostor(long start) {
        this(start, 0);
    }

    /** @param says lo que tarda en decir algo antes de volverse (1.20): empieza antes, para que le dé tiempo (ticks) */
    public Impostor(long start, long says) {
        this.out = new StepOut(start, PATIENCE);
        this.near = says > 0 ? Math.max(NEAR, TOUCH + (says + LATE) * WALK) : NEAR;
        this.nextSob = start;
    }

    /** Cada 2 ticks. @param watched lo está mirando, sin nada por medio */
    public Move step(long tick, boolean watched, double away) {
        this.seen += watched ? 2 : 0;
        this.unseen = watched ? 0 : this.unseen + 2;
        if (away < BESIDE || watched && this.noticed() && (away <= this.near || this.seen >= STARE)) {
            return Move.REVEAL;
        }
        if (this.noticed()) {
            if (this.unseen >= GONE) {
                return Move.LEAVE;
            }
        } else {
            StepOut.Next next = this.out.step(tick, watched);
            if (next != StepOut.Next.WAIT) {
                return next == StepOut.Next.SHOW ? Move.SHOW : Move.LEAVE;
            }
        }
        if (tick < this.nextSob) {
            return Move.WAIT;
        }
        this.nextSob = tick + SOBS;
        return Move.SOB;
    }

    /** Desde ese tick está delante de él, y es de ahí de donde se le oye. */
    public void shown(long tick) {
        this.out.shown(tick);
        this.nextSob = tick;
    }

    public boolean noticed() {
        return this.seen >= NOTICE;
    }
}
