package dev.two.slender.logic;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * El camino que acaba de hacer un jugador, apuntado cada poco, para que su doble lo repita (1.21): dobla las esquinas, sube las
 * escalas y se agacha donde él. Se mide en bloques de los que anda el doble. Puro.
 */
public final class Trail {
    /** Los pies, hacia dónde miraba y si iba agachado. */
    public record Step(double x, double y, double z, float yaw, float pitch, boolean crouched) {
    }

    private record Mark(double along, Step step) {
    }

    /** Menos que esto entre dos apuntes es no moverse; más que esto, que lo han movido de golpe (bloques). */
    private static final double STILL = 0.02;
    private static final double JUMP = 3;
    private static final double FALL = 8;

    private final double keep;
    private final double pace;
    private final Deque<Mark> marks = new ArrayDeque<>();
    private int breaks;

    /**
     * @param keep cuántos bloques se recuerdan
     * @param pace lo que anda el doble entre dos apuntes: trepar o caer le lleva lo mismo que a él
     */
    public Trail(double keep, double pace) {
        this.keep = keep;
        this.pace = pace;
    }

    public void add(Step s) {
        Mark last = this.marks.peekLast();
        if (last == null) {
            this.marks.addLast(new Mark(0, s));
            return;
        }
        double flat = Math.hypot(s.x - last.step.x, s.z - last.step.z);
        double up = Math.abs(s.y - last.step.y);
        if (flat > JUMP || up > FALL) {
            this.breaks++;
            this.marks.clear();
            this.marks.addLast(new Mark(last.along, s));
            return;
        }
        double walked = Math.max(flat, Math.min(this.pace, 2 * up));
        if (walked < STILL) {
            return;
        }
        this.marks.addLast(new Mark(last.along + walked, s));
        while (this.end() - this.start() > this.keep) {
            this.marks.removeFirst();
        }
    }

    /** Lo más atrás que se recuerda. */
    public double start() {
        return this.marks.isEmpty() ? 0 : this.marks.peekFirst().along;
    }

    /** Donde está ahora. */
    public double end() {
        return this.marks.isEmpty() ? 0 : this.marks.peekLast().along;
    }

    /** Las veces que lo han movido de golpe: el camino de antes ya no vale. */
    public int breaks() {
        return this.breaks;
    }

    /** Cómo iba en ese punto del camino; null si no hay nada apuntado. */
    public Step at(double along) {
        Mark before = null;
        for (Mark m : this.marks) {
            if (m.along >= along) {
                return before == null ? m.step : between(before, m, (along - before.along) / (m.along - before.along));
            }
            before = m;
        }
        return before == null ? null : before.step;
    }

    private static Step between(Mark a, Mark b, double k) {
        double turn = Math.IEEEremainder(b.step.yaw - a.step.yaw, 360);
        return new Step(a.step.x + (b.step.x - a.step.x) * k, a.step.y + (b.step.y - a.step.y) * k, a.step.z + (b.step.z - a.step.z) * k,
                (float) (a.step.yaw + turn * k), (float) (a.step.pitch + (b.step.pitch - a.step.pitch) * k), b.step.crouched);
    }
}
