package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.List;

public final class ChunkArea {
    private ChunkArea() {
    }

    public static List<int[]> chunks(int x1, int z1, int x2, int z2) {
        ArrayList<int[]> out = new ArrayList<>();

        for(int i = Math.min(x1, x2) >> 4; i <= Math.max(x1, x2) >> 4; ++i) {
            for(int j = Math.min(z1, z2) >> 4; j <= Math.max(z1, z2) >> 4; ++j) {
                out.add(new int[]{i, j});
            }
        }

        return out;
    }
}
