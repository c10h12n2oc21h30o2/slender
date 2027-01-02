package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Builder;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * El pueblo de la laguna, hundido en la pista roja: se ve desde las plantas altas del A en la última fase. Doce casas apagadas bajo
 * el agua y una iglesia que asoma con su campana. Se pone antes de echar el agua; las plantas, después.
 */
final class SunkenVillage {
    private static final int GROUND = InstitutoLayout.GROUND;
    /** La pista, por dentro de sus rayas. */
    private static final int X1 = 128;
    private static final int X2 = 155;
    private static final int Z1 = 200;
    private static final int Z2 = 256;
    /** La calle que baja por el medio, y la plaza de la iglesia. */
    private static final int STREET = 142;
    private static final int SQUARE = 230;
    /** Las casas: x, z del medio y de qué es el tejado. Una por página en la partida más larga. */
    static final List<int[]> HOUSES = List.of(new int[]{131, 203, 0}, new int[]{137, 207, 1}, new int[]{131, 212, 2}, new int[]{137, 217, 0}, new int[]{147, 204, 2},
            new int[]{153, 210, 0}, new int[]{148, 218, 1}, new int[]{131, 241, 1}, new int[]{137, 246, 0}, new int[]{131, 251, 2}, new int[]{147, 243, 0}, new int[]{152, 250, 1});
    static final BlockPos BELL = new BlockPos(STREET, GROUND + 12, SQUARE);
    private static final String[] ROOFS = {"brick", "deepslate_tile", "mud_brick"};
    private static final String[] RIDGES = {"bricks", "deepslate_tiles", "mud_bricks"};
    private static final String[] STONE = {"stone_bricks", "mossy_stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "mossy_cobblestone"};
    private static final int[][] LAMPPOSTS = {{140, 202}, {144, 208}, {140, 212}, {144, 223}, {140, 238}, {144, 247}, {140, 253}};
    private static final int[][] TREES = {{133, 223}, {152, 237}, {154, 203}};

    private SunkenVillage() {
    }

    /** Las ventanas de una casa: dos a cada lado y una en cada hastial. */
    static List<BlockPos> lamps(int house) {
        int[] h = HOUSES.get(house);
        List<BlockPos> out = new ArrayList<>();
        for (int side : new int[]{-1, 1}) {
            out.add(new BlockPos(h[0] + 2 * side, GROUND + 2, h[1] - 1));
            out.add(new BlockPos(h[0] + 2 * side, GROUND + 2, h[1] + 1));
            out.add(new BlockPos(h[0], GROUND + 3, h[1] + 2 * side));
        }
        return out;
    }

    /** Las claraboyas: dos en cada vertiente, a ras del agua y mirando al cielo. Son las que se ven desde las plantas altas. */
    static List<BlockPos> skylights(int house) {
        int[] h = HOUSES.get(house);
        List<BlockPos> out = new ArrayList<>();
        for (int side : new int[]{-1, 1}) {
            out.add(new BlockPos(h[0] + side, GROUND + 4, h[1] - 1));
            out.add(new BlockPos(h[0] + side, GROUND + 4, h[1] + 1));
        }
        return out;
    }

    /** La lumbre de la chimenea, fuera del agua: al encenderse echa humo. */
    static BlockPos chimney(int house) {
        int[] h = HOUSES.get(house);
        return new BlockPos(h[0], GROUND + 6, h[1] + 1);
    }

    static void build(Builder b) {
        Random r = new Random(1958);
        for (int x = X1; x <= X2; x++) {
            for (int z = Z1; z <= Z2; z++) {
                b.set(x, GROUND, z, street(x, z) ? pick(r, "cobblestone", "mossy_cobblestone", "gravel") : pick(r, "mud", "mud", "packed_mud", "coarse_dirt", "clay", "moss_block"));
            }
        }
        for (int i = 0; i < HOUSES.size(); i++) {
            house(b, r, HOUSES.get(i));
            lamps(i).forEach(p -> b.set(p.x(), p.y(), p.z(), "redstone_lamp[lit=false]"));
            skylights(i).forEach(p -> b.set(p.x(), p.y(), p.z(), "redstone_lamp[lit=false]"));
            BlockPos fire = chimney(i);
            b.set(fire.x(), fire.y(), fire.z(), "campfire[facing=west,lit=false,signal_fire=false,waterlogged=false]");
        }
        church(b, r);
        for (int[] c : LAMPPOSTS) {
            b.fill(c[0], GROUND + 1, c[1], c[0], GROUND + 2, c[1], "spruce_fence");
            b.set(c[0], GROUND + 3, c[1], "lantern[hanging=false]");
        }
        // los árboles, secos: asoman por encima del agua
        for (int[] c : TREES) {
            b.fill(c[0], GROUND + 1, c[1], c[0], GROUND + 8, c[1], "stripped_dark_oak_wood[axis=y]");
            b.fill(c[0] - 2, GROUND + 6, c[1], c[0] - 1, GROUND + 6, c[1], "stripped_dark_oak_wood[axis=x]");
            b.fill(c[0], GROUND + 7, c[1] + 1, c[0], GROUND + 7, c[1] + 2, "stripped_dark_oak_wood[axis=z]");
        }
        boat(b);
    }

    private static boolean street(int x, int z) {
        return Math.abs(x - STREET) <= 1 || Math.abs(z - SQUARE) <= 4 && x >= 135;
    }

    private static String pick(Random r, String... options) {
        return options[r.nextInt(options.length)];
    }

    /** Cinco por cinco, maciza: solo se ve por fuera. El caballete queda a ras del agua, y la chimenea, al aire. */
    private static void house(Builder b, Random r, int[] h) {
        String roof = ROOFS[h[2]];
        for (int dx = -2; dx <= 2; dx++) {
            String slope = roof + "_stairs[facing=" + (dx < 0 ? "east" : "west") + ",half=bottom,shape=straight]";
            for (int dz = -2; dz <= 2; dz++) {
                int x = h[0] + dx;
                int z = h[1] + dz;
                b.set(x, GROUND + 1, z, pick(r, "cobblestone", "mossy_cobblestone"));
                b.set(x, GROUND + 2, z, "calcite");
                b.set(x, GROUND + 3, z, Math.abs(dx) == 2 ? slope : "calcite");
                if (Math.abs(dx) < 2) {
                    b.set(x, GROUND + 4, z, dx == 0 ? RIDGES[h[2]] : slope);
                }
            }
        }
        b.set(h[0], GROUND + 1, h[1] + 2, "dark_oak_planks");
        b.set(h[0], GROUND + 2, h[1] + 2, "dark_oak_planks");
        b.set(h[0], GROUND + 5, h[1] + 1, "bricks");
    }

    /** La torre, a la altura de las ventanas de la 2.ª, y detrás la nave, como un barco boca abajo. */
    private static void church(Builder b, Random r) {
        for (int x = 145; x <= 155; x++) {
            for (int dz = -3; dz <= 3; dz++) {
                int z = SQUARE + dz;
                int top = GROUND + 7 - Math.abs(dz);
                for (int y = GROUND + 1; y < top; y++) {
                    b.set(x, y, z, pick(r, STONE));
                }
                b.set(x, top, z, dz == 0 ? "deepslate_tiles" : "deepslate_tile_stairs[facing=" + (dz < 0 ? "south" : "north") + ",half=bottom,shape=straight]");
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int x = STREET + dx;
                int z = SQUARE + dz;
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                for (int y = GROUND + 1; y <= GROUND + 13; y++) {
                    if (y <= GROUND + 9 || corner || y == GROUND + 13) {
                        b.set(x, y, z, pick(r, STONE));
                    }
                }
                if (Math.max(Math.abs(dx), Math.abs(dz)) <= 1) {
                    b.set(x, GROUND + 14, z, "deepslate_tiles");
                }
            }
        }
        b.set(STREET, GROUND + 15, SQUARE, "deepslate_tiles");
        b.set(STREET, GROUND + 16, SQUARE, "waxed_oxidized_lightning_rod[facing=up]");
        b.set(BELL.x(), BELL.y(), BELL.z(), "bell[attachment=ceiling,facing=west]");
        b.set(STREET + 1, GROUND + 10, SQUARE + 1, "lantern[hanging=false]");
        // la puerta, y el ojo de la torre
        b.fill(STREET - 2, GROUND + 1, SQUARE, STREET - 2, GROUND + 3, SQUARE, "dark_oak_planks");
        b.set(STREET - 2, GROUND + 7, SQUARE, "black_concrete");
    }

    /** La barca de siete plazas del taller 1: cuando subió el agua, cupo por la puerta. */
    private static void boat(Builder b) {
        int y = GROUND + 5;
        b.fill(130, y, 229, 136, y, 231, "spruce_slab[type=bottom]");
        for (int x = 130; x <= 136; x++) {
            b.set(x, y + 1, 228, "spruce_trapdoor[facing=south,half=bottom,open=true]");
            b.set(x, y, 228, "spruce_trapdoor[facing=south,half=bottom,open=true]");
            b.set(x, y, 232, "spruce_trapdoor[facing=north,half=bottom,open=true]");
        }
        b.set(129, y, 230, "spruce_stairs[facing=west,half=top,shape=straight]");
        b.set(137, y, 230, "spruce_stairs[facing=east,half=top,shape=straight]");
        b.set(129, y + 1, 230, "lantern[hanging=false]");
    }

    /** Hierbas del fondo, cuando ya hay agua. */
    static void plants(Builder b) {
        Random r = new Random(1971);
        for (int x = X1; x <= X2; x++) {
            for (int z = Z1; z <= Z2; z++) {
                if (r.nextInt(7) > 0 || !open(x, z)) {
                    continue;
                }
                if (r.nextInt(3) == 0) {
                    b.fill(x, GROUND + 1, z, x, GROUND + 2, z, "kelp_plant");
                    b.set(x, GROUND + 3, z, "kelp");
                } else {
                    b.set(x, GROUND + 1, z, "seagrass");
                }
            }
        }
    }

    private static boolean open(int x, int z) {
        for (int[] h : HOUSES) {
            if (Math.abs(x - h[0]) <= 2 && Math.abs(z - h[1]) <= 2) {
                return false;
            }
        }
        for (int[][] all : List.of(LAMPPOSTS, TREES)) {
            for (int[] c : all) {
                if (x == c[0] && z == c[1]) {
                    return false;
                }
            }
        }
        return !street(x, z);
    }
}
