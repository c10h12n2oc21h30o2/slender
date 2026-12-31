package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * El polideportivo (1.22): la pista se ha hundido y debajo está el pueblo de la laguna, con su campanario y la quinta
 * campana. En la grada, los de abajo esperan a que empiece. Como en RoomsA0, coordenadas del plano. Puro.
 */
final class RoomsP0 {
    private static final String TILE = "dark_prismarine";
    private static final String CEILING = "smooth_quartz_slab";
    private static final String WATER = "water[level=0]";
    private static final String BEAM = "stripped_spruce_log[axis=x]";
    private static final String LINE = "birch_planks";
    /** La pista, por dentro de sus muros. */
    private static final int WEST_END = 197;
    private static final int EAST_END = 228;
    private static final int NORTH_END = 217;
    private static final int SOUTH_END = 251;
    /** El campanario. */
    private static final int CX = 212;
    private static final int CZ = 237;
    /** El fondo de la laguna, seis bloques por debajo del parqué. */
    private static final int BOTTOM = -5;
    /** Las casas del pueblo, por el medio. La última es la tuya. */
    private static final int[][] HOUSES = {{210, 229}, {215, 229}, {208, 233}, {217, 233}, {217, 239}, {210, 243}, {215, 243}};

    private RoomsP0() {
    }

    static void furnish(Interior in) {
        in.walls(TILE);
        vault(in);
        court(in);
        lagoon(in);
        village(in);
        belfry(in);
        stand(in);
        scoreboard(in);
        goals(in);
        equipment(in);
        home(in);
        showers(in);
    }

    // ------------------------------------------------------------------ la pista

    /**
     * Hasta qué altura está hueca la bóveda en esa casilla. La cubierta sube por anillos, uno de bloque entero o de losa cada
     * dos casillas: se vacía lo de dentro y se deja la última capa.
     */
    static int vault(int x, int z) {
        int far = Math.min(Math.min(x - 196, 229 - x), Math.min(z - 216, 265 - z));
        int top = 6 + (far + 3) / 4;
        return ((far - 1) % 4 < 2 ? top - 1 : top) - 2;
    }

    private static void vault(Interior in) {
        for (int x = WEST_END; x <= EAST_END; x++) {
            for (int z = NORTH_END; z <= SOUTH_END; z++) {
                int high = vault(x, z);
                for (int h = 5; h <= high; h++) {
                    in.beyond(x, h, z, "air");
                }
                in.beyond(x, high + 1, z, "light_gray_concrete");
            }
        }
        // las cerchas siguen la curva, y de ellas cuelgan las lámparas
        for (int z : new int[]{222, 228, 234, 240, 246}) {
            for (int x = WEST_END; x <= EAST_END; x++) {
                int high = vault(x, z);
                if (high >= 5) {
                    in.beyond(x, high, z, BEAM);
                }
                for (int h = 5; h < high && in.at(x, z) == 'L'; h++) {
                    in.beyond(x, h, z, "iron_chain[axis=y]");
                }
            }
        }
    }

    private static void court(Interior in) {
        in.ground(WEST_END, NORTH_END, EAST_END, SOUTH_END, "spruce_planks");
        in.ground(202, 218, 226, 218, LINE);
        in.ground(202, 250, 226, 250, LINE);
        in.ground(202, 218, 202, 250, LINE);
        in.ground(226, 218, 226, 250, LINE);
        in.ground(202, 234, 226, 234, LINE);
        for (int z : new int[]{223, 245}) {
            in.ground(207, z, 217, z, LINE);
            in.ground(207, Math.min(z, z < 234 ? 218 : 250), 207, Math.max(z, z < 234 ? 218 : 250), LINE);
            in.ground(217, Math.min(z, z < 234 ? 218 : 250), 217, Math.max(z, z < 234 ? 218 : 250), LINE);
        }
        in.sign(202, 2, 217, SOUTH, "birch", "PISTA CERRADA", "por humedades.", "Disculpen las", "molestias.");
        in.sign(208, 2, 217, SOUTH, "pale_oak", "Cuando se hundió", "la pista, nadie", "oyó maderas. Oyó", "la campana.");
    }

    /** De 0 a 1, dentro de la laguna; más de 1, el parqué que queda. La orilla va a mordiscos. */
    private static double shore(int x, int z) {
        double bite = Math.floorMod(x * 31 + z * 17, 7) * 0.02;
        return Math.hypot((x - 213) / 7.8, (z - 236) / 10.8) + bite;
    }

    private static boolean gangway(int x, int z) {
        return z == CZ && x < CX - 2;
    }

    /** ¿Llega el agua hasta el fondo? En la misma orilla, solo si hay una casa debajo. */
    private static boolean deep(int x, int z) {
        for (int[] c : HOUSES) {
            if (Math.abs(x - c[0]) <= 1 && Math.abs(z - c[1]) <= 1) {
                return true;
            }
        }
        return shore(x, z) <= 0.92;
    }

    private static void lagoon(Interior in) {
        Set<BlockPos> water = new LinkedHashSet<>();
        for (int x = 204; x <= 222; x++) {
            for (int z = 224; z <= 248; z++) {
                if (shore(x, z) <= 1 && in.free(x, z)) {
                    in.ground(x, z, x, z, gangway(x, z) ? "spruce_slab[type=top,waterlogged=true]" : WATER);
                    water.add(new BlockPos(x, -1, z));
                }
                for (int h = -1; h > BOTTOM && deep(x, z); h--) {
                    water.add(new BlockPos(x, h, z));
                }
            }
        }
        // primero el vaso y luego el agua: por debajo de la calle no hay tierra que la sujete
        for (BlockPos p : water) {
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                BlockPos side = p.offset(d[0], d[1], d[2]);
                if (!water.contains(side)) {
                    in.beyond(side.x(), side.y(), side.z(), p.y() == BOTTOM + 1 && side.y() == BOTTOM ? in.pick("gravel", "gravel", "clay") : in.pick("mud", "packed_mud", "coarse_dirt"));
                }
            }
        }
        for (BlockPos p : water) {
            in.beyond(p.x(), p.y(), p.z(), WATER);
        }
        // el parqué levantado de la orilla
        for (int x = 205; x <= 221; x++) {
            for (int z = 224; z <= 248; z++) {
                double r = shore(x, z);
                if (r <= 1 || r > 1.22 || !in.free(x, z) || z >= CZ - 1 && z <= CZ + 1) {
                    continue;
                }
                if (in.chance(0.35)) {
                    in.ground(x, z, x, z, "mud", "packed_mud");
                }
                if (in.chance(0.16)) {
                    in.put(x, 1, z, in.chance(0.5) ? "spruce_slab[type=bottom]" : "spruce_trapdoor[facing=" + in.anySide().key() + ",half=bottom,open=true]");
                }
            }
        }
        for (int[] c : new int[][]{{209, 226}, {217, 229}, {207, 241}, {218, 241}, {219, 234}, {212, 245}, {215, 231}}) {
            in.put(c[0], 1, c[1], "lily_pad");
        }
        in.fill(213, 1, 223, 213, 2, 223, "spruce_fence");
        in.sign(213, 2, 222, NORTH, "pale_oak", "Seis casas con", "luz. La séptima", "te la están", "preparando.");
        in.footprints(204, 250, 204, 241);
    }

    /** El pueblo, visto desde arriba a través del agua. Las luces son de verdad: se apagan cuando viene él. */
    private static void village(Interior in) {
        for (int i = 0; i < HOUSES.length; i++) {
            int x = HOUSES[i][0];
            int z = HOUSES[i][1];
            String window = i == HOUSES.length - 1 ? "black_concrete" : "redstone_lamp[lit=true]";
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    in.beyond(x + dx, BOTTOM + 1, z + dz, in.pick("cobblestone", "mossy_cobblestone"));
                    in.beyond(x + dx, BOTTOM + 2, z + dz, "calcite");
                    in.beyond(x + dx, BOTTOM + 3, z + dz, (dx == 0) != (dz == 0) ? window : "calcite");
                    in.beyond(x + dx, BOTTOM + 4, z + dz, dx == 0 ? "bricks"
                            : "brick_stairs[facing=" + (dx < 0 ? "east" : "west") + ",half=bottom,shape=straight,waterlogged=true]");
                }
            }
            // la chimenea, a ras del agua
            in.ground(x, z, x, z, i == HOUSES.length - 1 ? "brick_wall[up=true,waterlogged=true]" : "lantern[hanging=false,waterlogged=true]");
        }
        for (int[] c : new int[][]{{212, 231}, {213, 242}, {209, 240}, {215, 236}, {209, 236}}) {
            in.beyond(c[0], BOTTOM + 1, c[1], "lantern[hanging=false,waterlogged=true]");
        }
    }

    private static void belfry(Interior in) {
        String[] stone = {"stone_bricks", "mossy_stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "mossy_cobblestone"};
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int x = CX + dx;
                int z = CZ + dz;
                int far = Math.max(Math.abs(dx), Math.abs(dz));
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                for (int h = BOTTOM; h < 0; h++) {
                    in.beyond(x, h, z, in.pick(stone));
                }
                in.ground(x, z, x, z, far < 2 ? new String[]{"mud", "packed_mud"} : stone);
                if (corner) {
                    for (int h = 1; h <= 3; h++) {
                        in.put(x, h, z, in.pick(stone));
                    }
                } else if (far == 2 && dx + dz != 0 && Math.min(Math.abs(dx), Math.abs(dz)) == 1) {
                    // los hombros de los arcos
                    in.stairs(x, 3, z, Math.abs(dx) == 2 ? dz < 0 ? NORTH : SOUTH : dx < 0 ? WEST : EAST, "stone_brick", true);
                }
                if (far == 2 && !corner && dx != -2) {
                    in.put(x, 1, z, "mossy_stone_brick_slab[type=bottom]");
                }
                in.put(x, 4, z, far == 2 ? in.pick(stone) : dz == 0 ? "stripped_dark_oak_log[axis=x]" : "air");
                in.beyond(x, 5, z, far == 2 ? hip(dx, dz) : "deepslate_tiles");
                if (far <= 1) {
                    in.beyond(x, 6, z, far == 1 ? hip(dx, dz) : "deepslate_tiles");
                }
            }
        }
        in.beyond(CX, 7, CZ, "cracked_deepslate_tiles");
        in.beyond(CX, 8, CZ, "waxed_oxidized_lightning_rod[facing=up]");
        in.put(CX, 3, CZ, "bell[attachment=ceiling,facing=west]");
        in.put(CX + 1, 1, CZ + 1, "lantern[hanging=false]");
        in.put(CX + 1, 1, CZ - 1, "moss_carpet");
        in.sign(CX - 3, 2, CZ - 2, WEST, "dark_oak", "CAMPANARIO DE", "ANTIOQUÍA", "Cota: 14 m bajo", "el gimnasio");
        in.sign(CX - 3, 2, CZ + 2, WEST, "pale_oak", "Ya no hace falta", "tocarla. Saben", "que has venido.", "");
    }

    /** Un faldón de tejado a cuatro aguas; dx y dz dicen en qué lado cae. */
    private static String hip(int dx, int dz) {
        boolean corner = Math.abs(dx) == Math.abs(dz);
        String facing = corner || Math.abs(dz) > Math.abs(dx) ? dz < 0 ? "south" : "north" : dx < 0 ? "east" : "west";
        String shape = !corner ? "straight" : (dx < 0) == (dz < 0) ? "outer_left" : "outer_right";
        return "deepslate_tile_stairs[facing=" + facing + ",half=bottom,shape=" + shape + "]";
    }

    // ------------------------------------------------------------------ alrededor

    /** Los de abajo, hechos de barro. Caben 24 y hay 25: todos miran al agua menos uno, que mira a la puerta. */
    private static void stand(Interior in) {
        in.fill(199, 1, 224, 199, 1, 246, "smooth_quartz_slab[type=bottom]");
        in.fill(198, 1, 224, 198, 1, 246, "smooth_quartz");
        in.fill(197, 1, 224, 197, 2, 246, "smooth_quartz");
        List<int[]> seats = new ArrayList<>();
        for (int z = 224; z <= 246; z++) {
            for (int x = 197; x <= 198; x++) {
                if (in.free(x, z)) {
                    seats.add(new int[]{x, z});
                }
            }
        }
        Collections.shuffle(seats, in.rnd);
        for (int i = 0; i < 25; i++) {
            int[] c = seats.get(i);
            int h = c[0] == 197 ? 3 : 2;
            in.put(c[0], h, c[1], "mud_brick_wall[up=true]");
            in.put(c[0], h + 1, c[1], "wither_skeleton_skull[rotation=" + (i == 24 ? 0 : 4) + "]");
        }
        in.sign(197, 2, 220, EAST, "birch", "GRADA", "Aforo: 24", "Hoy: 25", "");
    }

    /** El marcador se quedó en las tres. Son lámparas: con él cerca, se apaga. */
    private static void scoreboard(Interior in) {
        String[] rows = {"###...###.###", "..#.#.#.#.#.#", "###...#.#.#.#", "..#.#.#.#.#.#", "###...###.###"};
        for (int x = 205; x <= 219; x++) {
            for (int h = 3; h <= vault(x, SOUTH_END); h++) {
                int row = 7 - h;
                int col = 218 - x;      // se lee mirando al sur
                boolean lit = row >= 0 && row < rows.length && col >= 0 && col < rows[row].length() && rows[row].charAt(col) == '#';
                String state = lit ? "redstone_lamp[lit=true]" : "black_concrete";
                if (h > 4) {
                    in.beyond(x, h, SOUTH_END, state);
                } else {
                    in.put(x, h, SOUTH_END, state);
                }
            }
        }
        in.sign(217, 2, SOUTH_END, NORTH, "dark_oak", "LAGUNA", "6", "", "");
        in.sign(207, 2, SOUTH_END, NORTH, "dark_oak", "IES LAGOA", "0", "", "");
    }

    private static void goals(Interior in) {
        for (int z : new int[]{218, 250}) {
            int back = z == 218 ? 217 : 251;
            for (int x : new int[]{210, 214}) {
                in.fill(x, 1, z, x, 2, z, "white_concrete");
            }
            in.fill(210, 3, z, 214, 3, z, "smooth_quartz_slab[type=bottom]");
            in.fill(211, 1, back, 213, 2, back, "iron_bars[east=true,west=true]");
        }
        // el portero, con las manos en los dos palos
        in.fill(212, 1, 250, 212, 2, 250, "polished_blackstone_wall[up=true]");
        in.put(212, 3, 250, "diorite_wall[up=true]");
        in.put(211, 2, 250, "iron_chain[axis=x]");
        in.put(213, 2, 250, "iron_chain[axis=x]");
    }

    private static void equipment(Interior in) {
        // las cuerdas: en la de en medio sigue alguien, cabeza abajo
        for (int z = 229; z <= 233; z++) {
            in.beyond(222, 6, z, "stripped_spruce_log[axis=z]");
        }
        for (int z : new int[]{229, 233}) {
            in.fill(222, 1, z, 222, 4, z, "waxed_exposed_copper_chain[axis=y]");
            in.beyond(222, 5, z, "waxed_exposed_copper_chain[axis=y]");
        }
        in.beyond(222, 5, 231, "polished_blackstone_wall[up=true]");
        in.put(222, 4, 231, "diorite_wall[up=true]");
        in.sign(228, 3, 232, WEST, "birch", "CUERDAS", "Suban de uno", "en uno.", "");
        in.sign(228, 2, 232, WEST, "pale_oak", "Uno no bajó.", "", "", "");
        // el banquillo: seis sitios mojados y uno seco
        in.fill(228, 1, 239, 228, 1, 249, "spruce_slab[type=bottom]");
        for (int z = 240; z <= 245; z++) {
            in.ground(227, z, 227, z, "mud");
        }
        in.sign(228, 2, 244, WEST, "birch", "BANQUILLO", "Suplentes: 1", "", "");
        // colchonetas, plinto y barra
        in.fill(225, 1, 217, 228, 1, 219, "blue_wool");
        in.fill(226, 2, 217, 228, 2, 218, "blue_wool");
        in.put(225, 2, 218, "blue_carpet");
        in.fill(219, 1, 221, 221, 1, 221, "stripped_birch_log[axis=x]");
        in.fill(219, 2, 221, 221, 2, 221, "brown_wool");
        in.fill(205, 1, 221, 209, 1, 221, "birch_slab[type=top]");
        in.put(203, 1, 217, "honeycomb_block");
        in.put(204, 1, 217, "honeycomb_block");
        in.put(203, 2, 217, "honeycomb_block");
        in.put(216, 1, 224, "honeycomb_block");
    }

    // ------------------------------------------------------------------ vestuarios

    /** Vestuario 1: todo preparado para el partido, y siete toallas que nadie ha usado. */
    private static void home(Interior in) {
        in.ground(197, 253, 212, 264, "white_concrete", "white_concrete", "white_concrete", "light_gray_concrete");
        in.ceiling(197, 253, 212, 264, CEILING, 0.06);
        in.lockers(197, 253, 197, 264, EAST);
        in.fill(201, 1, 255, 201, 1, 262, "spruce_slab[type=top]");
        in.fill(205, 1, 255, 205, 1, 262, "spruce_slab[type=top]");
        for (int z = 255; z <= 261; z++) {
            in.put(201, 2, z, "white_carpet");
            in.put(205, 2, z, z == 261 ? "black_carpet" : "red_carpet");
        }
        in.board(207, 253, 211, 253, SOUTH, new String[]{"ALINEACIÓN", "1 Carme  2 Suso", "3 Iria  4 Brais", "5 Noa  6 Xosé"},
                new String[]{"EL 7", "Sale contigo", "en la segunda", "parte."});
        in.sign(202, 2, 264, NORTH, "birch", "TOALLAS", "Siete, limpias", "", "");
        in.sign(208, 2, 264, NORTH, "pale_oak", "Devueltas secas.", "No hicieron", "falta.", "");
        // la camilla, con la huella de quien se tumbó
        in.fill(208, 1, 262, 211, 1, 262, "spruce_slab[type=top]");
        in.put(208, 2, 262, "white_carpet");
        in.put(209, 2, 262, "brown_carpet");
        in.put(210, 2, 262, "brown_carpet");
        in.put(211, 2, 262, "white_wool");
        in.put(212, 1, 254, "water_cauldron[level=3]");
        in.put(212, 1, 264, "honeycomb_block");
        in.put(211, 1, 264, "honeycomb_block");
        in.put(212, 2, 264, "honeycomb_block");
        // el agua entra por la puerta
        for (int[] c : new int[][]{{203, 253}, {203, 254}, {204, 255}, {203, 255}, {203, 257}, {207, 256}, {208, 256}, {207, 257}, {203, 260}, {199, 261}, {199, 262}}) {
            in.under(c[0], c[1], "cyan_terracotta");
            in.ground(c[0], c[1], c[0], c[1], WATER);
        }
    }

    /** Vestuario 2: cuatro duchas con cortina. En la tercera hay alguien, y su traje le espera en el banco. */
    private static void showers(Interior in) {
        in.ground(214, 253, 228, 264, "polished_diorite", "polished_diorite", "white_concrete");
        in.ceiling(214, 253, 228, 264, CEILING, 0.1);
        in.lockers(214, 253, 214, 264, EAST);
        in.fill(228, 1, 253, 228, 4, 264, "quartz_bricks");
        for (int z = 253; z <= 264; z++) {
            if (z == 255 || z == 258 || z == 261) {
                in.fill(226, 1, z, 227, 4, z, "quartz_bricks");
            } else {
                in.under(227, z, "cyan_terracotta");
                in.ground(227, z, 227, z, WATER);
            }
        }
        for (int z : new int[]{254, 256, 259, 263}) {
            in.put(227, 4, z, "waxed_weathered_lightning_rod[facing=down]");
        }
        in.fill(227, 1, 254, 227, 3, 254, "water[level=8]");
        // la luz, detrás de él: lo que se ve en la cortina es su sombra
        in.fill(228, 1, 259, 228, 3, 260, "pearlescent_froglight[axis=x]");
        curtain(in, 256, 256);
        curtain(in, 259, 260);
        curtain(in, 262, 262);
        curtain(in, 264, 264);
        in.figure(227, 260);
        in.sign(225, 2, 258, WEST, "birch", "OCUPADO", "", "", "");
        in.sign(225, 2, 261, WEST, "pale_oak", "Ya salgo.", "", "", "");
        // el banco, con el traje doblado: tres sitios ocupa
        in.fill(219, 1, 256, 219, 1, 263, "spruce_slab[type=top]");
        in.fill(219, 2, 257, 219, 2, 260, "black_carpet");
        in.put(219, 2, 261, "white_carpet");
        in.sign(220, 2, 264, NORTH, "pale_oak", "Ese traje tiene", "dueño. Vuelve", "enseguida.", "");
        in.footprints(224, 259, 220, 259);
        for (int x = 215; x <= 217; x++) {
            in.put(x, 1, 253, x == 216 ? "water_cauldron[level=2]" : "smooth_quartz_slab[type=top]");
        }
        in.candles(224, 1, 253, "white_", 3, true);
        in.put(223, 1, 264, "white_wool");
        in.put(224, 1, 264, "white_wool");
        in.put(223, 2, 264, "white_carpet");
    }

    private static void curtain(Interior in, int z1, int z2) {
        in.fill(226, 1, z1, 226, 3, z2, "white_stained_glass_pane[north=true,south=true]");
    }
}
