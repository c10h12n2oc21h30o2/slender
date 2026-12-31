package dev.two.slender.map.builders.cornfield;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.logic.Noise;
import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.Place;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.TreeType;

final class CornfieldNature {
    private CornfieldNature() {
    }

    static Material surface(Builder b, Heightmap heights, boolean[][] oks, int x, int z) {
        if (heights.is(x, z, (byte)2)) {
            return b.pick(Material.MUD, Material.GRAVEL, Material.CLAY);
        } else if (heights.is(x, z, (byte)1)) {
            return b.pick(Material.DIRT_PATH, Material.DIRT_PATH, Material.DIRT_PATH, Material.COARSE_DIRT);
        } else if (heights.is(x, z, (byte)8)) {
            return b.pick(Material.MUD, Material.GRASS_BLOCK, Material.COARSE_DIRT);
        } else if (CornfieldLayout.corn(oks, heights, x, z)) {
            return b.pick(Material.DIRT, Material.COARSE_DIRT, Material.ROOTED_DIRT);
        } else if (CornfieldLayout.inMaze(x, z)) {
            return b.pick(Material.COARSE_DIRT, Material.DIRT, Material.GRASS_BLOCK, Material.COARSE_DIRT);
        } else {
            return heights.is(x, z, (byte)4) && z < -40 ? b.pick(Material.COARSE_DIRT, Material.GRASS_BLOCK, Material.GRAVEL, Material.GRASS_BLOCK) : b.pick(Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.COARSE_DIRT);
        }
    }

    static void corn(Builder b, Heightmap heights, boolean[][] oks) {
        for(int x = -42; x <= 39; ++x) {
            for(int z = -36; z <= 33; ++z) {
                int y = heights.at(x, z) + 1;
                if (!CornfieldLayout.corn(oks, heights, x, z)) {
                    if (!heights.is(x, z, (byte)1) && !heights.is(x, z, (byte)4) && b.chance(0.06)) {
                        b.set(x, y, z, "short_grass");
                    }
                } else {
                    String block = b.chance(0.7) ? "bamboo_block[axis=y]" : "stripped_bamboo_block[axis=y]";
                    b.set(x, y, z, block);
                    b.set(x, y + 1, z, block);
                    int range = b.range(1, 2);

                    for(int k = 1; k <= range; ++k) {
                        String text = k == range ? "bamboo[age=1,leaves=large,stage=0]" : "bamboo[age=1,leaves=small,stage=0]";
                        b.set(x, y + 1 + k, z, text);
                    }
                }
            }
        }

    }

    static void plant(Builder b, Heightmap heights, Noise noise, List<int[]> ints) {
        int radius = heights.radius() - 2;
        byte b2 = 76;

        int x;
        int z;
        int y;
        for(x = -radius; x <= radius; x += 5) {
            for(z = -radius; z <= radius; z += 5) {
                y = x + b.range(-1, 1);
                int z1 = z + b.range(-1, 1);
                boolean ok = Math.abs(y) >= b2 - 1 || Math.abs(z1) >= b2 - 1;
                if ((Math.abs(y) > 12 || z1 < 56) && clear(heights, y, z1, 3) && !nearPost(ints, y, z1, 3) && !nearPlace(y, z1, 4) && (ok || !CornfieldLayout.inMaze(y, z1) && (Math.abs(y) > 62 || z1 <= -48 || z1 >= 42)) && b.chance(ok ? 0.8 : 0.25)) {
                    int y1 = heights.at(y, z1) + 1;
                    double d = b.rnd.nextDouble();
                    if (d < 0.45) {
                        b.tree(y, y1, z1, TreeType.TREE);
                    } else if (d < 0.7) {
                        b.tree(y, y1, z1, TreeType.PALE_OAK);
                    } else if (d < 0.85) {
                        b.tree(y, y1, z1, TreeType.BIRCH);
                    } else {
                        deadTree(b, y, y1, z1);
                    }
                }
            }
        }

        for(x = -radius; x <= radius; ++x) {
            for(z = -radius; z <= radius; ++z) {
                if (!CornfieldLayout.inMaze(x, z) && clear(heights, x, z, 0) && !nearPost(ints, x, z, 1) && !nearPlace(x, z, 1) && Math.abs(x) != b2 && Math.abs(z) != b2 && (Math.abs(x) > 9 || z < 60) && !nearBattery(x, z)) {
                    y = heights.at(x, z) + 1;
                    double d = b.rnd.nextDouble();
                    if (d < 0.12) {
                        b.set(x, y, z, "short_grass");
                    } else if (d < 0.135) {
                        b.set(x, y, z, "dead_bush");
                    } else if (d < 0.14 && noise.value((double)x, (double)z, 16.0) > 0.5) {
                        b.set(x, y, z, "hay_block[axis=y]");
                    }
                }
            }
        }

    }

    static void deadTree(Builder b, int x1, int y1, int z1) {
        int range = b.range(4, 7);
        b.fill(x1, y1, z1, x1, y1 + range - 1, z1, "oak_log");

        for(int i = 0; i < 2; ++i) {
            int y = y1 + b.range(2, range - 2);
            boolean chance = b.chance(0.5);
            int n = b.chance(0.5) ? 1 : -1;
            int x = chance ? n : 0;
            int z = chance ? 0 : n;
            String block = chance ? "oak_log[axis=x]" : "oak_log[axis=z]";
            b.set(x1 + x, y, z1 + z, block);
        }

    }

    private static boolean clear(Heightmap heights, int x, int z, int n) {
        for(int i = -n; i <= n; ++i) {
            for(int j = -n; j <= n; ++j) {
                if (heights.is(x + i, z + j, (byte)11)) {
                    return false;
                }
            }
        }

        return true;
    }

    private static boolean nearBattery(int x, int z) {
        for (int[] c : CornfieldLayout.BATTERIES_OUT) {
            if (Math.abs(x - c[0]) <= 1 && Math.abs(z - c[1]) <= 1) {
                return true;
            }
        }

        return false;
    }

    private static boolean nearPlace(int x, int z, int margin) {
        for (Place place : CornfieldLayout.all()) {
            if (Math.hypot((double)(x - place.x()), (double)(z - place.z())) <= (place.pad() + margin)) {
                return true;
            }
        }

        return false;
    }

    private static boolean nearPost(List<int[]> poles, int x, int z, int radius) {
        return CornfieldLayout.POSTS.stream().anyMatch(p -> Math.abs(x - p.x()) <= radius && Math.abs(z - p.z()) <= radius)
                || poles.stream().anyMatch(p -> Math.abs(x - p[0]) <= radius && Math.abs(z - p[1]) <= radius);
    }
}
