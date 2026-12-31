package dev.two.slender.map.builders.forest;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.logic.Noise;
import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.Post;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.TreeType;

final class ForestNature {
    private static final byte BLOCKED = 7;
    private static final Material[] STONE;

    private ForestNature() {
    }

    static Material surface(Builder b, Heightmap heights, Noise noise, int x, int z) {
        if (heights.is(x, z, (byte)2)) {
            return b.pick(Material.MUD, Material.GRAVEL, Material.CLAY, Material.MUD);
        } else if (heights.is(x, z, (byte)1)) {
            return b.pick(Material.DIRT_PATH, Material.DIRT_PATH, Material.DIRT_PATH, Material.COARSE_DIRT, Material.GRAVEL);
        } else if (heights.is(x, z, (byte)8)) {
            return b.pick(Material.MUD, Material.COARSE_DIRT, Material.GRASS_BLOCK, Material.MOSS_BLOCK);
        } else {
            Material pick;
            switch (ForestLayout.biome(x, z, noise)) {
                case PINE -> pick = b.pick(Material.PODZOL, Material.PODZOL, Material.COARSE_DIRT, Material.GRASS_BLOCK, Material.MOSS_BLOCK);
                case BURNT -> pick = b.pick(Material.COARSE_DIRT, Material.COARSE_DIRT, Material.SOUL_SOIL, Material.PACKED_MUD, Material.ROOTED_DIRT);
                case DEAD -> pick = b.pick(Material.COARSE_DIRT, Material.GRASS_BLOCK, Material.ROOTED_DIRT, Material.PODZOL);
                case SWAMP -> pick = b.pick(Material.MUD, Material.GRASS_BLOCK, Material.MOSS_BLOCK, Material.MUDDY_MANGROVE_ROOTS, Material.GRASS_BLOCK);
                case MIXED -> pick = b.pick(Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.PODZOL, Material.COARSE_DIRT, Material.ROOTED_DIRT);
                default -> throw new MatchException((String)null, (Throwable)null);
            }

            return pick;
        }
    }

    static void plant(Builder b, Heightmap heights, Noise noise) {
        int radius = heights.radius() - 2;
        byte b2 = 80;
        HashSet<Long> out = new HashSet<>();

        int x;
        int z;
        for(x = -radius; x <= radius; x += 4) {
            for(z = -radius; z <= radius; z += 4) {
                int n = x + b.range(-1, 1);
                int z2 = z + b.range(-1, 1);
                boolean ok = Math.abs(n) >= b2 - 1 || Math.abs(z2) >= b2 - 1;
                if ((Math.abs(n) > 8 || z2 < b2 - 4) && clear(heights, n, z2, 3) && !nearPost(n, z2, 3) && (ok || !(noise.value((double)(n + 500), (double)(z2 - 500), 22.0) > 0.5))) {
                    ForestLayout.Biome biome = ForestLayout.biome(n, z2, noise);
                    if (b.chance(ok ? 0.9 : density(biome))) {
                        tree(b, biome, n, heights.at(n, z2) + 1, z2);
                        out.add(key(n, z2));
                    }
                }
            }
        }

        for(x = -radius; x <= radius; ++x) {
            for(z = -radius; z <= radius; ++z) {
                if (heights.is(x, z, (byte)2)) {
                    if (!heights.is(x, z, (byte)1) && ForestLayout.biome(x, z, noise) == ForestLayout.Biome.SWAMP && b.chance(0.06)) {
                        b.set(x, heights.waterLevel() + 1, z, "lily_pad");
                    }
                } else if (clear(heights, x, z, 0) && !nearTrunk(out, x, z) && !nearPost(x, z, 1)) {
                    undergrowth(b, ForestLayout.biome(x, z, noise), x, heights.at(x, z) + 1, z);
                }
            }
        }

        logs(b, heights, noise, out);
        rocks(b, heights, out);
    }

    private static double density(ForestLayout.Biome biome) {
        double d;
        switch (biome) {
            case PINE -> d = 0.8;
            case BURNT -> d = 0.45;
            case DEAD -> d = 0.5;
            case SWAMP -> d = 0.35;
            case MIXED -> d = 0.55;
            default -> throw new MatchException((String)null, (Throwable)null);
        }

        return d;
    }

    private static void tree(Builder b, ForestLayout.Biome biome, int x, int y, int z) {
        switch (biome) {
            case PINE:
                b.tree(x, y, z, b.pick(TreeType.REDWOOD, TreeType.TALL_REDWOOD, TreeType.TALL_REDWOOD, TreeType.MEGA_PINE));
                break;
            case BURNT:
                charred(b, x, y, z);
                break;
            case DEAD:
                deadTree(b, x, y, z, "birch_log", 6, 10);
                break;
            case SWAMP:
                if (b.chance(0.6)) {
                    b.tree(x, y, z, TreeType.SWAMP);
                } else {
                    deadTree(b, x, y, z, "oak_log", 4, 7);
                }
                break;
            case MIXED:
                b.tree(x, y, z, b.pick(TreeType.TREE, TreeType.TREE, TreeType.BIRCH, TreeType.REDWOOD, TreeType.TALL_BIRCH));
        }

    }

    private static void deadTree(Builder b, int x1, int y1, int z1, String block, int min, int max) {
        int range = b.range(min, max);
        b.fill(x1, y1, z1, x1, y1 + range - 1, z1, block);

        for(int i = b.range(2, 3); i > 0; --i) {
            int y = y1 + b.range(2, range - 2);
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

    private static void charred(Builder b, int x1, int y1, int z1) {
        int range = b.chance(0.3) ? b.range(1, 2) : b.range(4, 8);
        b.fill(x1, y1, z1, x1, y1 + range - 1, z1, "dark_oak_wood");
        if (range > 3 && b.chance(0.6)) {
            b.set(x1 + (b.chance(0.5) ? 1 : -1), y1 + range - 2, z1, "dark_oak_wood");
        }

    }

    private static void undergrowth(Builder b, ForestLayout.Biome biome, int x, int y, int z) {
        double d = b.rnd.nextDouble();
        switch (biome) {
            case PINE:
                if (d < 0.07) {
                    b.set(x, y, z, "fern");
                } else if (d < 0.09) {
                    tall(b, x, y, z, "large_fern");
                } else if (d < 0.1) {
                    b.set(x, y, z, "brown_mushroom");
                } else if (d < 0.13) {
                    b.set(x, y, z, "moss_carpet");
                }
                break;
            case BURNT:
                if (d < 0.04) {
                    b.set(x, y, z, "dead_bush");
                } else if (d < 0.05) {
                    b.set(x, y, z, "short_grass");
                }
                break;
            case DEAD:
                if (d < 0.05) {
                    b.set(x, y, z, "dead_bush");
                } else if (d < 0.1) {
                    b.set(x, y, z, "short_grass");
                }
                break;
            case SWAMP:
                if (d < 0.08) {
                    b.set(x, y, z, "short_grass");
                } else if (d < 0.11) {
                    b.set(x, y, z, "fern");
                } else if (d < 0.15) {
                    b.set(x, y, z, "moss_carpet");
                } else if (d < 0.16) {
                    b.set(x, y, z, "brown_mushroom");
                }
                break;
            case MIXED:
                if (d < 0.1) {
                    b.set(x, y, z, "short_grass");
                } else if (d < 0.12) {
                    b.set(x, y, z, "fern");
                } else if (d < 0.135) {
                    tall(b, x, y, z, "tall_grass");
                } else if (d < 0.14) {
                    b.set(x, y, z, "wither_rose");
                }
        }

    }

    private static void tall(Builder b, int x, int y, int z, String block) {
        b.set(x, y, z, block + "[half=lower]");
        b.set(x, y + 1, z, block + "[half=upper]");
    }

    private static void logs(Builder b, Heightmap heights, Noise noise, Set<Long> x) {
        byte max = 77;

        for(int i = 0; i < 45; ++i) {
            int range = b.range(-max, max);
            int z = b.range(-max, max);
            int n = b.range(3, 6);
            boolean chance = b.chance(0.5);
            ForestLayout.Biome biome = ForestLayout.biome(range, z, noise);
            if (biome != ForestLayout.Biome.SWAMP) {
                int at = heights.at(range, z);
                boolean ok = true;

                int z2;
                for(int j = 0; j < n && ok; ++j) {
                    int x2 = range + (chance ? j : 0);
                    z2 = z + (chance ? 0 : j);
                    ok = clear(heights, x2, z2, 1) && heights.at(x2, z2) == at && !nearTrunk(x, x2, z2) && !nearPost(x2, z2, 2);
                }

                if (ok) {
                    String text;
                    switch (biome) {
                        case PINE -> text = "spruce_log";
                        case BURNT -> text = "dark_oak_wood";
                        case DEAD -> text = "birch_log";
                        default -> text = "oak_log";
                    }

                    String text2 = text;
                    String block = text2 + "[axis=" + (chance ? "x" : "z") + "]";

                    for(z2 = 0; z2 < n; ++z2) {
                        b.set(range + (chance ? z2 : 0), at + 1, z + (chance ? 0 : z2), block);
                    }
                }
            }
        }

    }

    private static void rocks(Builder b, Heightmap heights, Set<Long> x) {
        byte max = 77;

        for(int i = 0; i < 30; ++i) {
            int range = b.range(-max, max);
            int z = b.range(-max, max);
            if (clear(heights, range, z, 2) && !nearTrunk(x, range, z) && !nearPost(range, z, 3)) {
                for(int j = -1; j <= 1; ++j) {
                    for(int k = -1; k <= 1; ++k) {
                        if (b.chance(0.7)) {
                            b.set(range + j, heights.at(range + j, z + k) + 1, z + k, b.pick(STONE));
                        }
                    }
                }

                if (b.chance(0.6)) {
                    b.set(range, heights.at(range, z) + 2, z, b.pick(STONE));
                }
            }
        }

    }

    static boolean clear(Heightmap heights, int x, int z, int n) {
        for(int i = -n; i <= n; ++i) {
            for(int j = -n; j <= n; ++j) {
                if (heights.is(x + i, z + j, (byte)7)) {
                    return false;
                }
            }
        }

        return true;
    }

    private static boolean nearPost(int x, int z, int radius) {
        for (Post post : ForestLayout.POSTS) {
            if (Math.abs(post.x() - x) <= radius && Math.abs(post.z() - z) <= radius) {
                return true;
            }
        }

        return false;
    }

    private static boolean nearTrunk(Set<Long> x, int z, int n) {
        for(int i = -1; i <= 1; ++i) {
            for(int j = -1; j <= 1; ++j) {
                if (x.contains(key(z + i, n + j))) {
                    return true;
                }
            }
        }

        return false;
    }

    private static long key(int x, int z) {
        return (long)x << 32 ^ (long)z & 4294967295L;
    }

    static {
        STONE = new Material[]{Material.MOSSY_COBBLESTONE, Material.COBBLESTONE, Material.ANDESITE, Material.STONE, Material.MOSSY_COBBLESTONE};
    }
}
