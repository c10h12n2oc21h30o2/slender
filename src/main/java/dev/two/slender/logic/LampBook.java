package dev.two.slender.logic;

import dev.two.slender.map.BlockPos;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Qué lámparas están apagadas (1.19): las de alrededor de Slender, mientras ronda, y las de donde ya se ha buscado, para
 * siempre. Caen y vuelven en una ola, de la más cercana a la más lejana. Puro.
 */
public final class LampBook {
    /** Las del techo de la sala cuentan; las de otra planta, no. */
    private static final double ABOVE = 10;
    private static final double BELOW = 4;
    /** En cada paso cambia una de cada tantas de las que faltan. */
    private static final int WAVE = 8;

    private final List<BlockPos> lamps;
    /** Hasta qué tick está apagada cada una, y a cuánto estaba de lo que la apagó. */
    private final long[] until;
    private final double[] order;
    private final boolean[] off;

    public LampBook(List<BlockPos> lamps) {
        this.lamps = List.copyOf(lamps);
        this.until = new long[lamps.size()];
        this.order = new double[lamps.size()];
        this.off = new boolean[lamps.size()];
        Arrays.fill(this.until, Long.MIN_VALUE);
    }

    /** Apaga las de alrededor hasta ese tick (o hasta más tarde, si ya lo estaban). @param y los pies */
    public void shade(double x, double y, double z, double radius, long until) {
        for (int i = 0; i < this.off.length; i++) {
            BlockPos l = this.lamps.get(i);
            double d = Math.hypot(l.x() + 0.5 - x, l.z() + 0.5 - z);
            if (d <= radius && l.y() - y <= ABOVE && y - l.y() <= BELOW) {
                this.until[i] = Math.max(this.until[i], until);
                this.order[i] = d;
            }
        }
    }

    /** Las apaga para siempre: aquí ya se ha buscado. */
    public void spend(double x, double y, double z, double radius) {
        this.shade(x, y, z, radius, Long.MAX_VALUE);
    }

    /** Las que cambian en este paso, en orden; cómo quedan, en {@link #off}. */
    public List<Integer> step(long tick) {
        List<Integer> due = IntStream.range(0, this.off.length).filter(i -> this.off[i] != tick < this.until[i]).boxed()
                .sorted(Comparator.comparingDouble(i -> this.order[i])).toList();
        List<Integer> now = List.copyOf(due.subList(0, (due.size() + WAVE - 1) / WAVE));
        now.forEach(i -> this.off[i] = !this.off[i]);
        return now;
    }

    public boolean off(int lamp) {
        return this.off[lamp];
    }
}
