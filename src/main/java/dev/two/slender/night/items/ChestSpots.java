package dev.two.slender.night.items;

import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Sitios para los baúles: lejos de los spawns y separados entre sí (spec B §7.2). Puro. */
public final class ChestSpots {
    private ChestSpots() {
    }

    /** Hasta n sitios entre los candidatos (ya filtrados como suelo libre); si no caben, menos. */
    public static List<BlockPos> pick(int n, List<BlockPos> candidates, double minFromSpawn, List<BlockPos> spawns,
                                      double minBetween, Random r) {
        List<BlockPos> pool = new ArrayList<>(candidates);
        Collections.shuffle(pool, r);
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos c : pool) {
            if (out.size() >= n) {
                break;
            }
            boolean farSpawn = spawns.stream().allMatch(s -> Math.hypot(s.x() - c.x(), s.z() - c.z()) >= minFromSpawn);
            boolean apart = out.stream().allMatch(o -> Math.hypot(o.x() - c.x(), o.z() - c.z()) >= minBetween);
            if (farSpawn && apart) {
                out.add(c);
            }
        }
        return out;
    }
}
