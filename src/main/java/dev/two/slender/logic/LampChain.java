package dev.two.slender.logic;

import dev.two.slender.map.BlockPos;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Las luces que se apagan una a una, de la más lejana a la más cercana (1.19): la oscuridad viene hacia ti. Puro. */
public final class LampChain {
    private static final double FAR = 26;
    private static final double ABOVE = 16;
    private static final double BELOW = 6;
    /** Las de delante; y las que tiene encima, mire a donde mire. */
    private static final double AHEAD = 75;
    private static final double OVERHEAD = 6;
    public static final int LEAST = 2;
    /** Entre una y otra si son pocas, y lo que se tarda en total si son muchas (ticks). */
    private static final int GAP = 12;
    private static final int LONGEST = 90;

    private LampChain() {
    }

    /** Las que caen, en orden; vacío si hay menos de dos. @param y los pies */
    public static List<Integer> pick(List<BlockPos> lamps, double x, double y, double z, double yaw) {
        List<Integer> near = IntStream.range(0, lamps.size()).boxed().filter(i -> reaches(lamps.get(i), x, y, z))
                .sorted(Comparator.comparingDouble(i -> -away(lamps.get(i), x, z))).toList();
        List<Integer> ahead = near.stream().filter(i -> away(lamps.get(i), x, z) <= OVERHEAD
                || Math.abs(DeathShot.shortest(yaw, Math.toDegrees(Math.atan2(x - lamps.get(i).x() - 0.5, lamps.get(i).z() + 0.5 - z)))) <= AHEAD)
                .toList();
        List<Integer> chain = ahead.size() >= LEAST ? ahead : near;
        return chain.size() >= LEAST ? chain : List.of();
    }

    /** ¿Está bastante cerca como para contar? @param y los pies */
    public static boolean reaches(BlockPos lamp, double x, double y, double z) {
        return away(lamp, x, z) <= FAR && lamp.y() - y <= ABOVE && y - lamp.y() <= BELOW;
    }

    /** Cuándo cae la i de n, desde la primera: cada vez más seguidas. */
    public static int at(int i, int n) {
        int total = Math.min(LONGEST, GAP * (n - 1));
        return 2 * (int) Math.round(total * Math.pow((double) i / (n - 1), 0.8) / 2);
    }

    private static double away(BlockPos l, double x, double z) {
        return Math.hypot(l.x() + 0.5 - x, l.z() + 0.5 - z);
    }
}
