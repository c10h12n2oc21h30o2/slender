package dev.two.slender.map.gen;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.map.Builder;
import org.bukkit.Material;

public final class TerrainPainter {
    private static final int[][] DIRS = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private TerrainPainter() {
    }

    public static void paint(Builder b, Heightmap heights, Surface surface) {
        int radius = heights.radius();
        int waterLevel = heights.waterLevel();

        for(int x = -radius; x <= radius; ++x) {
            for(int z = -radius; z <= radius; ++z) {
                int at = heights.at(x, z);

                int y;
                for(y = at - 3; y < at; ++y) {
                    b.set(x, y, z, Material.DIRT);
                }

                b.set(x, at, z, surface.top(x, z, at));
                if (heights.is(x, z, (byte)2)) {
                    for(y = at + 1; y <= waterLevel; ++y) {
                        b.set(x, y, z, Material.WATER);
                    }

                    if (heights.is(x, z, (byte)1)) {
                        b.set(x, waterLevel, z, Material.SPRUCE_PLANKS);
                        if (bridgeSide(heights, x, z)) {
                            b.set(x, waterLevel + 1, z, "spruce_fence");
                        }
                    }
                }
            }
        }

    }

    private static boolean bridgeSide(Heightmap heights, int x, int z) {
        for (int[] c : DIRS) {
            if (heights.is(x + c[0], z + c[1], (byte)2) && !heights.is(x + c[0], z + c[1], (byte)1)) {
                return true;
            }
        }

        return false;
    }

    public interface Surface {
        Material top(int n, int n2, int n3);
    }
}
