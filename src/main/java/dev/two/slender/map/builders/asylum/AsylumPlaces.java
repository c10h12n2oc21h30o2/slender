package dev.two.slender.map.builders.asylum;

import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.Place;
import org.bukkit.Material;

final class AsylumPlaces {
    static final int[][] BREACHES = new int[][]{{-46, -12, -46, -9}, {46, 4, 46, 7}, {19, -44, 22, -44}, {-30, 30, -27, 30}};

    private AsylumPlaces() {
    }

    static void grounds(Builder b) {
        wall(b);
        garden(b);
        fountain(b, AsylumLayout.place("fuente"));
        greenhouse(b, AsylumLayout.place("invernadero"));
        ambulance(b, AsylumLayout.place("ambulancia"));
        gatehouse(b, AsylumLayout.place("porteria"));
        cemetery(b, AsylumLayout.place("cementerio"));
    }

    static void tower(Builder b) {
        byte y = 18;
        byte y2 = 30;

        for(int i = y + 1; i <= y + 9; ++i) {
            for(int x = -2; x <= 2; ++x) {
                for(int z = -2; z <= 2; ++z) {
                    boolean ok = Math.abs(x) == 2 || Math.abs(z) == 2;
                    boolean ok2 = i >= y + 6 && i <= y + 7 && (Math.abs(x) <= 1 || Math.abs(z) <= 1);
                    if (ok && !ok2) {
                        b.set(x, i, z, b.pick("stone_bricks", "stone_bricks", "cracked_stone_bricks"));
                    } else if (!ok) {
                        b.set(x, i, z, "air");
                    }
                }
            }
        }

        b.set(0, y + 9, 0, "stone_bricks");
        b.set(0, y + 8, 0, "bell[attachment=ceiling,facing=north]");
        b.fill(-2, y + 10, -2, 2, y + 10, 2, "deepslate_tiles");
        b.fill(-1, y + 11, -1, 1, y + 11, 1, "deepslate_tile_slab[type=bottom]");
        b.set(0, y + 11, 0, "deepslate_tile_wall");
        b.set(0, y2, 0, "redstone_lamp[lit=true]");
        b.set(0, y2 + 1, 0, "end_rod[facing=up]");
    }

    private static void wall(Builder b) {
        int[] grounds = AsylumLayout.GROUNDS;

        int x;
        for(x = grounds[0]; x <= grounds[2]; ++x) {
            wallColumn(b, x, grounds[1]);
            if (Math.abs(x) > 3) {
                wallColumn(b, x, grounds[3]);
            }
        }

        for(x = grounds[1]; x <= grounds[3]; ++x) {
            wallColumn(b, grounds[0], x);
            wallColumn(b, grounds[2], x);
        }

        for (int x1 : new int[]{-4, 4}) {
            b.fill(x1, 9, grounds[3], x1, 12, grounds[3], "stone_bricks");
            b.set(x1, 13, grounds[3], "lantern[hanging=false]");
        }

        b.fill(-3, 9, grounds[3], -3, 10, grounds[3], "iron_bars[east=true]");
        b.fill(3, 9, grounds[3], 3, 10, grounds[3], "iron_bars[west=true]");
    }

    private static void wallColumn(Builder b, int x, int z) {
        for (int[] c : BREACHES) {
            if (x >= c[0] && x <= c[2] && z >= c[1] && z <= c[3]) {
                if (b.chance(0.6)) {
                    b.set(x, 9, z, (String)(b.pick("cobblestone", "mossy_cobblestone", "stone_brick_slab[type=bottom]")));
                }

                return;
            }
        }

        for(int y = 9; y <= 11; ++y) {
            b.set(x, y, z, b.pick("stone_bricks", "stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "cobblestone"));
        }

        if (b.chance(0.3)) {
            b.set(x, 11, z, "air");
        }

    }

    private static void garden(Builder b) {
        for (int x1 : new int[]{-1, 1}) {

            for(int j = 7; j <= 13; ++j) {
                for(int z = 13; z <= 22; ++z) {
                    int x = x1 * j;
                    boolean ok = j == 7 || j == 13 || z == 13 || z == 22;
                    if (ok) {
                        b.set(x, 9, z, "stone_brick_slab[type=bottom]");
                    } else {
                        b.set(x, 8, z, (String)(b.pick("coarse_dirt", "rooted_dirt", "podzol")));
                        double d = b.rnd.nextDouble();
                        if (d < 0.2) {
                            b.set(x, 9, z, "dead_bush");
                        } else if (d < 0.23) {
                            b.set(x, 9, z, "wither_rose");
                        }
                    }
                }
            }

            AsylumNature.deadTree(b, x1 * 10, 9, 17, "oak_log", 4, 6);
        }

    }

    private static void fountain(Builder b, Place place) {
        int x = place.x();
        int z = place.z();
        byte y = 8;

        for(int i = -5; i <= 5; ++i) {
            for(int j = -5; j <= 5; ++j) {
                double distance = Math.hypot((double)i, (double)j);
                if (distance <= 5.5) {
                    b.set(x + i, y, z + j, (String)(b.pick("gravel", "cobblestone", "gravel", "andesite")));
                }

                if (distance > 2.5 && distance <= 3.5) {
                    b.set(x + i, y + 1, z + j, b.pick("stone_bricks", "stone_bricks", "cracked_stone_bricks"));
                } else if (distance <= 2.5) {
                    b.set(x + i, y, z + j, "cobblestone");
                    if (b.chance(0.15)) {
                        b.set(x + i, y + 1, z + j, "dead_bush");
                    }
                }
            }
        }

        b.set(x, y + 1, z, "stone_brick_wall");
        b.set(x, y + 2, z, "stone_bricks");
        b.set(x, y + 3, z, "stone_brick_wall");
        b.set(x, y + 4, z, "chiseled_stone_bricks");
    }

    private static void greenhouse(Builder b, Place place) {
        int n = place.x() - 6;
        int x2 = place.x() + 6;
        int z = place.z() - 3;
        int z1 = place.z() + 3;
        byte y = 8;

        int x;
        for(x = n; x <= x2; ++x) {
            for(int z2 = z; z2 <= z1; ++z2) {
                boolean ok = z2 == z || z2 == z1;
                boolean ok2 = x == n || x == x2;
                b.set(x, y, z2, (String)(b.pick("coarse_dirt", "mud_bricks", "coarse_dirt")));
                if (!ok && !ok2) {
                    if (b.chance(0.8)) {
                        b.set(x, y + 5, z2, "glass");
                    }
                } else if (ok && ok2) {
                    b.fill(x, y + 1, z2, x, y + 5, z2, "iron_bars");
                } else {
                    b.set(x, y + 1, z2, "bricks");
                    String block = ok ? "glass_pane[east=true,west=true]" : "glass_pane[north=true,south=true]";

                    for(int k = 2; k <= 4; ++k) {
                        if (b.chance(0.55)) {
                            b.set(x, y + k, z2, block);
                        }
                    }

                    b.set(x, y + 5, z2, "bricks");
                }
            }
        }

        b.air(place.x() + 2, y + 1, z1, place.x() + 2, y + 3, z1);

        for(x = n + 2; x <= x2 - 2; ++x) {
            for (int z2 : new int[]{z + 2, z1 - 2}) {
                if (x != place.x() + 2) {
                    b.set(x, y + 1, z2, "spruce_slab[type=top]");
                    if (b.chance(0.5)) {
                        b.set(x, y + 2, z2, b.pick("potted_dead_bush", "flower_pot", "potted_wither_rose"));
                    }
                }
            }
        }

    }

    private static void ambulance(Builder b, Place place) {
        int x = place.x();
        int z = place.z();
        byte y1 = 8;
        b.fill(x - 3, y1 + 1, z - 1, x + 3, y1 + 2, z + 1, "white_concrete");
        b.fill(x - 1, y1 + 1, z - 1, x + 1, y1 + 1, z - 1, "red_concrete");
        b.fill(x - 1, y1 + 1, z + 1, x + 1, y1 + 1, z + 1, "red_concrete");
        b.fill(x - 3, y1 + 2, z - 1, x - 3, y1 + 2, z + 1, "black_stained_glass");
        for (int[] c : new int[][]{{-2, -1}, {2, -1}, {-2, 1}, {2, 1}}) {
            b.set(x + c[0], y1 + 1, z + c[1], "coal_block");
        }

        b.fill(x - 2, y1 + 3, z - 1, x + 3, y1 + 3, z + 1, "smooth_quartz_slab[type=bottom]");
        int[] ambulancelamp = AsylumLayout.AMBULANCE_LAMP;
        b.set(x + ambulancelamp[0], y1 + ambulancelamp[1], z + ambulancelamp[2], "redstone_lamp[lit=true]");
        b.set(x + 3, y1 + 1, z, "iron_trapdoor[facing=east,half=bottom,open=true]");
        b.set(x + 4, y1 + 1, z, "white_carpet");
    }

    private static void gatehouse(Builder b, Place place) {
        int x = place.x();
        int z = place.z();
        byte y1 = 8;
        b.fill(x - 2, y1, z - 2, x + 2, y1, z + 2, "stone");
        b.wallsMixed(x - 2, y1 + 1, z - 2, x + 2, y1 + 3, z + 2, Material.STONE_BRICKS, Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS);
        b.air(x - 1, y1 + 1, z - 1, x + 1, y1 + 3, z + 1);
        b.fill(x - 2, y1 + 4, z - 2, x + 2, y1 + 4, z + 2, "spruce_slab[type=bottom]");
        b.air(x - 2, y1 + 1, z, x - 2, y1 + 2, z);
        b.set(x, y1 + 2, z - 2, "glass_pane[east=true,west=true]");
        b.set(x, y1 + 2, z + 2, "air");
        b.set(x + 1, y1 + 1, z - 1, "spruce_stairs[facing=south,half=bottom,shape=straight]");
        b.set(x + 1, y1 + 1, z + 1, "spruce_slab[type=top]");
        b.set(x + 1, y1 + 2, z + 1, "lantern[hanging=false]");
    }

    private static void cemetery(Builder b, Place place) {
        int x = place.x();
        int z = place.z();
        byte y = 8;
        b.fill(x - 2, y, z - 2, x + 2, y, z + 2, "polished_andesite");
        b.walls(x - 2, y + 1, z - 2, x + 2, y + 4, z + 2, Material.POLISHED_ANDESITE);
        b.air(x - 1, y + 1, z - 1, x + 1, y + 4, z + 1);
        b.fill(x - 2, y + 5, z - 2, x + 2, y + 5, z + 2, "polished_andesite_slab[type=bottom]");
        b.set(x, y + 5, z, "chiseled_stone_bricks");
        b.air(x, y + 1, z + 2, x, y + 2, z + 2);
        b.fill(x - 1, y + 1, z - 1, x + 1, y + 1, z - 1, "smooth_stone_slab[type=top]");
        b.set(x, y + 2, z - 1, "candle[candles=2,lit=false]");
        int[] a = new int[]{-12, -9, -6, 6, 9, 12};
        int length = a.length;

        for(int i = 0; i < length; ++i) {
            int n = a[i];
            for (int z2 : new int[]{-3, 0, 3}) {
                b.set(x + n, y + 1, z + z2, b.pick("andesite_wall", "stone_brick_wall", "mossy_stone_brick_wall", "cobblestone_wall"));
                b.set(x + n, y, z + z2 + 1, "coarse_dirt");
            }
        }

        int n;
        for(n = -14; n <= 14; ++n) {
            if (Math.abs(n) > 1) {
                b.set(x + n, y + 1, z + 5, "iron_bars[east=true,west=true]");
            }
        }

        for(n = -3; n <= 5; ++n) {
            b.set(x - 14, y + 1, z + n, "iron_bars[north=true,south=true]");
            b.set(x + 14, y + 1, z + n, "iron_bars[north=true,south=true]");
        }

    }
}
