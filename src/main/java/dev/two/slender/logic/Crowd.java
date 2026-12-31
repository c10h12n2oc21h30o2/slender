package dev.two.slender.logic;

/** Un grupo de espaldas que se gira a la vez (1.22): cuándo se giran, cuándo se va la luz y cuándo sale él. Puro. */
public final class Crowd {
    public enum Move { WAIT, SOB, SHOW, TURN, DARK, REVEAL, LEAVE }

    /** Lo que tiene que verlos para que cuente, y lo que tardan en girarse desde entonces (ticks). */
    private static final int NOTICE = 10;
    private static final int COUNTED = 22;
    /** Si se acerca a tantos bloques, ya; y si deja de mirarlos, a los pocos ticks. */
    private static final double NEAR = 5.5;
    private static final int UNSEEN = 14;
    /** Lo que lo miran antes de que se vaya la luz, lo que esperan a que vuelva a mirar y lo que dura lo negro (ticks). */
    private static final int STARE = 26;
    private static final int WAITS = 120;
    private static final int BLACK = 22;
    private static final int PATIENCE = 300;
    private static final int SOBS = 60;

    private final StepOut out;
    private long nextSob;
    private int seen;
    private int unseen;
    private long noticed = -1;
    private long turned = -1;
    /** Cuánto lo ha mirado ya con ellos de cara. */
    private int faced;
    private long dark = -1;

    public Crowd(long start) {
        this.out = new StepOut(start, PATIENCE);
        this.nextSob = start;
    }

    /** Cada 2 ticks. @param watched ve a alguno @param away a cuántos bloques está el más cercano */
    public Move step(long tick, boolean watched, double away) {
        this.seen += watched ? 2 : 0;
        this.unseen = watched ? 0 : this.unseen + 2;
        if (this.noticed < 0 && this.seen >= NOTICE) {
            this.noticed = tick;
        }
        if (this.noticed < 0) {
            return switch (this.out.step(tick, watched)) {
                case SHOW -> Move.SHOW;
                case GIVE_UP -> Move.LEAVE;
                case WAIT -> this.sob(tick);
            };
        }
        if (this.turned < 0) {
            if (tick - this.noticed < COUNTED && away > NEAR && this.unseen < UNSEEN) {
                return Move.WAIT;
            }
            this.turned = tick;
            return Move.TURN;
        }
        if (this.dark < 0) {
            this.faced += watched ? 2 : 0;
            if (this.faced < STARE && tick - this.turned < WAITS) {
                return Move.WAIT;
            }
            this.dark = tick;
            return Move.DARK;
        }
        return tick - this.dark >= BLACK ? Move.REVEAL : Move.WAIT;
    }

    private Move sob(long tick) {
        if (tick < this.nextSob) {
            return Move.WAIT;
        }
        this.nextSob = tick + SOBS;
        return Move.SOB;
    }

    /** Desde ese tick los tiene delante. */
    public void shown(long tick) {
        this.out.shown(tick);
        this.nextSob = tick;
    }

    public boolean noticed() {
        return this.noticed >= 0;
    }
}
