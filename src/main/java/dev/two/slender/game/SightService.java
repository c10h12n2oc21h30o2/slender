package dev.two.slender.game;

import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.SightMath;
import dev.two.slender.logic.Vec3;
import java.util.Collection;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public final class SightService {
    private final SlenderConfig cfg;

    public SightService(SlenderConfig cfg) {
        this.cfg = cfg;
    }

    public static Vec3 vec(Location at) {
        return new Vec3(at.getX(), at.getY(), at.getZ());
    }

    public static Vec3 dir(Location at) {
        return Vec3.fromYawPitch(at.getYaw(), at.getPitch());
    }

    public boolean lineOfSight(Location at, Location at2) {
        if (at.getWorld() != at2.getWorld()) {
            return false;
        } else {
            Vector vector = at2.toVector().subtract(at.toVector());
            double length = vector.length();
            if (length < 0.05) {
                return true;
            } else {
                return at.getWorld().rayTraceBlocks(at, vector.normalize(), length, FluidCollisionMode.NEVER, true) == null;
            }
        }
    }

    public boolean looksAt(Player p, double degrees, double at, Location... ats) {
        Location eyeLocation = p.getEyeLocation();
        Vec3 vec = vec(eyeLocation);
        Vec3 dir = dir(eyeLocation);
        Location[] ats2 = ats;
        int length = ats.length;

        for(int i = 0; i < length; ++i) {
            Location at2 = ats2[i];
            if (at2 != null && at2.getWorld() == eyeLocation.getWorld() && SightMath.inCone(vec, dir, vec(at2), degrees, at) && this.lineOfSight(eyeLocation, at2)) {
                return true;
            }
        }

        return false;
    }

    public boolean observedByAny(Collection<Player> players, Location... ats) {
        for (Player p : players) {
            if (this.looksAt(p, this.cfg.observeHalfAngle, this.cfg.observeMaxDistance, ats)) {
                return true;
            }
        }

        return false;
    }

    public boolean staticLook(Player p, Location... ats) {
        return this.looksAt(p, this.cfg.staticLookHalfAngle, this.cfg.staticLookMaxDistance, ats);
    }
}
