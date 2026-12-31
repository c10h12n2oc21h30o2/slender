package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Builder;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

final class InstitutoPlaces {
    private InstitutoPlaces() {
    }

    static void outside(Builder b, List<int[]> ints) {
        fence(b);
        exitRoad(b);
        beacon(b);
        for (int[] a : ints) {
            lamp(b, a[0], a[1]);
        }

        busStop(b);
        car(b);
        hoop(b, 142, 198, 199);
        hoop(b, 142, 258, 257);
    }

    private static void fence(Builder b) {
        int x;
        for(x = 1; x <= 300; ++x) {
            post(b, x, 1, "spruce_fence[east=true,west=true]");
            if (x < 4 || x > 35) {
                post(b, x, 432, "spruce_fence[east=true,west=true]");
            }
        }

        for(x = 1; x <= 432; ++x) {
            post(b, 1, x, "spruce_fence[north=true,south=true]");
            post(b, 300, x, "spruce_fence[north=true,south=true]");
        }

    }

    private static void post(Builder b, int x, int z, String block) {
        b.set(x, 2, z, block);
        b.set(x, 3, z, block);

        for(int y = 4; y <= 17; ++y) {
            b.set(x, y, z, Material.BARRIER);
        }

    }

    static List<BlockPos> gate(Builder b) {
        ArrayList<BlockPos> out = new ArrayList<>();

        for(int x = 4; x <= 35; ++x) {
            int y;
            for(y = 2; y <= 4; ++y) {
                b.set(x, y, 432, "red_concrete");
                out.add(b.abs(x, y, 432));
            }

            for(y = 5; y <= 17; ++y) {
                b.set(x, y, 432, Material.BARRIER);
            }
        }

        return out;
    }

    private static void exitRoad(Builder b) {
        int z;
        int x;
        for(z = 433; z <= InstitutoLayout.EXIT[3] + 1; ++z) {
            for(x = 4; x <= 35; ++x) {
                b.set(x, 0, z, "dirt");
                b.set(x, 1, z, (String)(x == 12 && z % 6 < 3 ? "yellow_concrete" : (x >= 20 ? "smooth_stone" : "gray_concrete")));

                for(int y = 2; y <= 5; ++y) {
                    b.set(x, y, z, Material.AIR);
                }
            }

            for(x = 2; x <= 15; ++x) {
                b.set(3, x, z, Material.BARRIER);
                b.set(36, x, z, Material.BARRIER);
            }
        }

        for(z = 3; z <= 36; ++z) {
            for(x = 2; x <= 15; ++x) {
                b.set(z, x, InstitutoLayout.EXIT[3] + 2, Material.BARRIER);
            }
        }

        b.fill(20, 2, InstitutoLayout.EXIT[3] + 1, 20, 3, InstitutoLayout.EXIT[3] + 1, "spruce_fence");
        b.set(20, 4, InstitutoLayout.EXIT[3] + 1, "lantern[hanging=false]");
    }

    private static void beacon(Builder b) {
        b.fill(InstitutoLayout.BEACON[0], InstitutoLayout.BEACON[1] - 6, InstitutoLayout.BEACON[2], InstitutoLayout.BEACON[0], InstitutoLayout.BEACON[1] - 1, InstitutoLayout.BEACON[2], "iron_bars");
        b.set(InstitutoLayout.BEACON[0], InstitutoLayout.BEACON[1], InstitutoLayout.BEACON[2], "redstone_lamp[lit=true]");
        b.set(InstitutoLayout.BEACON[0], InstitutoLayout.BEACON[1] + 1, InstitutoLayout.BEACON[2], "lightning_rod[facing=up]");
    }

    private static void lamp(Builder b, int x, int z) {
        b.fill(x, 2, z, x, 6, z, "iron_bars");
        b.set(x, 7, z, "redstone_lamp[lit=true]");
        b.set(x, 8, z, "smooth_stone_slab[type=bottom]");
    }

    private static void busStop(Builder b) {
        b.fill(33, 2, 142, 33, 4, 149, "light_gray_concrete");

        for(int x = 31; x <= 32; ++x) {
            for(int y = 2; y <= 4; ++y) {
                b.set(x, y, 142, "light_blue_stained_glass");
                b.set(x, y, 149, "light_blue_stained_glass");
            }
        }

        b.fill(30, 5, 141, 34, 5, 150, "smooth_stone_slab[type=bottom]");
        b.fill(32, 2, 143, 32, 2, 144, "spruce_slab[type=bottom]");
    }

    private static void car(Builder b) {
        b.fill(38, 2, 47, 42, 2, 49, "red_concrete");
        for (int[] c : new int[][]{{38, 47}, {42, 47}, {38, 49}, {42, 49}}) {
            b.set(c[0], 2, c[1], "coal_block");
        }

        b.fill(39, 3, 47, 41, 3, 49, "black_stained_glass");
        b.fill(38, 3, 47, 38, 3, 49, "red_concrete");
        b.fill(42, 3, 47, 42, 3, 49, "red_concrete");
        b.fill(39, 4, 47, 41, 4, 49, "red_concrete");
    }

    private static void hoop(Builder b, int x1, int z1, int z2) {
        b.fill(x1, 2, z1, x1, 6, z1, "light_gray_concrete");
        b.fill(x1 - 1, 6, z2, x1 + 1, 7, z2, "white_concrete");
        b.set(x1, 5, z2 + (z2 > z1 ? 1 : -1), "iron_trapdoor[facing=north,half=top,open=false]");
    }
}
