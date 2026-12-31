package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class HubFog {
    private HubFog() {
    }

    public static int viewDistance(int normal, int fog) {
        if (fog <= 0) {
            return normal;
        } else {
            int n = Math.max(2, fog);
            return normal <= 1 ? n : Math.min(normal, n);
        }
    }

    public static boolean onPlatform(double x, double z) {
        int n = (int)Math.floor(x);
        int z2 = (int)Math.floor(z);
        return n >= -30 && n <= 30 && z2 >= -2 && z2 <= 7;
    }

    public static boolean onTracks(double x, double z) {
        int n = (int)Math.floor(x);
        int z2 = (int)Math.floor(z);
        return n >= -35 && n <= 35 && z2 >= 8 && z2 <= 16;
    }

    public static List<double[]> mist(double x, double z, int count, double radius, Random rnd) {
        ArrayList<double[]> out = new ArrayList<>();

        for(int i = 0; i < count * 3 && out.size() < count; ++i) {
            double d = rnd.nextDouble() * 2.0 * Math.PI;
            double d2 = radius * Math.sqrt(rnd.nextDouble());
            double x2 = x + Math.cos(d) * d2;
            double z2 = z + Math.sin(d) * d2;
            if (onPlatform(x2, z2)) {
                out.add(new double[]{x2, 2.0 + rnd.nextDouble() * 0.6, z2});
            } else if (onTracks(x2, z2)) {
                out.add(new double[]{x2, 1.0 + rnd.nextDouble() * 0.6, z2});
            }
        }

        return out;
    }
}
