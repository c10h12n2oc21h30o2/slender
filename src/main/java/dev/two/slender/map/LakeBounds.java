package dev.two.slender.map;

import java.util.List;
import java.util.Optional;

/** La zona del lago y el suelo de la sección: a dónde devuelve la corriente (la orilla más cercana). */
public final class LakeBounds {
    public static final int SEARCH = 64;
    private final LakeZone zone;
    private final List<BlockPos> floor;

    public LakeBounds(LakeZone zone, List<BlockPos> floor) {
        this.zone = zone;
        this.floor = List.copyOf(floor);
    }

    public LakeZone zone() {
        return this.zone;
    }

    /** La celda de suelo más cercana (en horizontal) al punto de la zona más cercano a (wx, wz). */
    public Optional<BlockPos> shore(double wx, double wz) {
        double tx;
        double tz;
        if (this.zone.contains(wx, wz)) {
            tx = wx;
            tz = wz;
        } else {
            Optional<int[]> in = this.zone.nearestInside(wx, wz, SEARCH);
            // muy lejos (cayó al vacío o se teletransportó): el suelo más cercano a donde está
            tx = in.map(c -> c[0] + 0.5).orElse(wx);
            tz = in.map(c -> c[1] + 0.5).orElse(wz);
        }
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos b : this.floor) {
            double d = Math.hypot(b.x() + 0.5 - tx, b.z() + 0.5 - tz);
            if (d < bd) {
                bd = d;
                best = b;
            }
        }
        return Optional.ofNullable(best);
    }
}
