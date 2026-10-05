package dev.two.slender.night.items;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;

/** Partículas con el dato que pidan (en Paper 26.3 FLASH pide un Color; sin él lanza una excepción). */
public final class Particles {
    private Particles() {
    }

    public static Object defaultData(Particle p) {
        Class<?> t = p.getDataType();
        if (t == Void.class) {
            return null;
        }
        if (t == Color.class) {
            return Color.WHITE;
        }
        if (t == Float.class) {
            return 0F;
        }
        if (t == Integer.class) {
            return 0;
        }
        return null;
    }

    public static void spawn(Location at, Particle p, int count, double dx, double dy, double dz, double speed) {
        Object data = defaultData(p);
        if (data == null) {
            at.getWorld().spawnParticle(p, at, count, dx, dy, dz, speed);
        } else {
            at.getWorld().spawnParticle(p, at, count, dx, dy, dz, speed, data);
        }
    }
}
