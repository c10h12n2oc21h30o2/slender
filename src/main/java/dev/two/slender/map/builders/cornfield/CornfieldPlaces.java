package dev.two.slender.map.builders.cornfield;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.Place;
import java.util.List;

final class CornfieldPlaces {
    private CornfieldPlaces() {
    }

    private static Spot spot(Heightmap heights, String name) {
        Place place = CornfieldLayout.place(name);
        return new Spot(place.x(), heights.at(place.x(), place.z()), place.z());
    }

    static void build(Builder b, Heightmap heights, List<int[]> ints) {
        silo(b, spot(heights, "silo"));
        mill(b, spot(heights, "molino"));
        waterTower(b, spot(heights, "deposito"));
        cropCircle(b, spot(heights, "circulo"));
        combine(b, spot(heights, "cosechadora"));
        pumpkins(b, spot(heights, "calabazas"));
        coop(b, spot(heights, "gallinero"));
        well(b, spot(heights, "pozo"));
        bridge(b, spot(heights, "puente"));
        outhouse(b, spot(heights, "letrina"));
        for (Place place : CornfieldLayout.SCARECROWS) {
            scarecrow(b, place.x(), heights.at(place.x(), place.z()), place.z(), true);
        }

        for (int[] a : ints) {
            pole(b, a[0], heights.at(a[0], a[1]), a[1]);
        }

    }

    static void roofs(Builder b, Heightmap heights) {
        Spot spot = spot(heights, "casa");
        Spot spot2 = spot(heights, "granero");
        porch(b, spot.y());
        houseRoof(b, spot.y());
        barnRoof(b, spot2.y());
    }

    private static void silo(Builder b, Spot spot) {
        for(int i = -5; i <= 5; ++i) {
            for(int j = -5; j <= 5; ++j) {
                double distance = Math.hypot((double)i, (double)j);
                int x = spot.x() + i;
                int z = spot.z() + j;
                if (distance <= 3.5) {
                    b.set(x, spot.y(), z, "smooth_stone");
                }

                if (distance > 3.5 && distance <= 4.5) {
                    for(int k = 1; k <= 14; ++k) {
                        b.set(x, spot.y() + k, z, b.pick("light_gray_terracotta", "light_gray_terracotta", "light_gray_terracotta", "white_terracotta"));
                    }
                }

                if (distance <= 4.5) {
                    b.set(x, spot.y() + 15, z, "polished_andesite");
                }

                if (distance <= 3.0) {
                    b.set(x, spot.y() + 16, z, "polished_andesite");
                }
            }
        }

        b.air(spot.x(), spot.y() + 1, spot.z() + 4, spot.x(), spot.y() + 2, spot.z() + 4);
        b.fill(spot.x(), spot.y() + 9, spot.z(), spot.x(), spot.y() + 14, spot.z(), "iron_chain[axis=y]");
        b.set(spot.x(), spot.y() + 17, spot.z(), "lightning_rod[facing=up]");
        b.fill(spot.x() - 2, spot.y() + 1, spot.z() + 2, spot.x() - 1, spot.y() + 1, spot.z() + 2, "hay_block[axis=y]");
    }

    private static void mill(Builder b, Spot spot) {
        int x1 = spot.x();
        int y = spot.y();
        int z = spot.z();

        int x;
        int length;
        for(x = -2; x <= 2; ++x) {
            for(length = -2; length <= 2; ++length) {
                b.set(x1 + x, y, z + length, "cobblestone");
                boolean ok = Math.abs(x) == 2 || Math.abs(length) == 2;

                for(int k = 1; k <= 14; ++k) {
                    if (ok) {
                        b.set(x1 + x, y + k, z + length, b.pick("cobblestone", "cobblestone", "mossy_cobblestone", "stone_bricks"));
                    } else {
                        b.set(x1 + x, y + k, z + length, "air");
                    }
                }

                b.set(x1 + x, y + 15, z + length, "dark_oak_planks");
            }
        }

        for(x = -3; x <= 3; ++x) {
            for(length = -3; length <= 3; ++length) {
                if (Math.abs(x) == 3 || Math.abs(length) == 3) {
                    b.set(x1 + x, y + 15, z + length, "dark_oak_slab[type=bottom]");
                }
            }
        }

        b.air(x1 + 2, y + 1, z, x1 + 2, y + 2, z);
        b.fill(x1, y + 9, z, x1, y + 14, z, "iron_chain[axis=y]");
        b.set(x1, y + 16, z, "redstone_lamp[lit=true]");
        int[][] ints = new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
        length = ints.length;

        int n;
        for(n = 0; n < length; ++n) {
            int[] c = ints[n];
            b.set(x1 + c[0], y + 16, z + c[1], "dark_oak_fence");
        }

        b.fill(x1 - 1, y + 17, z - 1, x1 + 1, y + 17, z + 1, "dark_oak_slab[type=bottom]");
        x = x1 + 3;
        length = y + 11;
        b.set(x, length, z, "oak_log[axis=x]");

        for(n = 1; n <= 6; ++n) {
            b.set(x, length + n, z, "stripped_spruce_log[axis=y]");
            b.set(x, length + n, z + 1, "white_wool");
            b.set(x, length - n, z, "stripped_spruce_log[axis=y]");
            b.set(x, length - n, z - 1, "white_wool");
            b.set(x, length, z + n, "stripped_spruce_log[axis=z]");
            b.set(x, length - 1, z + n, "white_wool");
            b.set(x, length, z - n, "stripped_spruce_log[axis=z]");
            b.set(x, length + 1, z - n, "white_wool");
        }

    }

    private static void waterTower(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        int[][] ints = new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        int length = ints.length;

        for(int i = 0; i < length; ++i) {
            int[] c = ints[i];
            b.fill(x + c[0], y + 1, z + c[1], x + c[0], y + 10, z + c[1], "spruce_log");
        }

        int n;
        for(n = -1; n <= 1; ++n) {
            b.set(x + n, y + 6, z - 2, "spruce_fence[east=true,west=true]");
            b.set(x + n, y + 6, z + 2, "spruce_fence[east=true,west=true]");
            b.set(x - 2, y + 6, z + n, "spruce_fence[north=true,south=true]");
            b.set(x + 2, y + 6, z + n, "spruce_fence[north=true,south=true]");
        }

        b.fill(x - 3, y + 11, z - 3, x + 3, y + 11, z + 3, "spruce_planks");

        for(n = -3; n <= 3; ++n) {
            for(length = -3; length <= 3; ++length) {
                double distance = Math.hypot((double)n, (double)length);
                if (!(distance > 3.3)) {
                    if (distance > 2.3) {
                        for(int k = 12; k <= 15; ++k) {
                            b.set(x + n, y + k, z + length, k == 13 ? "dark_oak_planks" : "spruce_planks");
                        }
                    }

                    b.set(x + n, y + 16, z + length, "spruce_slab[type=bottom]");
                }
            }
        }

    }

    private static void cropCircle(Builder b, Spot spot) {
        int pad = CornfieldLayout.place("circulo").pad();

        for(int i = -pad; i <= pad; ++i) {
            for(int j = -pad; j <= pad; ++j) {
                double distance = Math.hypot((double)i, (double)j);
                if (!(distance > pad + 0.5)) {
                    int x = spot.x() + i;
                    int z = spot.z() + j;
                    boolean ok = Math.abs(i) <= 1 || Math.abs(j) <= 1;
                    b.set(x, spot.y(), z, distance <= 2.5 ? "soul_soil" : "coarse_dirt");
                    if ((distance > 2.5 && distance <= 3.5 || distance > 5.5 && distance <= 6.5) && !ok) {
                        b.set(x, spot.y() + 1, z, "bamboo_block[axis=y]");
                        b.set(x, spot.y() + 2, z, "bamboo_block[axis=y]");
                        b.set(x, spot.y() + 3, z, "bamboo[age=1,leaves=large,stage=0]");
                    } else if (distance > 3.5 && distance <= 5.5) {
                        b.set(x, spot.y(), z, "stripped_bamboo_block[axis=x]");
                    }
                }
            }
        }

        b.fill(spot.x(), spot.y() + 1, spot.z(), spot.x(), spot.y() + 3, spot.z(), "polished_blackstone");
        b.set(spot.x(), spot.y() + 4, spot.z(), "polished_blackstone_wall");
    }

    private static void combine(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();
        b.fill(x - 2, y + 1, z - 1, x + 2, y + 3, z + 1, "yellow_concrete");
        b.fill(x - 1, y + 4, z - 1, x, y + 4, z + 1, "black_stained_glass");
        b.fill(x - 1, y + 5, z - 1, x, y + 5, z + 1, "yellow_concrete");

        for(int i = -3; i <= 3; ++i) {
            b.set(x - 3, y + 1, z + i, "iron_bars[north=true,south=true]");
            b.set(x - 4, y + 2, z + i, "stripped_oak_log[axis=z]");
        }

        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            b.set(x + c[0], y + 1, z + c[1], "coal_block");
        }

        b.set(x + 2, y + 4, z, "iron_bars");
    }

    private static void pumpkins(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();

        for(int i = -5; i <= 5; ++i) {
            for(int j = -2; j <= 5; ++j) {
                if (!(Math.hypot((double)i, (double)j) > 5.8)) {
                    b.set(x + i, y, z + j, b.pick("coarse_dirt", "rooted_dirt", "dirt"));
                    if (Math.floorMod(j, 2) == 0 && (Math.abs(i) != 4 || j != 0) && (i != 4 || j != 2) && b.chance(0.55)) {
                        b.set(x + i, y + 1, z + j, b.pick("pumpkin", "pumpkin", "carved_pumpkin[facing=south]", "carved_pumpkin[facing=east]", "jack_o_lantern[facing=south]"));
                    }
                }
            }
        }

        b.fill(x - 2, y + 1, z - 6, x + 2, y + 2, z - 6, "spruce_planks");
        b.fill(x - 2, y + 3, z - 6, x + 2, y + 3, z - 6, "spruce_slab[type=bottom]");
        scarecrow(b, x + 4, y, z + 1, false);
    }

    private static void coop(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();

        for(int i = -2; i <= 2; ++i) {
            for(int j = -2; j <= 2; ++j) {
                boolean ok = Math.abs(i) == 2 || Math.abs(j) == 2;
                b.set(x + i, y, z + j, ok ? "oak_planks" : "hay_block[axis=y]");

                for(int k = 1; k <= 3; ++k) {
                    b.set(x + i, y + k, z + j, ok ? "oak_planks" : "air");
                }
            }
        }

        b.fill(x - 3, y + 4, z - 3, x + 3, y + 4, z + 3, "oak_slab[type=bottom]");
        b.air(x, y + 1, z + 2, x, y + 2, z + 2);
        b.set(x - 2, y + 2, z, "glass_pane[north=true,south=true]");
        b.set(x - 1, y + 1, z - 1, "composter");
        b.set(x + 1, y + 1, z - 1, "composter");
    }

    private static void well(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();

        for(int i = -1; i <= 1; ++i) {
            for(int j = -1; j <= 1; ++j) {
                if (i == 0 && j == 0) {
                    b.set(x, y, z, "water");
                    b.set(x, y - 1, z, "water");
                } else {
                    b.set(x + i, y + 1, z + j, "cobblestone");
                }
            }
        }

        b.fill(x - 2, y + 1, z, x - 2, y + 3, z, "spruce_log");
        b.fill(x + 2, y + 1, z, x + 2, y + 3, z, "spruce_log");
        b.fill(x - 2, y + 4, z - 1, x + 2, y + 4, z + 1, "spruce_slab[type=bottom]");
        b.set(x, y + 3, z, "iron_chain[axis=y]");
    }

    private static void bridge(Builder b, Spot spot) {
        for (int[] c : new int[][]{{-2, 48}, {2, 48}, {-2, 52}, {2, 52}}) {
            b.fill(c[0], spot.y() + 1, c[1], c[0], spot.y() + 2, c[1], "spruce_log");
            b.set(c[0], spot.y() + 3, c[1], "lantern[hanging=false]");
        }

    }

    private static void outhouse(Builder b, Spot spot) {
        int x = spot.x();
        int y = spot.y();
        int z = spot.z();

        for(int i = -1; i <= 1; ++i) {
            for(int j = -1; j <= 1; ++j) {
                b.set(x + i, y, z + j, "spruce_planks");
                boolean ok = i != 0 || j != 0;

                for(int k = 1; k <= 3; ++k) {
                    b.set(x + i, y + k, z + j, ok ? "spruce_planks" : "air");
                }
            }
        }

        b.fill(x - 2, y + 4, z - 2, x + 2, y + 4, z + 2, "spruce_slab[type=bottom]");
        b.door(x, y + 1, z + 1, "spruce_door", "south");
    }

    private static void scarecrow(Builder b, int x, int y, int z, boolean lit) {
        int y2 = lit ? 3 : 1;
        b.fill(x, y + 1, z, x, y + y2, z, "oak_fence");
        b.set(x, y + y2 + 1, z, "hay_block[axis=y]");
        b.set(x - 1, y + y2 + 1, z, "oak_fence[east=true,west=true]");
        b.set(x + 1, y + y2 + 1, z, "oak_fence[east=true,west=true]");
        b.set(x, y + y2 + 2, z, "carved_pumpkin[facing=south]");
        if (lit) {
            b.set(x, y + y2 + 3, z, "lantern[hanging=false]");
        }

    }

    private static void pole(Builder b, int x, int y, int z) {
        b.fill(x, y + 1, z, x, y + 6, z, "spruce_log");
        b.set(x - 1, y + 6, z, "spruce_fence[east=true,west=true]");
        b.set(x + 1, y + 6, z, "spruce_fence[east=true,west=true]");
        b.set(x, y + 7, z, "redstone_lamp[lit=true]");
        b.set(x, y + 8, z, "spruce_slab[type=bottom]");
    }

    private static void porch(Builder b, int y1) {
        b.fill(20, y1, -56, 36, y1, -54, "spruce_planks");
        for (int x1 : new int[]{20, 24, 32, 36}) {
            b.fill(x1, y1 + 1, -54, x1, y1 + 3, -54, "dark_oak_log[axis=y]");
        }

        for(int x = 21; x <= 35; ++x) {
            if (x != 24 && x != 32 && (x < 27 || x > 29)) {
                b.set(x, y1 + 1, -54, "oak_fence[east=true,west=true]");
            }
        }

        b.fill(19, y1 + 4, -56, 37, y1 + 4, -53, "spruce_slab[type=bottom]");
        b.set(26, y1 + 3, -55, "lantern[hanging=true]");
        b.set(34, y1 + 1, -56, "spruce_stairs[facing=south,half=bottom,shape=straight]");
    }

    private static void houseRoof(Builder b, int y1) {
        for(int i = 0; i <= 5; ++i) {
            int z = -68 + i;
            int n = -56 - i;
            int y = y1 + 8 + i;

            int x;
            for(x = 19; x <= 37; ++x) {
                b.set(x, y, z, "spruce_stairs[facing=south,half=bottom,shape=straight]");
                b.set(x, y, n, "spruce_stairs[facing=north,half=bottom,shape=straight]");
            }

            if (i > 0) {
                for(x = z + 1; x <= n - 1; ++x) {
                    b.set(20, y, x, "spruce_planks");
                    b.set(36, y, x, "spruce_planks");
                }
            }
        }

        b.fill(19, y1 + 14, -62, 37, y1 + 14, -62, "spruce_slab[type=bottom]");
        b.fill(30, y1 + 9, -60, 30, y1 + 13, -60, "bricks");
    }

    private static void barnRoof(Builder b, int y1) {
        for(int i = 0; i <= 7; ++i) {
            int x = -34 + i;
            int n = -18 - i;
            int y = y1 + 10 + i;

            int z;
            for(z = -70; z <= -50; ++z) {
                b.set(x, y, z, "dark_oak_stairs[facing=east,half=bottom,shape=straight]");
                b.set(n, y, z, "dark_oak_stairs[facing=west,half=bottom,shape=straight]");
            }

            if (i > 0) {
                for(z = x + 1; z <= n - 1; ++z) {
                    b.set(z, y, -69, "red_terracotta");
                    b.set(z, y, -51, "red_terracotta");
                }
            }
        }

        b.fill(-26, y1 + 18, -70, -26, y1 + 18, -50, "dark_oak_slab[type=bottom]");
        b.set(-26, y1 + 13, -51, "white_terracotta");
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
