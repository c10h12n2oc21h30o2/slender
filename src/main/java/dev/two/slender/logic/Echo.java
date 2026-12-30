package dev.two.slender.logic;

import java.util.ArrayDeque;

/**
 * El eco que no es tuyo (1.19): repite tus pasos un poco después y, cuando te paras, sigue andando hasta tu nuca. Puro.
 */
public final class Echo {
    public enum Kind { NONE, STEP, BREATH, END }

    /** @param back a cuántos bloques a su espalda */
    public record Event(Kind kind, double back) {
    }

    private static final Event NOTHING = new Event(Kind.NONE, 0);
    /** Lo que anda un jugador entre pisada y pisada, y cuánto tarda su eco (ticks). */
    private static final double STRIDE = 1.67;
    private static final int LATE = 7;
    private static final double AWAY = 6;
    /** Los ecos que hacen falta para que pararse asuste, y cuánto hay que estar parado. */
    private static final int ENOUGH = 4;
    private static final int STILL = 10;
    /** Si no se para nunca, le alcanza igual; si no anda, se acabó. */
    private static final int LONG = 240;
    private static final int PATIENCE = 600;
    /** Los que se le acercan: cuántos, cada cuánto y hasta dónde. */
    private static final int COMING = 5;
    private static final int EVERY = 9;
    private static final double NAPE = 1.2;

    private final ArrayDeque<Long> late = new ArrayDeque<>();
    private long start = -1;
    private long first = -1;
    private long moved;
    private double walked;
    private int echoes;
    /** Desde cuándo viene solo, y cuántos pasos lleva. */
    private long coming = -1;
    private int came;

    /** Cada 2 ticks. @param blocks lo andado desde la vez anterior (0 si no hace ruido) */
    public Event step(long tick, double blocks) {
        if (this.start < 0) {
            this.start = tick;
        }
        return this.coming < 0 ? this.follow(tick, blocks) : this.come(tick - this.coming);
    }

    private Event follow(long tick, double blocks) {
        if (blocks > 0.02) {
            this.moved = tick;
            this.walked += blocks;
        }
        if (this.walked >= STRIDE) {
            this.walked -= STRIDE;
            this.late.add(tick + LATE);
        }
        if (!this.late.isEmpty() && tick >= this.late.peek()) {
            this.late.poll();
            this.echoes++;
            this.first = this.first < 0 ? tick : this.first;
            return new Event(Kind.STEP, AWAY);
        }
        if (this.echoes >= ENOUGH && (this.late.isEmpty() && tick - this.moved >= STILL || tick - this.first >= LONG)) {
            this.coming = tick;
        }
        return this.coming < 0 && tick - this.start >= PATIENCE ? new Event(Kind.END, 0) : NOTHING;
    }

    private Event come(long t) {
        if (this.came < COMING) {
            if (t < 6 + (long) EVERY * this.came) {
                return NOTHING;
            }
            return new Event(Kind.STEP, AWAY - (AWAY - NAPE) * this.came++ / (COMING - 1));
        }
        int last = 6 + EVERY * (COMING - 1);
        if (this.came == COMING && t >= last + 16) {
            this.came++;
            return new Event(Kind.BREATH, 0);
        }
        return t >= last + 40 ? new Event(Kind.END, 0) : NOTHING;
    }

    /** ¿Le ha seguido alguien cuando se ha parado? */
    public boolean noticed() {
        return this.coming >= 0;
    }
}
