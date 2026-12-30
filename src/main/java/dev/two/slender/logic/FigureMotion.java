package dev.two.slender.logic;

import dev.two.slender.logic.FigureShape.Pose;

import java.util.Optional;
import java.util.Random;

/**
 * Cómo se mueve Slender (1.18): recogido y quieto mientras nadie lo mira; al mirarlo abre los tentáculos, los mece y
 * ladea la cabeza. Puro.
 */
public final class FigureMotion {
    /** Pasar a esa postura en esos ticks. */
    public record Step(Pose pose, int ticks) {
    }

    /** Lo que tarda en abrirse, y cuánto aguanta abierto cuando dejan de mirarlo. */
    public static final int UNFOLD = 14;
    public static final int FOLD_AFTER = 40;
    private static final int FOLD = 20;
    private static final int SWAY = 12;
    private static final int GRAB = 6;
    /** Menos que esto no se nota: no se gasta en mandarlo. */
    private static final double LITTLE = 0.1;
    private boolean open;
    private boolean dirty;
    /** Cuándo acaba la postura en marcha. */
    private long until;
    private long lastSeen;
    private int turnHead = 2;
    private double wave;
    private double tilt = Pose.FOLDED.tilt();
    private double reach;
    private double stoop;

    /** La postura que toca, si hay que cambiar. */
    public Optional<Step> step(boolean seen, long tick, Random rnd) {
        if (seen) {
            this.lastSeen = tick;
        }
        if (seen && !this.open) {
            this.open = true;
            return this.go(UNFOLD, tick);
        }
        if (this.open && tick - this.lastSeen >= FOLD_AFTER) {
            this.open = false;
            return this.go(FOLD, tick);
        }
        if (this.dirty) {
            return this.go(GRAB, tick);
        }
        if (!this.open || tick < this.until) {
            return Optional.empty();
        }
        this.wave += 0.9 + 0.5 * rnd.nextDouble();
        if (--this.turnHead <= 0) {
            // la deja ladeada un rato y, de pronto, hacia el otro lado
            this.turnHead = 3 + rnd.nextInt(4);
            this.tilt = -Math.signum(this.tilt) * (14 + 22 * rnd.nextDouble());
        }
        return this.go(SWAY, tick);
    }

    /** Ha aparecido en otro sitio: recogido otra vez, ya. */
    public Pose jumped() {
        this.open = false;
        this.dirty = false;
        this.until = 0;
        return this.pose();
    }

    /** Las manos: 0 caídas, 1 por delante. */
    public void reach(double reach) {
        if (Math.abs(reach - this.reach) > LITTLE) {
            this.reach = reach;
            this.dirty = true;
        }
    }

    /** Cuánto se agacha: ver {@link FigureShape#stoop}. */
    public void stoop(double stoop) {
        if (Math.abs(stoop - this.stoop) > LITTLE) {
            this.stoop = stoop;
            this.dirty = true;
        }
    }

    private Optional<Step> go(int ticks, long tick) {
        this.dirty = false;
        this.until = tick + ticks;
        return Optional.of(new Step(this.pose(), ticks));
    }

    private Pose pose() {
        return new Pose(this.open ? 1 : Pose.FOLDED.open(), this.wave, this.tilt, this.reach, this.stoop);
    }
}
