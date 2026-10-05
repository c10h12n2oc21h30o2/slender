package dev.two.slender.night.items;

import java.util.Collection;

/** Slender sube con los niveles de más del grupo (spec B §8.1). */
public final class GroupPower {
    private GroupPower() {
    }

    public static int steps(Collection<Loadout> players, int levelsPerStep) {
        int extra = 0;
        for (Loadout l : players) {
            extra += (l.itemLevel() - 1) + (l.passiveLevel() - 1);
        }
        return extra / Math.max(1, levelsPerStep);
    }

    public static double aggression(int steps, double perStep) {
        return steps * perStep;
    }

    public static double staticFactor(int steps, double perStep) {
        return 1.0 + steps * perStep;
    }
}
