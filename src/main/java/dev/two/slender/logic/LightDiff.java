package dev.two.slender.logic;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class LightDiff {
    private LightDiff() {
    }

    public static long pack(int x, int y, int z) {
        return (long)(x & 67108863) << 38 | (long)(z & 67108863) << 12 | (long)(y & 4095);
    }

    public static int unpackX(long packed) {
        return (int)(packed >> 38);
    }

    public static int unpackY(long packed) {
        return (int)(packed << 52 >> 52);
    }

    public static int unpackZ(long packed) {
        return (int)(packed << 26 >> 38);
    }

    /** El nivel que se ve en una celda que iluminan varias linternas: el más alto (0 = ninguna). */
    public static int brightest(java.util.Collection<Map<Long, Integer>> lit, long cell) {
        int best = 0;
        for (Map<Long, Integer> one : lit) {
            best = Math.max(best, one.getOrDefault(cell, 0));
        }
        return best;
    }

    public static Result diff(Map<Long, Integer> before, Map<Long, Integer> after) {
        HashSet<Long> toRestore = new HashSet<>();
        for (Long n : before.keySet()) {
            if (!after.containsKey(n)) {
                toRestore.add(n);
            }
        }

        HashMap<Long, Integer> toLight = new HashMap<>();
        for (Map.Entry entry : after.entrySet()) {
            if (!((Integer)entry.getValue()).equals(before.get(entry.getKey()))) {
                toLight.put((Long)entry.getKey(), (Integer)entry.getValue());
            }
        }

        return new Result(toRestore, toLight);
    }

    public static record Result(Set<Long> toRestore, Map<Long, Integer> toLight) {
        public Result(Set<Long> toRestore, Map<Long, Integer> toLight) {
            this.toRestore = toRestore;
            this.toLight = toLight;
        }

        public Set<Long> toRestore() {
            return this.toRestore;
        }

        public Map<Long, Integer> toLight() {
            return this.toLight;
        }
    }
}
