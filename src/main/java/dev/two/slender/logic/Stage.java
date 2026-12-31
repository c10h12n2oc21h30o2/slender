package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Dónde se pone el falso Slender (1.17), entre las casillas a las que se llega andando ({x, y, z} de los pies). Puro. */
public final class Stage {
    /** A qué distancia, y a cuántos grados de donde mira el jugador. */
    public record Zone(double near, double far, double from, double to) {
    }

    public static final Zone FAR = new Zone(9, 18, 8, 40);
    public static final Zone BEHIND = new Zone(4.5, 7.5, 120, 180);
    public static final Zone BLACKOUT = new Zone(4.5, 7.5, 0, 14);
    public static final Zone PAGE = new Zone(4.5, 9, 110, 180);
    /** Si detrás no cabe cerca, al fondo. */
    public static final Zone PAGE_FAR = new Zone(9, 16, 110, 180);
    private static final Zone CROSSING = new Zone(7, 14, 0, 25);
    /** Cuántas se miran como mucho: de cada una hay que ver si se ve desde sus ojos. */
    public static final int TRIES = 40;
    /** Más arriba o más abajo es otro piso. */
    private static final double FLOOR = 5;
    /** Más cerca que esto tiene que estar a su altura, escalón más o menos: en un hueco no se le vería entero (1.22). */
    private static final double CLOSE = 9;
    private static final double LEVEL = 1.5;
    private static final double STEP = 0.6;
    private static final int MIN_WALK = 5;
    private static final int MAX_WALK = 9;

    private Stage() {
    }

    /** Las casillas de esa zona, barajadas. */
    public static List<double[]> pick(List<double[]> cells, double x, double y, double z, double yaw, Zone zone, Random rnd) {
        List<double[]> out = new ArrayList<>();
        for (double[] c : cells) {
            double d = Math.hypot(c[0] - x, c[2] - z);
            if (d >= zone.near && d <= zone.far && Math.abs(c[1] - y) <= (d < CLOSE ? LEVEL : FLOOR)) {
                double off = Math.abs(DeathShot.shortest(yaw, Math.toDegrees(Math.atan2(x - c[0], c[2] - z))));
                if (off >= zone.from && off <= zone.to) {
                    out.add(c);
                }
            }
        }
        Collections.shuffle(out, rnd);
        // de cerca, antes el suelo que lo alto de una mesa
        out.sort(Comparator.comparing(c -> Math.hypot(c[0] - x, c[2] - z) < CLOSE && Math.abs(c[1] - y) > STEP));
        return out.size() > TRIES ? out.subList(0, TRIES) : out;
    }

    /** Un paseo de lado a lado por delante de él, de casilla en casilla, todo sobre suelo; vacío si no lo hay. */
    public static List<double[]> crossing(List<double[]> cells, double x, double y, double z, double yaw, Random rnd) {
        Map<Long, List<double[]>> floor = new HashMap<>();
        for (double[] c : cells) {
            floor.computeIfAbsent(key(c[0], c[2]), k -> new ArrayList<>()).add(c);
        }
        // de lado respecto a donde mira, en el eje de la cuadrícula que más se le parezca
        boolean alongX = Math.abs(Math.cos(Math.toRadians(yaw))) >= Math.abs(Math.sin(Math.toRadians(yaw)));
        int sign = rnd.nextBoolean() ? 1 : -1;
        int dx = alongX ? sign : 0;
        int dz = alongX ? 0 : sign;
        for (double[] middle : pick(cells, x, y, z, yaw, CROSSING, rnd)) {
            List<double[]> walk = new ArrayList<>(run(floor, middle, -dx, -dz, MAX_WALK / 2));
            Collections.reverse(walk);
            walk.add(middle);
            walk.addAll(run(floor, middle, dx, dz, MAX_WALK / 2));
            if (walk.size() >= MIN_WALK) {
                return walk;
            }
        }
        return List.of();
    }

    private static List<double[]> run(Map<Long, List<double[]>> floor, double[] from, int dx, int dz, int max) {
        List<double[]> out = new ArrayList<>();
        double[] at = from;
        while (out.size() < max) {
            double[] here = at;
            double[] next = floor.getOrDefault(key(at[0] + dx, at[2] + dz), List.of()).stream()
                    .filter(c -> Math.abs(c[1] - here[1]) <= STEP).findFirst().orElse(null);
            if (next == null) {
                break;
            }
            out.add(next);
            at = next;
        }
        return out;
    }

    /** Hasta tantos alrededor de uno, a menos de esos bloques, con ese hueco entre ellos y en el mismo suelo; él, el primero (1.22). */
    public static List<double[]> group(List<double[]> cells, double[] middle, int most, double within, double elbows, Random rnd) {
        List<double[]> near = new ArrayList<>(cells.stream().filter(c -> Math.abs(c[1] - middle[1]) < 0.1
                && Math.hypot(c[0] - middle[0], c[2] - middle[2]) <= within).toList());
        Collections.shuffle(near, rnd);
        List<double[]> out = new ArrayList<>(List.of(middle));
        for (double[] c : near) {
            if (out.size() < most && out.stream().allMatch(o -> Math.hypot(o[0] - c[0], o[2] - c[2]) >= elbows)) {
                out.add(c);
            }
        }
        return out;
    }

    static long key(double x, double z) {
        return (long) Math.floor(x) << 32 | (long) Math.floor(z) & 0xFFFFFFFFL;
    }
}
