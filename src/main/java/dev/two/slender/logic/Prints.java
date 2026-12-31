package dev.two.slender.logic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Las huellas de alguien que no está (1.22): por dónde vienen y cuándo sale cada una. Puro. */
public final class Prints {
    /** STOP: ha llegado y se queda quieto. */
    public enum Move { WAIT, STEP, STOP, REVEAL, LEAVE }

    /** A cuántos bloques se paran. */
    public static final double REACH = 2.8;
    private static final double LOST = 24;
    /** Las que salen antes de que las vea, y lo que tiene que verlas para que cuente (ticks). */
    private static final int FIRST = 4;
    private static final int NOTICE = 8;
    /** Entre una y otra: al principio, como poco y lo que baja cada vez; el silencio del final, y lo que duran como mucho (ticks). */
    private static final int SLOW = 16;
    private static final int FAST = 6;
    private static final int QUICKER = 2;
    private static final int SILENCE = 18;
    private static final int PATIENCE = 240;
    private static final int LONGEST = 900;

    private final long start;
    private long next;
    private int steps;
    private int seen;
    /** Las que ya habían salido cuando las vio. */
    private int before = -1;
    private long stopped = -1;

    public Prints(long start) {
        this.start = start;
        this.next = start;
    }

    /** Cada 2 ticks. @param watched ve la última @param away a cuántos bloques está de él */
    public Move step(long tick, boolean watched, double away) {
        if (this.stopped >= 0) {
            return tick - this.stopped >= SILENCE ? Move.REVEAL : Move.WAIT;
        }
        this.seen += watched ? 2 : 0;
        if (this.noticed() && this.before < 0) {
            this.before = this.steps;
        }
        if (!this.noticed()) {
            if (tick - this.start >= PATIENCE) {
                return Move.LEAVE;
            }
            return this.steps < FIRST ? this.walk(tick) : Move.WAIT;
        }
        if (away > LOST || tick - this.start >= LONGEST) {
            return Move.LEAVE;
        }
        if (away <= REACH) {
            this.stopped = tick;
            return Move.STOP;
        }
        return this.walk(tick);
    }

    private Move walk(long tick) {
        if (tick < this.next) {
            return Move.WAIT;
        }
        int coming = this.before < 0 ? 0 : this.steps - this.before;
        this.next = tick + Math.max(FAST, SLOW - QUICKER * coming);
        this.steps++;
        return Move.STEP;
    }

    public boolean noticed() {
        return this.seen >= NOTICE;
    }

    /** El camino andando hacia un sitio, por esas casillas ({x, y, z} de los pies). */
    public static Toward toward(List<double[]> cells, double x, double y, double z) {
        return new Toward(cells, x, y, z);
    }

    /** A cuántos pasos está cada casilla, y cuál es la siguiente. */
    public static final class Toward {
        private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        /** Lo que se sube o se baja de un paso, y lo que puede estar uno por encima de su casilla. */
        private static final double RISE = 1.05;
        private static final double SAME = 1.5;

        private final Map<Long, List<double[]>> floor = new HashMap<>();
        private final Map<double[], Integer> steps = new IdentityHashMap<>();

        private Toward(List<double[]> cells, double x, double y, double z) {
            cells.forEach(c -> this.floor.computeIfAbsent(Stage.key(c[0], c[2]), k -> new ArrayList<>(1)).add(c));
            ArrayDeque<double[]> queue = new ArrayDeque<>();
            this.at(x, y, z).ifPresent(c -> {
                this.steps.put(c, 0);
                queue.add(c);
            });
            while (!queue.isEmpty()) {
                double[] c = queue.poll();
                for (double[] n : this.beside(c)) {
                    if (this.steps.putIfAbsent(n, this.steps.get(c) + 1) == null) {
                        queue.add(n);
                    }
                }
            }
        }

        /** Los pasos que faltan desde ahí; -1 si no se llega. */
        public int steps(double[] from) {
            return this.at(from[0], from[1], from[2]).map(c -> this.steps.getOrDefault(c, -1)).orElse(-1);
        }

        /** La casilla siguiente; vacío si ya está o no se llega. */
        public Optional<double[]> next(double[] from) {
            int here = this.steps(from);
            return here <= 0 ? Optional.empty() : this.at(from[0], from[1], from[2])
                    .flatMap(c -> this.beside(c).stream().filter(n -> this.steps.getOrDefault(n, here) < here).findFirst());
        }

        private Optional<double[]> at(double x, double y, double z) {
            return this.floor.getOrDefault(Stage.key(x, z), List.of()).stream().filter(c -> Math.abs(c[1] - y) <= SAME)
                    .min((a, b) -> Double.compare(Math.abs(a[1] - y), Math.abs(b[1] - y)));
        }

        private List<double[]> beside(double[] c) {
            List<double[]> out = new ArrayList<>(4);
            for (int[] s : SIDES) {
                for (double[] n : this.floor.getOrDefault(Stage.key(c[0] + s[0], c[2] + s[1]), List.of())) {
                    if (Math.abs(n[1] - c[1]) <= RISE) {
                        out.add(n);
                    }
                }
            }
            return out;
        }
    }
}
