package dev.two.slender.logic;

/**
 * Lo que está a un lado y nadie mira (1.19): se espera a que se gire; si no, se le pone delante, y si ni así lo ve, se va.
 * Puro.
 */
public final class StepOut {
    public enum Next { WAIT, SHOW, GIVE_UP }

    /** Lo que espera a que se gire, cada cuánto intenta ponerse delante y lo que tiene luego para verlo (ticks). */
    private static final int HIDDEN = 140;
    private static final int TRY = 10;
    private static final int GLANCE = 100;

    private final long start;
    private final int patience;
    private long next;
    private long out = -1;

    /** @param patience lo que se queda, como poco, sin que lo vea (ticks) */
    public StepOut(long start, int patience) {
        this.start = start;
        this.patience = patience;
        this.next = start + HIDDEN;
    }

    /** Cada 2 ticks, mientras no lo haya visto. SHOW: ponlo delante, si cabe; se repite hasta {@link #shown}. */
    public Next step(long tick, boolean watched) {
        if (tick - this.start >= this.patience && (this.out < 0 || tick - this.out >= GLANCE)) {
            return Next.GIVE_UP;
        }
        if (this.out >= 0 || watched || tick < this.next) {
            return Next.WAIT;
        }
        this.next = tick + TRY;
        return Next.SHOW;
    }

    /** Desde ese tick está delante de él. */
    public void shown(long tick) {
        this.out = tick;
    }
}
