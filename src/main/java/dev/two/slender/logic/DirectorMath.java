package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class DirectorMath {
    private DirectorMath() {
    }

    public static boolean dormant(int pages, double seconds) {
        return pages == 0 && seconds < 60.0;
    }

    public static double aggression(int pages, double secondsSincePage, boolean escape) {
        return aggression(pages, secondsSincePage, escape, SoloRules.GROUP, 90.0);
    }

    /** @param angerSeconds segundos sin páginas por cada punto de enfado */
    public static double aggression(int pages, double secsSincePage, boolean escape, SoloRules rules, double angerSeconds) {
        return escape ? rules.escapeAggression()
                : Math.min(8.0, pages * rules.pageWeight() + anger(secsSincePage, angerSeconds, rules));
    }

    /** Lo que se enfada por el tiempo sin que nadie encuentre una página. */
    public static double anger(double secsSincePage, double angerSeconds, SoloRules rules) {
        return Math.min(rules.maxAnger(), Math.floor(secsSincePage / angerSeconds));
    }

    public static double frontAppearChance(double aggression, SoloRules rules) {
        return rules.frontAppear() ? frontAppearChance(aggression) : 0.0;
    }

    public static double teleportIntervalSeconds(double aggression) {
        return Math.max(4.0, 12.0 - aggression);
    }

    public static double teleportDistance(double aggression) {
        return Math.max(7.0, 35.0 - 3.2 * aggression);
    }

    public static double creepSpeedPerTick(double aggression) {
        return 0.05 + 0.02 * aggression;
    }

    public static double frontAppearChance(double aggression) {
        return aggression >= 3.0 ? Math.min(0.6, 0.06 * aggression) : 0.0;
    }

    public static int levelRank(int from, int to) {
        int apart = Math.abs(to - from);
        return apart <= 1 ? 0 : (apart <= 4 ? 1 : -1);
    }

    public static List<Vec3> teleportCandidates(Vec3 from, Vec3 view, double distance, int tries, double minAngle, Random rnd, Bounds bounds) {
        Vec3 normalize = view.horizontal().normalize();
        if (normalize.length() < 1.0E-9) {
            normalize = new Vec3(0.0, 0.0, 1.0);
        }

        ArrayList<Vec3> out = new ArrayList<>();

        for(int i = 0; i < tries; ++i) {
            double degrees = minAngle + rnd.nextDouble() * (180.0 - minAngle);
            if (rnd.nextBoolean()) {
                degrees = -degrees;
            }

            Vec3 v = from.add(normalize.rotateYaw(degrees).mul(distance));
            Vec3 v2 = new Vec3(v.x(), from.y(), v.z());
            if (bounds.contains(v2)) {
                out.add(v2);
            }
        }

        return out;
    }

    /**
     * De unos sitios andables {x, y, z}, los que quedan a su espalda, no más cerca de nearest y a una altura parecida:
     * barajados, los de su misma planta delante (1.22).
     */
    public static List<double[]> ring(List<double[]> cells, Vec3 from, Vec3 view, double nearest, double minAngle, Bounds bounds, Random rnd) {
        List<double[]> level = new ArrayList<>();
        List<double[]> other = new ArrayList<>();
        for (double[] c : cells) {
            Vec3 to = new Vec3(c[0] - from.x(), 0, c[2] - from.z());
            int rank = levelRank((int) Math.floor(from.y()), (int) Math.floor(c[1]));
            if (rank >= 0 && to.length() >= nearest && bounds.contains(new Vec3(c[0], c[1], c[2]))
                    && SightMath.angleBetweenDeg(view.horizontal(), to) >= minAngle) {
                (rank == 0 ? level : other).add(c);
            }
        }
        java.util.Collections.shuffle(level, rnd);
        java.util.Collections.shuffle(other, rnd);
        level.addAll(other);
        return level;
    }

    public static Vec3 frontPosition(Vec3 from, Vec3 view, double distance) {
        Vec3 normalize = view.horizontal().normalize();
        if (normalize.length() < 1.0E-9) {
            normalize = new Vec3(0.0, 0.0, 1.0);
        }

        Vec3 v = from.add(normalize.mul(distance));
        return new Vec3(v.x(), from.y(), v.z());
    }

    public static List<Vec3> subSteps(Vec3 from, Vec3 to, double distance, double step) {
        Vec3 stepTowards = stepTowards(from, to, distance);
        double length = stepTowards.sub(from).horizontal().length();
        ArrayList<Vec3> out = new ArrayList<>();
        if (length < 1.0E-9) {
            return out;
        } else {
            int n = (int)Math.ceil(length / step - 1.0E-9);

            for(int i = 1; i <= n; ++i) {
                double t = (double)i / (double)n;
                out.add(new Vec3(from.x() + (stepTowards.x() - from.x()) * t, from.y(), from.z() + (stepTowards.z() - from.z()) * t));
            }

            return out;
        }
    }

    public static Vec3 stepTowards(Vec3 from, Vec3 to, double distance) {
        Vec3 horizontal = to.sub(from).horizontal();
        double length = horizontal.length();
        if (length <= distance) {
            return new Vec3(to.x(), from.y(), to.z());
        } else {
            Vec3 mul = horizontal.mul(distance / length);
            return new Vec3(from.x() + mul.x(), from.y(), from.z() + mul.z());
        }
    }

    public static record Bounds(double minX, double minZ, double maxX, double maxZ) {
        public Bounds(double minX, double minZ, double maxX, double maxZ) {
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
        }

        public boolean contains(Vec3 v) {
            return v.x() >= this.minX && v.x() <= this.maxX && v.z() >= this.minZ && v.z() <= this.maxZ;
        }

        public double minX() {
            return this.minX;
        }

        public double minZ() {
            return this.minZ;
        }

        public double maxX() {
            return this.maxX;
        }

        public double maxZ() {
            return this.maxZ;
        }
    }
}
