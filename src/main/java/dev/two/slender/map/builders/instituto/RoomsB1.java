package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

/**
 * Edificio B, primera planta (1.22): música, plástica y dos aulas. Arriba él aprende a cantar y se hace una cara. Como en RoomsA0,
 * coordenadas del plano. Puro.
 */
final class RoomsB1 {
    private static final String TILE = "smooth_sandstone";
    private static final String CEILING = "smooth_quartz_slab";
    private static final String MUD = "packed_mud";

    private RoomsB1() {
    }

    static void furnish(Interior in) {
        in.walls(TILE);
        landing(in);
        corridor(in);
        instruments(in);
        faces(in);
        choir(in);
        bricked(in);
        reflection(in);
    }

    // ------------------------------------------------------------------ pasillos

    /** Donde acaba la escalera: la barandilla y los sofás. */
    private static void landing(Interior in) {
        in.ground(210, 197, 215, 205, "polished_andesite", "polished_andesite", "andesite");
        in.ceiling(210, 197, 215, 205, CEILING, 0.05);
        for (int z = 198; z <= 202; z++) {
            in.put(211, 1, z, "iron_bars[north=true,south=true]");
        }
        in.put(210, 1, 203, "iron_bars[east=true,west=true]");
        for (int x = 211; x <= 214; x++) {
            in.chair(x, 205, NORTH, "waxed_weathered_cut_copper");
        }
        in.put(210, 1, 205, "decorated_pot[facing=north]");
        in.put(210, 2, 205, "dead_bush");
        in.table(212, 203, 213, 203, "spruce");
        in.paper(212, 2, 203);
        in.put(213, 2, 203, "brown_candle[candles=2]");
        in.lockers(215, 198, 215, 204, WEST);
        in.put(210, 4, 197, "verdant_froglight[axis=y]");
        in.sign(215, 3, 197, WEST, "birch", "B.12, B.11", "y plástica", "Música, al", "fondo del todo");
    }

    /** El pasillo largo: las marcas de altura. Iria crece un poco cada curso; lo que está detrás de ella, no. */
    private static void corridor(Interior in) {
        in.ground(213, 153, 215, 196, "polished_andesite", "polished_andesite", "andesite");
        in.ceiling(213, 153, 215, 196, CEILING, 0.07);
        String[][] marks = {{"Iria", "1,31 m", "septiembre", ""}, {"Iria", "1,32 m", "enero", ""}, {"Detrás de Iria", "2,10 m", "enero", ""}, {"Iria", "1,33 m", "junio", ""},
                {"Detrás de Iria", "2,90 m", "junio", ""}};
        int[][] at = {{188, 1}, {186, 1}, {185, 2}, {182, 1}, {181, 3}};
        for (int i = 0; i < marks.length; i++) {
            in.sign(215, at[i][1], at[i][0], WEST, marks[i][0].equals("Iria") ? "birch" : "pale_oak", marks[i]);
        }
        in.sign(215, 3, 178, WEST, "pale_oak", "Se agacha para", "pasar por las", "puertas.", "");
        in.lockers(215, 162, 215, 172, WEST);
        in.lockers(215, 194, 215, 196, WEST);
        in.lockers(215, 153, 215, 155, WEST);
        in.fill(213, 1, 178, 213, 1, 181, "spruce_slab[type=bottom]");
        in.put(213, 1, 170, "decorated_pot[facing=east]");
        in.put(213, 2, 170, "dead_bush");
        in.put(213, 1, 166, CEILING + "[type=bottom]");
        in.put(214, 1, 165, CEILING + "[type=bottom]");
        in.put(213, 4, 166, "iron_chain[axis=y]");
        in.put(213, 3, 166, "iron_chain[axis=y]");
        in.put(215, 3, 153, "cobweb");
        in.footprints(213, 195, 213, 158);
    }

    /** El fondo del pasillo: los instrumentos, y la funda del contrabajo. */
    private static void instruments(Interior in) {
        in.ground(198, 148, 215, 152, "spruce_planks");
        in.ceiling(198, 148, 215, 152, CEILING, 0.05);
        String[] kept = {"note_block", "barrel[facing=south]", "jukebox", "note_block", "loom[facing=south]", "barrel[facing=south]"};
        for (int x = 203; x <= 208; x++) {
            in.put(x, 1, 148, "dark_oak_slab[type=top]");
            in.put(x, 2, 148, kept[x - 203]);
            in.put(x, 3, 148, "dark_oak_slab[type=top]");
        }
        // la funda, de pie y abierta: por dentro es de tu tamaño
        in.fill(200, 1, 148, 202, 3, 149, "black_concrete");
        in.fill(201, 1, 148, 201, 2, 148, "red_wool");
        in.fill(201, 1, 149, 201, 2, 149, "air");
        in.put(201, 1, 149, "brown_carpet");
        in.ground(201, 149, 201, 150, "mud");
        in.sign(202, 2, 150, SOUTH, "pale_oak", "Contrabajo:", "prestado.", "La funda,", "ocupada.");
        in.sign(206, 1, 149, SOUTH, "birch", "Instrumentos", "Devolver secos", "", "");
        for (int x = 200; x <= 206; x += 2) {
            in.chair(x, 152, NORTH, "birch");
        }
        in.put(210, 1, 150, "decorated_pot[facing=south]");
        in.put(210, 2, 150, "dead_bush");
        in.fill(212, 1, 150, 214, 1, 150, "spruce_slab[type=bottom]");
        in.put(198, 3, 152, "cobweb");
        in.footprints(202, 150, 212, 151);
    }

    // ------------------------------------------------------------------ plástica y música

    /** Las caras: se está haciendo una, y va por el séptimo intento. El cuerpo ya lo tiene. */
    private static void faces(Interior in) {
        String[] paint = {"red_concrete", "yellow_concrete", "light_blue_concrete", "lime_concrete", "magenta_concrete"};
        for (int x = 217; x <= 228; x++) {
            for (int z = 150; z <= 165; z++) {
                in.ground(x, z, x, z, in.chance(0.12) ? in.pick(paint) : "birch_planks");
            }
        }
        in.ceiling(217, 150, 228, 165, CEILING, 0.04);
        // la fila de cabezas, de cara a la puerta
        in.table(226, 151, 226, 164, "birch");
        String[] heads = {"clay", "dropper[facing=west]", "observer[facing=west]", "carved_pumpkin[facing=west]", "skeleton_skull[rotation=12]", "player_head[rotation=12]", ""};
        String[][] labels = {{"Intento 1", "Sin cara", "", ""}, {"Intento 2", "Mucha boca", "", ""}, {"Intento 3", "No parpadea", "", ""}, {"Intento 4", "Sonríe de más", "", ""},
                {"Intento 5", "Así son por", "dentro", ""}, {"Intento 6", "Casi. Era", "de alguien", ""}, {"Intento 7", "Quédate quieto", "", ""}};
        for (int i = 0; i < 7; i++) {
            int z = 164 - 2 * i;
            if (!heads[i].isEmpty()) {
                in.put(226, 2, z, heads[i]);
            }
            in.sign(225, 1, z, WEST, i == 6 ? "pale_oak" : "birch", labels[i]);
        }
        in.candles(226, 2, 151, "", 3, true);
        in.put(226, 2, 153, "clay");
        in.put(226, 2, 157, "flower_pot");
        // el cuerpo, en el torno: solo le falta la cabeza
        in.ground(220, 160, 223, 163, "smooth_stone", "mud", "smooth_stone");
        in.fill(222, 1, 161, 222, 2, 161, MUD);
        in.put(222, 2, 160, "mud_brick_wall[up=true]");
        in.put(222, 2, 162, "mud_brick_wall[up=true]");
        in.fill(222, 3, 160, 222, 3, 162, "mud_brick_slab[type=bottom]");
        in.sign(221, 2, 161, WEST, "pale_oak", "Cuerpo: listo.", "Falta la cabeza.", "La quiere", "de verdad.");
        // el mural: el pueblo del fondo, que ninguno ha visto y todos pintan igual
        String[] mural = {"cccycccc", "rcrwrcrc", "wcwbwcwc"};
        for (int i = 0; i < 8; i++) {
            for (int row = 0; row < 3; row++) {
                char c = mural[row].charAt(i);
                in.put(221 + i, 3 - row, 150, c == 'c' ? "cyan_concrete" : c == 'y' ? "yellow_concrete" : c == 'r' ? "orange_terracotta" : c == 'b' ? "black_concrete" : "white_concrete");
            }
        }
        in.sign(220, 2, 150, SOUTH, "birch", "Antioquía", "Mural de 3º B", "Pintado sin", "modelo");
        // el horno, el barro y las pinturas
        in.fill(218, 1, 165, 220, 1, 165, "bricks");
        in.put(219, 1, 165, "blast_furnace[facing=north,lit=true]");
        in.fill(218, 2, 165, 220, 2, 165, "brick_slab[type=bottom]");
        in.put(219, 2, 165, "bricks");
        in.put(219, 3, 165, "brick_wall[up=true]");
        in.put(217, 1, 164, "clay");
        in.put(217, 1, 163, "clay");
        in.put(217, 2, 164, "clay");
        in.put(217, 1, 162, "water_cauldron[level=2]");
        String[] pots = {"red_candle[candles=4]", "yellow_candle[candles=3]", "blue_candle[candles=4]", "lime_candle[candles=2]"};
        for (int i = 0; i < 4; i++) {
            in.put(222 + i, 1, 165, "barrel[facing=up]");
            in.put(222 + i, 2, 165, pots[i]);
        }
        in.sign(223, 3, 165, NORTH, "birch", "Autorretrato:", "mírate bien", "antes de", "empezar");
        // caballetes, con el lienzo en blanco
        for (int z : new int[]{153, 155}) {
            in.put(217, 1, z, "spruce_fence");
            in.put(217, 2, z, "white_wall_banner[facing=east]");
            in.put(218, 1, z, "spruce_slab[type=bottom]");
        }
        in.footprints(220, 159, 219, 152);
    }

    /** El coro: nadie en las gradas, y cada puesto con su charco. Los bajos ya están abajo. */
    private static void choir(Interior in) {
        in.ground(210, 134, 228, 148, "spruce_planks");
        in.ground(218, 142, 220, 148, "red_concrete");
        in.ceiling(210, 134, 228, 148, CEILING, 0.04);
        // las gradas, y dónde estaba cada uno
        for (int x = 212; x <= 226; x++) {
            boolean one = x % 2 == 1;
            in.put(x, 1, 134, "dark_oak_planks");
            in.put(x, 2, 134, one ? "dark_oak_slab[type=bottom]" : "mud_brick_slab[type=bottom]");
            in.put(x, 1, 135, "dark_oak_planks");
            in.put(x, 1, 136, one ? "mud" : "dark_oak_planks");
            in.put(x, 1, 137, "dark_oak_slab[type=bottom]");
            in.put(x, 1, 138, one ? "dark_oak_slab[type=bottom]" : "mud_brick_slab[type=bottom]");
        }
        for (int x = 213; x <= 225; x += 3) {
            in.put(x, 1, 140, "dark_oak_fence");
            in.paper(x, 2, 140);
        }
        // quien dirige
        in.fill(218, 1, 143, 220, 1, 144, "dark_oak_slab[type=bottom]");
        in.put(219, 1, 142, "lectern[facing=south,has_book=true]");
        in.candles(218, 1, 142, "", 2, true);
        in.candles(220, 1, 142, "", 3, true);
        in.ground(219, 145, 219, 145, "mud");
        // las campanas, y el hueco de la quinta
        in.fill(227, 1, 138, 227, 3, 138, "stripped_dark_oak_log[axis=y]");
        in.fill(227, 1, 144, 227, 3, 144, "stripped_dark_oak_log[axis=y]");
        in.fill(227, 3, 139, 227, 3, 143, "stripped_dark_oak_log[axis=z]");
        for (int z = 139; z <= 142; z++) {
            in.put(227, 2, z, "bell[attachment=ceiling,facing=west]");
        }
        in.ground(226, 143, 228, 143, "mud");
        in.sign(226, 2, 144, WEST, "pale_oak", "La quinta", "suena desde", "abajo. Cuando", "entre, callad.");
        in.sign(226, 2, 138, WEST, "birch", "DO  RE  MI  FA", "y la otra", "", "");
        // el piano
        in.fill(210, 1, 138, 210, 2, 143, "black_concrete");
        for (int z = 138; z <= 143; z++) {
            in.put(211, 1, z, (z % 2 == 0 ? "smooth_quartz" : "polished_blackstone") + "_slab[type=top]");
        }
        in.put(210, 3, 139, "red_candle[candles=2,lit=true]");
        in.put(210, 3, 142, "potted_dead_bush");
        in.chair(212, 141, WEST, "dark_oak");
        in.paper(211, 2, 140);
        // la batería y las sillas de la orquesta
        in.put(224, 1, 146, "composter");
        in.put(225, 1, 146, "barrel[facing=up]");
        in.put(226, 1, 146, "note_block");
        in.put(224, 1, 145, "dark_oak_fence");
        in.put(224, 2, 145, "light_weighted_pressure_plate");
        for (int[] c : new int[][]{{215, 143}, {216, 145}, {222, 144}, {214, 145}}) {
            in.chair(c[0], c[1], c[0] < 219 ? EAST : WEST, "birch");
        }
        in.board(222, 148, 227, 148, NORTH, new String[]{"Sopranos: 3:00", "Tenores: 3:01", "Los bajos ya", "están abajo"}, new String[]{"LA CAMPANA", "coro a", "24 voces", "(se oyen 25)"});
    }

    // ------------------------------------------------------------------ aulas

    /** Tras el tabique: tapiaron la clase con todos dentro, y el agujero está hecho desde ese lado. */
    private static void bricked(Interior in) {
        in.ground(217, 167, 220, 182, "smooth_stone", "light_gray_concrete", "smooth_stone", "gravel");
        in.ground(221, 167, 228, 182, "oak_planks", "oak_planks", "dark_oak_planks");
        in.ceiling(217, 167, 228, 182, CEILING, 0.08);
        for (int z = 167; z <= 182; z++) {
            for (int h = 1; h <= 4; h++) {
                boolean hole = z >= 178 && z <= 180 && h <= 3 || z == 181 && h <= 2 || z == 177 && h == 2;
                if (!hole) {
                    in.put(221, h, z, "bricks");
                }
                if (h == 2 || h == 3) {
                    in.put(228, h, z, "bricks");
                }
            }
            in.put(228, 1, z, "dark_oak_slab[type=top]");
        }
        // los cascotes cayeron hacia la puerta
        in.put(220, 1, 178, "brick_stairs[facing=east,half=bottom,shape=straight]");
        in.put(219, 1, 180, "brick_slab[type=bottom]");
        in.put(220, 1, 181, "bricks");
        in.put(218, 1, 178, "brick_slab[type=bottom]");
        in.put(217, 1, 181, "brick_slab[type=bottom]");
        in.put(219, 1, 182, "brick_stairs[facing=north,half=bottom,shape=straight]");
        in.ground(218, 177, 220, 182, "bricks", "gravel", "smooth_stone");
        // la obra
        in.sign(220, 3, 175, WEST, "birch", "Obra urgente", "Tapiar hoy.", "No preguntar", "por los golpes.");
        in.sign(220, 2, 171, WEST, "pale_oak", "¿Quién iba a", "abrirles?", "", "");
        in.fill(217, 1, 167, 218, 1, 168, "bricks");
        in.put(217, 2, 167, "bricks");
        in.put(218, 2, 167, "brick_slab[type=bottom]");
        in.put(217, 1, 169, "light_gray_concrete_powder");
        in.put(217, 1, 170, "light_gray_concrete_powder");
        in.put(217, 2, 170, "gray_carpet");
        in.put(218, 1, 170, "cauldron");
        for (int h = 1; h <= 3; h++) {
            in.put(220, h, 168, "scaffolding[distance=0,bottom=false]");
        }
        in.put(219, 1, 167, "water_cauldron[level=1]");
        // dentro: todos en su sitio, con la vela gastada
        in.board(223, 167, 226, 167, SOUTH, new String[]{"Día 1: martillos.", "Día 9: ya no", "nos oyen.", ""}, new String[]{"Día 40: ya no", "tenemos", "hambre.", ""});
        for (int z = 170; z <= 176; z += 3) {
            for (int x : new int[]{223, 225, 227}) {
                in.desk(x, z);
                in.chair(x, z + 1, NORTH, "birch");
                in.candles(x, 2, z, "", 1, x == 225 && z == 173);
            }
        }
        in.put(227, 1, 182, "cauldron");
        in.put(226, 1, 182, "barrel[facing=up]");
        in.fill(222, 1, 182, 224, 1, 182, "gray_carpet");
        in.sign(222, 2, 173, EAST, "birch", "||||  ||||  ||||", "||||  ||||  ||||", "||||  ||||", "y ya");
        in.sign(222, 2, 169, EAST, "pale_oak", "Hoy ha venido", "por dentro de", "la pared.", "");
        in.sign(227, 2, 179, WEST, "pale_oak", "Nos ha abierto.", "Qué majo.", "", "");
        in.put(222, 3, 167, "cobweb");
        in.put(227, 3, 182, "cobweb");
    }

    /** El reflejo: la mitad del fondo es la misma clase vista en el agua, con uno más y una puerta que no lo es. */
    private static void reflection(Interior in) {
        in.ground(217, 184, 228, 194, "oak_planks");
        in.ground(217, 195, 228, 205, "dark_prismarine", "dark_prismarine", "dark_prismarine", "mud");
        in.ceiling(217, 184, 228, 194, CEILING, 0.02);
        in.ceiling(217, 195, 228, 205, "dark_prismarine_slab", 0.02);
        in.board(219, 184, 225, 184, SOUTH, new String[]{"", "Hoy es viernes", "Somos ocho", ""});
        in.board(219, 205, 225, 205, NORTH, new String[]{"", "Hoy es viernes", "Somos nueve", ""});
        both(in, 221, 186, "iron_trapdoor[facing=north,half=top,open=false]", "iron_trapdoor[facing=north,half=top,open=false]");
        both(in, 222, 186, "iron_trapdoor[facing=north,half=top,open=false]", "iron_trapdoor[facing=north,half=top,open=false]");
        in.put(221, 2, 186, "potted_red_tulip");
        in.put(221, 2, 203, "potted_wither_rose");
        for (int z : new int[]{188, 190}) {
            for (int x : new int[]{220, 222, 225, 227}) {
                both(in, x, z, "iron_trapdoor[facing=north,half=top,open=false]", "iron_trapdoor[facing=north,half=top,open=false]");
                in.chair(x, z + 1, NORTH, "birch");
                in.chair(x, 389 - z - 1, SOUTH, "dark_oak");
                in.paper(x, 2, z);
                if (in.chance(0.6)) {
                    in.put(x, 2, 389 - z, "light_blue_candle[candles=1,lit=true]");
                } else {
                    in.put(x, 2, 389 - z, "moss_carpet");
                }
            }
        }
        // las dos orillas
        both(in, 228, 186, "decorated_pot[facing=west]", "decorated_pot[facing=west]");
        in.put(228, 2, 186, "potted_fern");
        in.put(228, 2, 203, "dead_bush");
        for (int z = 185; z <= 187; z++) {
            for (int h = 1; h <= 2; h++) {
                in.books(217, h, z, EAST);
                in.put(217, h, 389 - z, "chiseled_bookshelf[facing=east]");
            }
        }
        in.ground(217, 194, 228, 194, "light_blue_concrete");
        in.ground(217, 195, 228, 195, "cyan_concrete");
        // la puerta de este lado, y la del otro
        in.door(217, 197, "mangrove_door", EAST, false);
        in.sign(217, 3, 197, EAST, "pale_oak", "", "AULA B.12", "(salida no)", "");
        // el noveno
        in.chair(224, 197, WEST, "dark_oak");
        in.ground(223, 196, 225, 198, "mud", MUD);
        in.ground(224, 192, 224, 192, "dark_oak_planks");
        in.put(224, 2, 197, "polished_blackstone_wall[up=true]");
        in.put(224, 3, 197, "wither_skeleton_skull[rotation=12]");
        in.sign(228, 2, 192, WEST, "birch", "No crucéis", "la raya", "en días", "de lluvia");
        in.sign(228, 2, 197, WEST, "pale_oak", "Cruzad", "la raya", "", "");
        for (int[] c : new int[][]{{219, 200}, {224, 202}, {226, 199}, {221, 196}, {218, 203}}) {
            in.put(c[0], 4, c[1], "hanging_roots");
        }
        in.put(228, 3, 205, "cobweb");
        in.put(217, 3, 205, "cobweb");
    }

    /** Lo mismo a los dos lados de la raya. */
    private static void both(Interior in, int x, int z, String here, String there) {
        in.put(x, 1, z, here);
        in.put(x, 1, 389 - z, there);
    }
}
