package dev.two.slender.logic;

public final class SightMath {
    private SightMath() {
    }

    public static double angleBetweenDeg(Vec3 v, Vec3 o) {
        double length = v.length();
        double d = o.length();
        if (!(length < 1.0E-9) && !(d < 1.0E-9)) {
            double cos = Math.max(-1.0, Math.min(1.0, v.dot(o) / (length * d)));
            return Math.toDegrees(Math.acos(cos));
        } else {
            return 180.0;
        }
    }

    public static boolean inCone(Vec3 a, Vec3 b, Vec3 degrees, double d, double d2) {
        Vec3 sub = degrees.sub(a);
        double length = sub.length();
        if (length > d2) {
            return false;
        } else if (length < 1.0E-6) {
            return true;
        } else {
            return angleBetweenDeg(b, sub) <= d;
        }
    }

    public static double horizontalAngleDeg(Vec3 o, Vec3 v, Vec3 v2) {
        return angleBetweenDeg(v.horizontal(), v2.sub(o).horizontal());
    }
}
