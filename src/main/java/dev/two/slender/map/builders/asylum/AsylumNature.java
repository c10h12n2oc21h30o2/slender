package dev.two.slender.map.builders.asylum;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.logic.Noise;
import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.Place;
import dev.two.slender.map.gen.Post;
import org.bukkit.Material;
import org.bukkit.TreeType;

final class AsylumNature {
    private AsylumNature() {
    }

    static boolean inGrounds(int x, int z, int margin) {
        int[] grounds = AsylumLayout.GROUNDS;
        return x >= grounds[0] - margin && x <= grounds[2] + margin && z >= grounds[1] - margin && z <= grounds[3] + margin;
    }

    static Material surface(Builder b, Heightmap heights, Noise noise, int x, int z) {
        if (heights.is(x, z, (byte)1)) {
            return b.pick(Material.GRAVEL, Material.GRAVEL, Material.GRAVEL, Material.COARSE_DIRT, Material.ANDESITE);
        } else if (inGrounds(x, z, 0)) {
            return b.pick(Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.COARSE_DIRT, Material.ROOTED_DIRT);
        } else {
            return noise.value((double)x, (double)z, 18.0) > 0.6 ? b.pick(Material.PODZOL, Material.COARSE_DIRT, Material.PODZOL) : b.pick(Material.COARSE_DIRT, Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.PACKED_MUD, Material.ROOTED_DIRT);
        }
    }

    static void plant(Builder b, Heightmap heights, Noise noise) {
        int radius = heights.radius() - 2;
        byte b2 = 76;

        int x;
        int z;
        int y;
        for(x = -radius; x <= radius; x += 4) {
            for(z = -radius; z <= radius; z += 4) {
                y = x + b.range(-1, 1);
                int z1 = z + b.range(-1, 1);
                boolean ok = Math.abs(y) >= b2 - 1 || Math.abs(z1) >= b2 - 1;
                if ((Math.abs(y) > 8 || z1 < b2 - 4) && !inGrounds(y, z1, 3) && clear(heights, y, z1, 3) && !nearPost(y, z1, 3) && b.chance(ok ? 0.85 : 0.3)) {
                    int y1 = heights.at(y, z1) + 1;
                    double d = b.rnd.nextDouble();
                    if (d < 0.25) {
                        b.tree(y, y1, z1, TreeType.PALE_OAK);
                    } else if (d < 0.6) {
                        deadTree(b, y, y1, z1, "oak_log", 5, 9);
                    } else if (d < 0.85) {
                        deadTree(b, y, y1, z1, "spruce_log", 6, 11);
                    } else {
                        deadTree(b, y, y1, z1, "dark_oak_log", 4, 7);
                    }
                }
            }
        }

        for(x = -radius; x <= radius; ++x) {
            for(z = -radius; z <= radius; ++z) {
                if (clear(heights, x, z, 0) && !nearPlace(x, z) && !nearPost(x, z, 1) && AsylumLayout.PLAN.at(0, x, z) == ' ' && AsylumLayout.PLAN.at(-1, x, z) == ' ' && Math.abs(x) != AsylumLayout.GROUNDS[2] && z != AsylumLayout.GROUNDS[1] && z != AsylumLayout.GROUNDS[3]) {
                    y = heights.at(x, z) + 1;
                    double d = b.rnd.nextDouble();
                    if (inGrounds(x, z, 0)) {
                        if (d < 0.05) {
                            b.set(x, y, z, "short_grass");
                        } else if (d < 0.07) {
                            b.set(x, y, z, "dead_bush");
                        }
                    } else if (d < 0.05) {
                        b.set(x, y, z, "dead_bush");
                    } else if (d < 0.1) {
                        b.set(x, y, z, "short_grass");
                    } else if (d < 0.105) {
                        b.set(x, y, z, "wither_rose");
                    }
                }
            }
        }

    }

    static void deadTree(Builder b, int x1, int y1, int z1, String block, int min, int max) {
        int range = b.range(min, max);
        b.fill(x1, y1, z1, x1, y1 + range - 1, z1, block);

        for(int i = b.range(2, 3); i > 0; --i) {
            int y = y1 + b.range(2, Math.max(2, range - 2));
            boolean chance = b.chance(0.5);
            int n = b.chance(0.5) ? 1 : -1;
            int x = chance ? n : 0;
            int z = chance ? 0 : n;
            String text = block + "[axis=" + (chance ? "x" : "z") + "]";
            b.set(x1 + x, y, z1 + z, text);
            if (b.chance(0.5)) {
                b.set(x1 + 2 * x, y + 1, z1 + 2 * z, text);
            }
        }

    }

    private static boolean clear(Heightmap heights, int x, int z, int n) {
        for(int i = -n; i <= n; ++i) {
            for(int j = -n; j <= n; ++j) {
                if (heights.is(x + i, z + j, (byte)3)) {
                    return false;
                }
            }
        }

        return Math.abs(x) > 9 || z < 60;
    }

    private static boolean nearPlace(int x, int z) {
        for (Place place : AsylumLayout.PLACES) {
            if (Math.hypot((double)(x - place.x()), (double)(z - place.z())) <= (place.pad() + 2)) {
                return true;
            }
        }

        return false;
    }

    private static boolean nearPost(int x, int z, int radius) {
        for (Post post : AsylumLayout.POSTS) {
            if (Math.abs(x - post.x()) <= radius && Math.abs(z - post.z()) <= radius) {
                return true;
            }
        }

        return false;
    }
}
