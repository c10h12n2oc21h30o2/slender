package dev.two.slender.map.builders.forest;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.Place;
import org.bukkit.Material;

final class ForestPlaces {
    private static final int[][] CORNERS = new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
    private static final Material[] RUIN;

    private ForestPlaces() {
    }

    static void build(Builder b, Heightmap heights) {
        radioTower(b, spot(heights, "torre"));
        cabin(b, spot(heights, "cabana"));
        camp(b, spot(heights, "campamento"));
        chapel(b, spot(heights, "capilla"));
        stones(b, spot(heights, "piedras"));
        caravan(b, spot(heights, "caravana"));
        huntingStand(b, spot(heights, "caza"));
        shelter(b, spot(heights, "refugio"));
        crash(b, spot(heights, "coche"));
        well(b, spot(heights, "pozo"));
        tunnel(b, spot(heights, "tunel"));
        dock(b, spot(heights, "embarcadero"), heights.waterLevel());
    }

    private static Spot spot(Heightmap heights, String name) {
        Place place = ForestLayout.place(name);
        return new Spot(place.x(), heights.at(place.x(), place.z()), place.z());
    }

    private static void radioTower(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        int y1 = y + 31;
        b.fill(x - 2, y, z - 2, x + 2, y, z + 2, Material.POLISHED_ANDESITE);

        for(int i = y + 1; i < y1; ++i) {
            Material block = (i - y) / 5 % 2 == 0 ? Material.WHITE_CONCRETE : Material.RED_CONCRETE;
            for (int[] c : CORNERS) {
                b.set(x + c[0], i, z + c[1], block);
            }

            if ((i - y) % 4 == 0) {
                b.set(x, i, z - 1, "iron_bars[east=true,west=true]");
                b.set(x, i, z + 1, "iron_bars[east=true,west=true]");
                b.set(x - 1, i, z, "iron_bars[north=true,south=true]");
                b.set(x + 1, i, z, "iron_bars[north=true,south=true]");
            }
        }

        b.fill(x - 1, y1 - 1, z - 1, x + 1, y1 - 1, z + 1, "smooth_stone_slab[type=top]");
        b.set(x, y1, z, "redstone_lamp[lit=true]");
        b.set(x, y1 + 1, z, "lightning_rod");
        b.set(x, y1 + 2, z, "end_rod[facing=up]");
        b.room(x + 2, y, z - 2, x + 6, y + 4, z + 2, Material.ANDESITE, Material.SMOOTH_STONE, Material.SMOOTH_STONE);
        b.wallsMixed(x + 2, y + 1, z - 2, x + 6, y + 3, z + 2, Material.ANDESITE, Material.ANDESITE, Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS);
        b.air(x + 2, y + 1, z, x + 2, y + 2, z);
        b.set(x + 4, y + 2, z + 2, "glass_pane[east=true,west=true]");
        b.fill(x + 3, y + 1, z - 1, x + 5, y + 1, z - 1, "dark_oak_slab[type=top]");
        b.set(x + 3, y + 2, z - 1, Material.JUKEBOX);
        b.set(x + 5, y + 2, z - 1, Material.NOTE_BLOCK);
        b.stairs(x + 4, y + 1, z + 1, "spruce_stairs", "north");
        b.set(x + 4, y + 3, z, "lantern[hanging=true]");
    }

    private static void cabin(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        b.room(x - 4, y, z - 3, x + 4, y + 4, z + 3, Material.SPRUCE_PLANKS, Material.SPRUCE_PLANKS, Material.SPRUCE_PLANKS);
        int[][] ints = new int[][]{{-4, -3}, {4, -3}, {-4, 3}, {4, 3}};
        int length = ints.length;

        int n;
        for(n = 0; n < length; ++n) {
            int[] c = ints[n];
            b.fill(x + c[0], y + 1, z + c[1], x + c[0], y + 3, z + c[1], "spruce_log");
        }

        int y2;
        for(y2 = 0; y2 <= 3; ++y2) {
            for(length = x - 5; length <= x + 5; ++length) {
                b.set(length, y + 4 + y2, z + 4 - y2, "dark_oak_stairs[facing=north,half=bottom,shape=straight]");
                b.set(length, y + 4 + y2, z - 4 + y2, "dark_oak_stairs[facing=south,half=bottom,shape=straight]");
            }
        }

        b.fill(x - 5, y + 8, z, x + 5, y + 8, z, "dark_oak_slab[type=bottom]");

        for(y2 = 1; y2 <= 3; ++y2) {
            for(length = z - 3 + y2; length <= z + 3 - y2; ++length) {
                b.set(x - 4, y + 4 + y2, length, Material.SPRUCE_PLANKS);
                b.set(x + 4, y + 4 + y2, length, Material.SPRUCE_PLANKS);
            }
        }

        int[] cabinlamp = ForestLayout.CABIN_LAMP;
        b.set(x + cabinlamp[0], y + cabinlamp[1], z + cabinlamp[2], "redstone_lamp[lit=true]");
        b.fill(x, y + 1, z - 2, x, y + 3, z + 2, Material.SPRUCE_PLANKS);
        b.air(x, y + 1, z, x, y + 2, z);
        b.set(x - 3, y + 1, z - 2, "red_bed[part=head,facing=north]");
        b.set(x - 3, y + 1, z - 1, "red_bed[part=foot,facing=north]");
        b.set(x - 1, y + 1, z - 2, "chest[facing=south]");
        b.set(x + 2, y + 1, z + 1, "spruce_fence");
        b.set(x + 2, y + 2, z + 1, "spruce_pressure_plate");
        b.stairs(x + 3, y + 1, z + 1, "spruce_stairs", "west");
        b.stairs(x + 1, y + 1, z + 1, "spruce_stairs", "east");
        b.set(x + 3, y + 1, z - 2, "furnace[facing=south]");
        b.set(x + 1, y + 1, z - 2, "barrel[facing=up]");
        b.door(x - 2, y + 1, z + 3, "spruce_door", "south");
        b.set(x + 2, y + 2, z + 3, "glass_pane[east=true,west=true]");
        b.set(x - 4, y + 2, z, "glass_pane[north=true,south=true]");
        b.set(x + 4, y + 2, z - 1, "glass_pane[north=true,south=true]");
        b.fill(x - 3, y, z + 4, x + 3, y, z + 5, Material.SPRUCE_PLANKS);
        int[] a = new int[]{x - 3, x + 3};
        n = a.length;

        for(int i = 0; i < n; ++i) {
            int x1 = a[i];
            b.fill(x1, y + 1, z + 5, x1, y + 3, z + 5, "spruce_fence");
        }

        b.fill(x + 5, y + 1, z - 1, x + 5, y + 9, z - 1, Material.COBBLESTONE);
    }

    private static void camp(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();

        int n;
        for(n = -1; n <= 1; ++n) {
            for(int j = -1; j <= 1; ++j) {
                b.set(x + n, y, z + j, Material.COBBLESTONE);
            }
        }

        b.set(x, y, z, Material.COARSE_DIRT);
        b.set(x, y + 1, z, "campfire[lit=false]");
        b.set(x - 2, y + 1, z + 2, "spruce_log[axis=x]");
        b.set(x - 1, y + 1, z + 2, "spruce_log[axis=x]");
        b.set(x + 2, y + 1, z - 1, "spruce_log[axis=z]");
        tent(b, x - 4, y, z - 4, Material.WHITE_WOOL);
        tent(b, x + 2, y, z - 5, Material.LIGHT_GRAY_WOOL);

        for(n = x + 3; n <= x + 5; ++n) {
            b.set(n, y + 1, z + 3, "brown_carpet");
        }

        b.set(x - 5, y + 1, z + 3, "barrel[facing=up]");
        b.set(x - 1, y + 1, z - 3, "white_carpet");
    }

    private static void tent(Builder b, int n, int y, int z, Material block) {
        for(int x = n; x <= n + 2; ++x) {
            b.set(x, y + 1, z, block);
            b.set(x, y + 1, z + 2, block);
            b.set(x, y + 2, z + 1, block);
        }

    }

    private static void chapel(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        b.fill(x - 3, y, z - 6, x + 3, y, z + 4, Material.STONE_BRICKS);
        b.air(x - 2, y + 1, z - 5, x + 2, y + 7, z + 3);

        int n;
        int length;
        int z2;
        for(n = y + 1; n <= y + 6; ++n) {
            length = n - y;

            for(z2 = z - 6; z2 <= z + 4; ++z2) {
                ruin(b, x - 3, n, z2, length);
                ruin(b, x + 3, n, z2, length);
            }

            for(z2 = x - 2; z2 <= x + 2; ++z2) {
                ruin(b, z2, n, z - 6, length);
                if (length <= 4) {
                    ruin(b, z2, n, z + 4, length);
                }
            }
        }

        int[] a = new int[]{z - 4, z - 1, z + 2};
        length = a.length;

        int z3;
        for(z2 = 0; z2 < length; ++z2) {
            z3 = a[z2];

            for(int j = y + 3; j <= y + 4; ++j) {
                b.set(x - 3, j, z3, Material.AIR);
                b.set(x + 3, j, z3, Material.AIR);
            }
        }

        for(n = z - 6; n <= z - 3; ++n) {
            b.fill(x - 3, y + 7, n, x + 3, y + 7, n, "stone_brick_slab[type=bottom]");
        }

        b.walls(x - 1, y + 1, z + 4, x + 1, y + 9, z + 6, Material.STONE_BRICKS);
        b.air(x, y + 1, z + 4, x, y + 2, z + 6);
        b.fill(x - 1, y + 10, z + 4, x + 1, y + 10, z + 6, "stone_brick_slab[type=bottom]");
        b.set(x, y + 9, z + 5, "bell[attachment=ceiling,facing=north]");
        b.set(x, y + 1, z - 5, Material.POLISHED_ANDESITE);
        b.set(x - 1, y + 1, z - 5, "candle[candles=3,lit=false]");
        b.set(x + 1, y + 1, z - 5, "candle[candles=2,lit=false]");
        a = new int[]{z - 2, z, z + 2};
        length = a.length;

        for(z2 = 0; z2 < length; ++z2) {
            z3 = a[z2];
            for (int x2 : new int[]{x - 2, x - 1, x + 1, x + 2}) {
                b.stairs(x2, y + 1, z3, "spruce_stairs", "south");
            }
        }

        for(n = x - 7; n <= x - 5; n += 2) {
            for(length = z - 5; length <= z + 3; length += 3) {
                b.set(n, y + 1, length, b.pick("mossy_stone_brick_wall", "stone_brick_wall", "cobblestone_wall", "andesite_wall"));
                b.set(n, y, length + 1, Material.COARSE_DIRT);
            }
        }

        for(n = z - 6; n <= z + 4; ++n) {
            if (b.chance(0.7)) {
                b.set(x - 8, y + 1, n, "iron_bars[north=true,south=true]");
            }
        }

    }

    private static void ruin(Builder b, int x, int y, int z, int n) {
        if (n <= 2 || b.chance(0.9 - n * 0.1)) {
            b.set(x, y, z, b.pick(RUIN));
        }

    }

    private static void stones(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();

        for(int i = 0; i < 8; ++i) {
            double d = i * Math.PI / 4.0;
            int n = x + (int)Math.round(Math.sin(d) * 5.0);
            int z2 = z - (int)Math.round(Math.cos(d) * 5.0);
            int n2 = i % 2 == 0 ? 3 : 2;

            for(int j = y + 1; j <= y + n2; ++j) {
                b.set(n, j, z2, b.pick(Material.MOSSY_COBBLESTONE, Material.COBBLESTONE, Material.ANDESITE, Material.TUFF));
            }
        }

        b.set(x, y + 1, z, Material.SMOOTH_STONE);
        b.set(x + 1, y + 1, z, "smooth_stone_slab[type=bottom]");
        b.set(x, y + 2, z, "candle[candles=4,lit=false]");
    }

    private static void caravan(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        for (int[] c : new int[][]{{-3, -1}, {3, -1}, {-3, 2}, {3, 2}}) {
            b.set(x + c[0], y + 1, z + c[1], Material.POLISHED_BLACKSTONE);
        }

        b.fill(x - 4, y + 2, z - 1, x + 4, y + 2, z + 2, Material.SPRUCE_PLANKS);
        b.walls(x - 4, y + 3, z - 1, x + 4, y + 4, z + 2, Material.WHITE_TERRACOTTA);
        b.fill(x - 4, y + 5, z - 1, x + 4, y + 5, z + 2, "smooth_stone_slab[type=bottom]");
        b.air(x + 2, y + 3, z + 2, x + 2, y + 4, z + 2);
        b.stairs(x + 2, y + 1, z + 3, "spruce_stairs", "north");
        b.set(x - 1, y + 4, z + 2, "glass_pane[east=true,west=true]");
        b.set(x + 4, y + 4, z, "glass_pane[north=true,south=true]");
        b.set(x - 3, y + 3, z, "red_bed[part=head,facing=west]");
        b.set(x - 2, y + 3, z, "red_bed[part=foot,facing=west]");
        b.set(x + 1, y + 3, z, "spruce_fence");
        b.set(x + 1, y + 4, z, "spruce_pressure_plate");
    }

    private static void huntingStand(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        int[][] corners = CORNERS;
        int length = corners.length;

        int n;
        int[] c;
        for(n = 0; n < length; ++n) {
            c = corners[n];
            b.fill(x + c[0], y + 1, z + c[1], x + c[0], y + 8, z + c[1], "spruce_log");
        }

        b.fill(x, y + 1, z + 1, x, y + 5, z + 1, Material.SPRUCE_PLANKS);
        corners = new int[][]{{0, -1}, {-1, 0}, {0, 0}, {1, 0}, {0, 1}};
        length = corners.length;

        for(n = 0; n < length; ++n) {
            c = corners[n];
            b.set(x + c[0], y + 6, z + c[1], Material.SPRUCE_PLANKS);
        }

        b.set(x, y + 7, z - 1, "spruce_fence");
        b.set(x - 1, y + 7, z, "spruce_fence");
        b.set(x + 1, y + 7, z, "spruce_fence");
        b.fill(x - 1, y + 9, z - 1, x + 1, y + 9, z + 1, "spruce_slab[type=bottom]");

        for(int i = y + 1; i <= y + 7; ++i) {
            b.set(x, i, z + 2, "ladder[facing=south]");
        }

    }

    private static void shelter(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        b.fill(x - 3, y, z - 2, x + 3, y, z + 2, Material.COBBLESTONE);

        int x1;
        for(x1 = y + 1; x1 <= y + 3; ++x1) {
            for(int j = x - 3; j <= x + 3; ++j) {
                for(int k = z - 2; k <= z + 2; ++k) {
                    boolean ok = j == x - 3 || j == x + 3 || k == z - 2 || k == z + 2;
                    if (ok && (x1 - y <= 2 || b.chance(0.6))) {
                        b.set(j, x1, k, b.pick(Material.COBBLESTONE, Material.MOSSY_COBBLESTONE, Material.STONE));
                    }
                }
            }
        }

        b.air(x - 3, y + 1, z, x - 3, y + 2, z);

        for(x1 = x - 3; x1 <= x + 3; x1 += 2) {
            if (b.chance(0.6)) {
                b.fill(x1, y + 4, z - 2, x1, y + 4, z + 2, "spruce_log[axis=z]");
            }
        }

        b.set(x + 1, y + 1, z - 1, "cobblestone_slab[type=bottom]");
        b.set(x - 2, y + 3, z - 1, Material.COBWEB);
        b.set(x + 2, y + 3, z + 1, Material.COBWEB);
        b.set(x - 1, y + 1, z - 1, "campfire[lit=false]");
    }

    private static void crash(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        b.fill(x + 3, y + 1, z, x + 3, y + 8, z, "oak_log");

        for(int i = -2; i <= 2; ++i) {
            for(int j = -1; j <= 2; ++j) {
                for(int k = -2; k <= 2; ++k) {
                    if (i * i + j * j + k * k <= 6 && b.chance(0.8) && (i != 0 || k != 0 || j > 0)) {
                        b.set(x + 3 + i, y + 8 + j, z + k, "oak_leaves[persistent=true]");
                    }
                }
            }
        }

        b.fill(x - 2, y + 1, z - 1, x + 2, y + 1, z + 1, Material.RED_CONCRETE);
        b.fill(x - 1, y + 2, z - 1, x + 1, y + 2, z + 1, Material.BLACK_STAINED_GLASS);
        b.fill(x - 1, y + 3, z - 1, x + 1, y + 3, z + 1, Material.RED_CONCRETE);
        int[] carlamp = ForestLayout.CAR_LAMP;
        b.set(x + carlamp[0], y + carlamp[1], z + carlamp[2], "redstone_lamp[lit=true]");
        b.set(x + 2, y + 1, z + 1, "redstone_lamp[lit=false]");
        b.set(x, y + 2, z + 1, Material.AIR);
        b.set(x - 2, y + 1, z + 1, Material.BLACK_CONCRETE);
    }

    private static void well(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();

        int n;
        int length;
        for(n = -1; n <= 1; ++n) {
            for(length = -1; length <= 1; ++length) {
                if (n != 0 || length != 0) {
                    b.set(x + n, y + 1, z + length, Material.COBBLESTONE);
                }
            }
        }

        for(n = y - 2; n <= y; ++n) {
            b.set(x, n, z, Material.WATER);
        }

        int[][] corners = CORNERS;
        length = corners.length;

        for(int i = 0; i < length; ++i) {
            int[] c = corners[i];
            b.fill(x + c[0], y + 2, z + c[1], x + c[0], y + 3, z + c[1], "spruce_fence");
        }

        b.fill(x - 1, y + 4, z - 1, x + 1, y + 4, z + 1, "spruce_slab[type=bottom]");
        b.fill(x + 3, y + 1, z, x + 3, y + 2, z, Material.SPRUCE_PLANKS);
    }

    private static void tunnel(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();

        int n;
        int y2;
        for(n = -6; n <= -2; ++n) {
            for(y2 = -5; y2 <= 5; ++y2) {
                int y3 = y + 8 - Math.max(0, Math.abs(y2) - 2);

                for(int k = y - 1; k < y3; ++k) {
                    b.set(x + n, k, z + y2, Material.DIRT);
                }

                b.set(x + n, y3, z + y2, Material.GRASS_BLOCK);
            }
        }

        for(n = -4; n <= 4; ++n) {
            for(y2 = y + 1; y2 <= y + 8; ++y2) {
                b.set(x - 1, y2, z + n, b.pick(RUIN));
            }
        }

        for(n = -2; n <= 2; ++n) {
            for(y2 = y + 1; y2 <= y + 5; ++y2) {
                if (y2 != y + 5 || Math.abs(n) != 2) {
                    b.set(x - 1, y2, z + n, b.chance(0.75) ? Material.SPRUCE_PLANKS : Material.BLACK_CONCRETE);
                    b.set(x - 2, y2, z + n, Material.BLACK_CONCRETE);
                }
            }
        }

        for(n = 0; n <= 6; ++n) {
            b.set(x + n, y, z, Material.GRAVEL);
            b.set(x + n, y + 1, z, "rail[shape=east_west]");
        }

    }

    private static void dock(Builder b, Spot spot, int y) {
        int x = spot.x();
        int y1 = spot.y();
        int z = spot.z();
        b.room(x - 3, y1, z - 1, x, y1 + 4, z + 1, Material.SPRUCE_PLANKS, Material.SPRUCE_PLANKS, Material.SPRUCE_PLANKS);
        b.air(x - 1, y1 + 1, z - 1, x - 1, y1 + 2, z - 1);

        int n;
        for(n = 4; n <= 13; ++n) {
            for(int j = -1; j <= 1; ++j) {
                b.set(x + n, y + 1, z + j, Material.SPRUCE_PLANKS);
            }
        }

        for(n = 4; n <= 13; n += 3) {
            for (int z2 : new int[]{-1, 1}) {

                for(int k = y - 3; k <= y; ++k) {
                    b.set(x + n, k, z + z2, "spruce_log");
                }
            }
        }

        for(n = 15; n <= 18; ++n) {
            b.set(x + n, y, z + 2, "spruce_slab[type=bottom,waterlogged=true]");
            b.set(x + n, y, z + 4, "spruce_slab[type=bottom,waterlogged=true]");
        }

        b.set(x + 15, y, z + 3, "spruce_slab[type=bottom,waterlogged=true]");
        b.set(x + 18, y, z + 3, "spruce_slab[type=bottom,waterlogged=true]");
    }

    static {
        RUIN = new Material[]{Material.STONE_BRICKS, Material.STONE_BRICKS, Material.MOSSY_STONE_BRICKS, Material.CRACKED_STONE_BRICKS};
    }

    private static record Spot(int x, int y, int z) {
        private Spot(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public int x() {
            return this.x;
        }

        public int y() {
            return this.y;
        }

        public int z() {
            return this.z;
        }
    }
}
