package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

/**
 * Edificio B, planta baja (1.22): el comedor, la cocina, tres aulas y los dos vestíbulos. Aquí es donde él aprende a ser uno de
 * ellos: abajo, a sentarse a la mesa. Como en RoomsA0, coordenadas del plano. Puro.
 */
final class RoomsB0 {
    private static final String TILE = "end_stone_bricks";
    private static final String CEILING = "smooth_quartz_slab";
    private static final String MUD = "packed_mud";
    private static final String LINE = "yellow_concrete";

    private RoomsB0() {
    }

    static void furnish(Interior in) {
        in.walls(TILE);
        party(in);
        queue(in);
        stairwell(in);
        cloakroom(in);
        toilets(in);
        canteen(in);
        kitchen(in);
        umbrellas(in);
        punishment(in);
    }

    // ------------------------------------------------------------------ vestíbulos

    /** El vestíbulo de la calle: la fiesta del agua del 12 de junio, tal como la dejaron. */
    private static void party(Interior in) {
        in.ground(173, 171, 212, 184, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ceiling(173, 171, 212, 184, CEILING, 0.04);
        // la pista de baile, y las pisadas del corro
        String[] tiles = {"light_blue_concrete", "white_concrete", "pink_concrete", "white_concrete"};
        for (int x = 189; x <= 201; x++) {
            for (int z = 173; z <= 181; z++) {
                in.ground(x, z, x, z, tiles[(x + 2 * z) % 4]);
                double d = Math.hypot(x - 195, z - 177);
                if (d >= 2.6 && d < 3.5 && (x + z) % 2 == 0) {
                    in.ground(x, z, x, z, MUD);
                }
            }
        }
        in.ground(195, 177, 195, 177, "mud");
        // el escenario
        in.fill(205, 1, 171, 208, 1, 176, "dark_oak_planks");
        for (int z = 171; z <= 176; z++) {
            in.put(204, 1, z, "dark_oak_slab[type=bottom]");
            in.fill(208, 2, z, 208, 3, z, z == 173 || z == 174 ? "white_concrete" : "light_blue_concrete");
        }
        in.put(205, 2, 173, "lightning_rod[facing=up]");
        in.put(207, 2, 171, "note_block");
        in.put(207, 3, 171, "note_block");
        in.put(207, 2, 176, "note_block");
        in.put(207, 3, 176, "note_block");
        in.put(207, 2, 173, "jukebox");
        in.put(206, 2, 175, "brown_carpet");
        in.sign(207, 3, 173, WEST, "birch", "FIESTA", "DEL AGUA", "12 de junio", "22:40");
        in.sign(207, 3, 174, WEST, "pale_oak", "La orquesta", "no vino.", "Tocó otro.", "");
        in.put(205, 4, 172, "ochre_froglight[axis=y]");
        in.put(205, 4, 175, "ochre_froglight[axis=y]");
        // los farolillos: alguno sigue encendido
        String[] paper = {"red_wool", "yellow_wool", "light_blue_wool", "lime_wool"};
        for (int z : new int[]{174, 180}) {
            for (int x = 187; x <= 203; x += 2) {
                in.put(x, 4, z, x % 8 == 3 ? "ochre_froglight[axis=y]" : paper[x / 2 % 4]);
            }
        }
        // las sillas de quien no baila, y la mesa de los refrescos
        for (int x = 187; x <= 203; x += 2) {
            in.chair(x, 171, SOUTH, "birch");
        }
        in.table(188, 184, 198, 184, "smooth_quartz");
        String[] food = {"cake[bites=2]", "flower_pot", "pink_candle[candles=3,lit=false]", "flower_pot", "water_cauldron[level=2]", "flower_pot",
                "yellow_candle[candles=2,lit=true]", "flower_pot", "cake[bites=0]", "flower_pot", "potted_wither_rose"};
        for (int x = 188; x <= 198; x++) {
            in.put(x, 2, 184, food[x - 188]);
        }
        in.sign(191, 1, 183, NORTH, "birch", "Refrescos:", "25 pesetas", "El agua,", "gratis");
        for (int[] c : new int[][]{{190, 182}, {194, 182}, {199, 183}, {203, 179}, {187, 176}, {202, 173}}) {
            in.put(c[0], 1, c[1], in.pick("red_carpet", "yellow_carpet", "light_blue_carpet", "lime_carpet"));
        }
        // la rifa
        for (int z = 173; z <= 177; z++) {
            in.put(175, 1, z, z % 2 == 0 ? "white_wool" : "red_wool");
            in.put(175, 4, z, z % 2 == 0 ? "white_wool" : "red_wool");
            in.put(173, 1, z, "barrel[facing=east]");
            in.put(173, 3, z, "spruce_slab[type=bottom]");
        }
        in.put(173, 2, 173, "decorated_pot[facing=east]");
        in.put(173, 2, 175, "note_block");
        in.put(173, 2, 177, "yellow_candle[candles=3]");
        in.put(175, 2, 175, "bell[attachment=floor,facing=east]");
        in.paper(175, 2, 174);
        in.sign(176, 1, 175, EAST, "birch", "RIFA", "Primer premio:", "quedarse", "a dormir");
        in.sign(174, 3, 171, SOUTH, "pale_oak", "Número", "premiado:", "el tuyo.", "");
        // quien viene de la calle: la línea amarilla lleva al comedor
        in.fill(182, 1, 183, 183, 1, 183, "gray_carpet");
        in.ground(182, 178, 182, 182, LINE);
        in.ground(179, 178, 181, 178, LINE);
        in.ground(179, 171, 179, 177, LINE);
        in.sign(180, 2, 182, NORTH, "birch", "COMEDOR", "Siga la línea", "amarilla", "");
        in.sign(186, 2, 184, NORTH, "birch", "Aforo: 57", "Dentro hay 58.", "Salga alguien.", "");
        in.put(185, 1, 184, "decorated_pot[facing=north]");
        in.put(185, 2, 184, "dead_bush");
        in.put(173, 1, 182, "decorated_pot[facing=north]");
        in.put(173, 2, 182, "dead_bush");
        in.put(205, 1, 182, "decorated_pot[facing=north]");
        in.put(205, 2, 182, "dead_bush");
        in.lockers(200, 184, 208, 184, NORTH);
        in.put(208, 3, 184, "cobweb");
    }

    /** El vestíbulo del fondo: la cola del comedor. Nadie en la cola, pero todos los sitios están mojados. */
    private static void queue(Interior in) {
        in.ground(173, 148, 208, 157, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ceiling(173, 148, 208, 157, CEILING, 0.05);
        in.lockers(186, 148, 196, 148, SOUTH);
        in.lockers(201, 148, 208, 148, SOUTH);
        in.fill(197, 1, 148, 200, 1, 148, "spruce_slab[type=bottom]");
        // las vallas
        for (int x = 190; x <= 205; x++) {
            for (int z : new int[]{151, 155}) {
                in.put(x, 1, z, (x - 190) % 5 == 0 ? "dark_oak_fence" : "iron_chain[axis=x]");
            }
        }
        // y los que esperan
        for (int x = 191; x <= 205; x += 2) {
            in.ground(x, 153, x, 153, "mud");
            in.put(x, 1, 153, "brown_carpet");
        }
        in.sign(202, 2, 157, NORTH, "birch", "COMEDOR", "De uno en uno.", "Por orden de", "desaparición.");
        in.sign(204, 2, 157, NORTH, "pale_oak", "No se cuele.", "El de delante", "no está,", "pero espera.");
        for (int x = 206; x <= 208; x++) {
            in.put(x, 1, 157, "smooth_quartz");
            in.paper(x, 2, 157);
        }
        in.put(206, 2, 157, "decorated_pot[facing=north]");
        // el pimpón: la partida sigue a medias
        for (int x : new int[]{174, 182}) {
            in.table(x, 152, x + 4, 153, "waxed_oxidized_cut_copper");
            in.put(x + 2, 2, 152, "white_stained_glass_pane[south=true]");
            in.put(x + 2, 2, 153, "white_stained_glass_pane[north=true]");
        }
        in.put(185, 2, 152, "birch_button[face=floor,facing=north]");
        in.put(183, 2, 153, "red_carpet");
        in.sign(182, 2, 157, NORTH, "birch", "TORNEO", "Final:", "Suso, 20", "Nadie, 20");
        in.sign(184, 2, 157, NORTH, "pale_oak", "Saca él.", "", "", "");
        in.fill(174, 1, 157, 177, 1, 157, "spruce_slab[type=bottom]");
        in.put(173, 1, 157, "red_concrete");
        in.put(173, 2, 157, "sea_lantern");
        in.put(173, 3, 157, "red_concrete");
        in.put(173, 1, 150, "decorated_pot[facing=east]");
        in.put(173, 2, 150, "dead_bush");
        // la línea amarilla
        in.ground(179, 154, 179, 157, LINE);
        in.ground(179, 154, 188, 154, LINE);
        in.ground(188, 153, 190, 153, LINE);
        in.ground(206, 153, 208, 153, LINE);
        in.put(208, 3, 148, "cobweb");
    }

    /** El pasillo de la escalera, con los objetos perdidos debajo. */
    private static void stairwell(Interior in) {
        in.ground(210, 185, 212, 205, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ground(206, 197, 209, 199, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ceiling(206, 185, 212, 197, CEILING, 0.08);
        in.ceiling(206, 198, 209, 199, CEILING, 0);
        in.ceiling(211, 198, 212, 205, CEILING, 0.08);
        in.lockers(212, 187, 212, 195, WEST);
        in.lockers(212, 200, 212, 205, WEST);
        in.sign(212, 3, 196, WEST, "birch", "PRIMERA PLANTA", "Música", "Plástica", "Aulas B.11, B.12");
        in.put(210, 3, 185, "cobweb");
        in.put(210, 1, 205, "barrel[facing=up]");
        in.put(210, 1, 204, "barrel[facing=north]");
        in.put(210, 2, 205, "gray_carpet");
        // objetos perdidos
        for (int z = 197; z <= 199; z++) {
            in.put(206, 1, z, "barrel[facing=east]");
            in.put(206, 2, z, z == 198 ? "red_wool" : z == 197 ? "blue_wool" : "green_wool");
        }
        in.put(207, 1, 199, "brown_wool");
        in.put(208, 1, 199, "purple_carpet");
        in.sign(208, 2, 197, SOUTH, "birch", "OBJETOS", "PERDIDOS", "6 mochilas", "6 paraguas");
        in.sign(209, 3, 197, SOUTH, "pale_oak", "Vinieron a", "recogerlas.", "No eran ellos.", "");
        in.footprints(211, 205, 211, 180);
    }

    // ------------------------------------------------------------------ comedor y cocina

    /** La cena está puesta: seis nombres en la mesa larga, la silla de quien preside y un sitio para quien lo lea. */
    private static void canteen(Interior in) {
        for (int x = 210; x <= 228; x++) {
            for (int z = 134; z <= 165; z++) {
                in.ground(x, z, x, z, (x / 2 + z / 2) % 2 == 0 ? "smooth_stone" : "smooth_sandstone");
            }
        }
        in.ceiling(210, 134, 228, 165, CEILING, 0.03);
        // la mesa larga
        in.fill(218, 1, 139, 220, 1, 150, "smooth_quartz_slab[type=top]");
        String[][] names = {{"Carme", "Suso", "Iria"}, {"Brais", "Noa", "Xosé"}};
        for (int i = 0; i < 3; i++) {
            int z = 141 + 3 * i;
            in.chair(217, z, EAST, "dark_oak");
            in.chair(221, z, WEST, "dark_oak");
            in.sign(216, 1, z, WEST, "dark_oak", "", names[0][i], "", "");
            in.sign(222, 1, z, EAST, "dark_oak", "", names[1][i], "", "");
            for (int x : new int[]{218, 220}) {
                in.paper(x, 2, z);
                in.put(x, 2, z + 1, "flower_pot");
            }
            in.put(219, 2, z + 1, "white_candle[candles=" + (4 - i) + ",lit=true]");
        }
        in.put(219, 2, 145, "water_cauldron[level=3]");
        in.put(219, 2, 140, "potted_dead_bush");
        // quien preside: la silla mide el doble
        in.stairs(219, 1, 137, NORTH, "dark_oak", false);
        in.fill(218, 1, 136, 220, 3, 136, "dark_oak_planks");
        in.fill(219, 2, 136, 219, 3, 136, "red_wool");
        in.put(218, 4, 136, "dark_oak_fence");
        in.put(219, 4, 136, "dark_oak_planks");
        in.put(220, 4, 136, "dark_oak_fence");
        in.put(218, 1, 137, "dark_oak_slab[type=top]");
        in.put(220, 1, 137, "dark_oak_slab[type=top]");
        in.ground(217, 136, 221, 138, "mud", MUD);
        in.paper(219, 2, 139);
        // y el sitio que queda
        in.paper(219, 2, 150);
        in.put(218, 2, 150, "flower_pot");
        in.put(220, 2, 150, "red_candle[candles=1,lit=true]");
        in.chair(219, 152, NORTH, "dark_oak");
        in.sign(219, 1, 153, SOUTH, "pale_oak", "Reservado para", "quien lea esto", "", "");
        for (int z : new int[]{142, 148}) {
            in.put(219, 4, z, "iron_chain[axis=y]");
            in.put(219, 3, z, "lantern[hanging=true]");
        }
        // las mesas de siempre, con el plato puesto para nadie
        for (int z : new int[]{136, 145, 149, 157, 161}) {
            meal(in, 211, z);
        }
        for (int z : new int[]{136, 140, 144, 148, 152, 156, 160}) {
            meal(in, 224, z);
        }
        // la entrada de la cocina: el menú y las bandejas
        in.board(210, 165, 214, 165, NORTH, new String[]{"MENÚ", "Lunes: caldo", "Martes: caldo", "Miérc.: caldo"}, new String[]{"Jueves: caldo", "Viernes:", "quien falte", ""});
        for (int x = 224; x <= 228; x++) {
            in.put(x, 1, 165, "smooth_quartz");
            in.put(x, 2, 165, x % 2 == 0 ? "heavy_weighted_pressure_plate" : "decorated_pot[facing=north]");
        }
        in.sign(226, 3, 165, NORTH, "birch", "Deje el plato", "limpio.", "Se fija mucho.", "");
        in.footprints(222, 164, 222, 139);
        in.footprints(221, 138, 219, 138);
        in.put(210, 3, 134, "cobweb");
        in.put(228, 3, 134, "cobweb");
    }

    /** Una mesa de comedor de cuatro, con sus bancos y sus platos. */
    private static void meal(Interior in, int x, int z) {
        in.table(x, z, x + 3, z, "birch");
        in.fill(x, 1, z - 1, x + 3, 1, z - 1, "spruce_slab[type=bottom]");
        in.fill(x, 1, z + 1, x + 3, 1, z + 1, "spruce_slab[type=bottom]");
        for (int i = 0; i < 4; i++) {
            if (i == 1 && in.chance(0.5)) {
                in.put(x + i, 2, z, in.pick("flower_pot", "potted_dead_bush", "water_cauldron[level=1]"));
            } else {
                in.paper(x + i, 2, z);
            }
        }
    }

    /** El caldo sigue al fuego, y en la cámara cuelga lo de toda la semana menos lo del viernes. */
    private static void kitchen(Interior in) {
        for (int x = 210; x <= 221; x++) {
            for (int z = 167; z <= 176; z++) {
                in.ground(x, z, x, z, (x + z) % 2 == 0 ? "white_concrete" : "light_gray_concrete");
            }
        }
        in.ceiling(210, 167, 221, 176, CEILING, 0.05);
        // la olla: hierve sola
        in.fill(214, 1, 170, 217, 1, 173, "polished_blackstone");
        for (int x = 215; x <= 216; x++) {
            for (int z = 171; z <= 172; z++) {
                in.ground(x, z, x, z, "soul_sand");
                in.put(x, 1, z, "bubble_column[drag=false]");
            }
        }
        for (int x : new int[]{214, 217}) {
            for (int z : new int[]{170, 173}) {
                in.ground(x, z, x, z, "magma_block");
                in.put(x, 1, z, "polished_blackstone_wall[up=true]");
            }
        }
        in.put(216, 2, 170, "lightning_rod[facing=up]");
        in.put(214, 2, 172, "candle[candles=3,lit=true]");
        for (int x = 214; x <= 217; x++) {
            for (int z = 170; z <= 173; z++) {
                in.put(x, 4, z, x > 214 && x < 217 && z > 170 && z < 173 ? "iron_bars" : "polished_deepslate_slab[type=top]");
            }
        }
        // los fogones y la repisa, contra el comedor
        String[] range = {"smoker[facing=south,lit=true]", "smooth_quartz", "blast_furnace[facing=south,lit=false]", "smooth_quartz", "smoker[facing=south,lit=true]", "smooth_quartz",
                "smooth_quartz", "blast_furnace[facing=south,lit=true]"};
        for (int x = 210; x <= 217; x++) {
            in.put(x, 1, 167, range[x - 210]);
            in.put(x, 3, 167, "smooth_quartz_slab[type=bottom]");
        }
        in.put(210, 2, 167, "water_cauldron[level=3]");
        in.put(212, 2, 167, "cauldron");
        in.put(213, 2, 167, "potted_brown_mushroom");
        in.put(214, 2, 167, "water_cauldron[level=2]");
        in.put(216, 2, 167, "decorated_pot[facing=south]");
        in.put(217, 2, 167, "cauldron");
        // el fregadero
        for (int x = 213; x <= 220; x++) {
            in.put(x, 1, 176, x % 3 == 0 ? "water_cauldron[level=" + (x == 216 ? 3 : 1) + "]" : "smooth_quartz");
        }
        in.paper(214, 2, 176);
        in.paper(215, 2, 176);
        in.put(219, 2, 176, "decorated_pot[facing=north]");
        in.put(220, 2, 176, "flower_pot");
        in.sign(215, 3, 176, NORTH, "birch", "CALDO DEL PATIO", "40 l de agua", "del patio, juncos", "Sal, ninguna");
        in.sign(217, 3, 176, NORTH, "pale_oak", "Para uno.", "Servir a las 3.", "No mirarle", "mientras come.");
        // lo que echan
        in.put(210, 1, 169, "barrel[facing=up]");
        in.put(210, 1, 170, "mangrove_roots");
        in.put(210, 1, 171, "muddy_mangrove_roots");
        in.put(210, 2, 170, "dried_kelp_block");
        in.put(210, 1, 172, "dried_kelp_block");
        in.put(211, 1, 170, "potted_bamboo");
        in.sign(210, 3, 171, EAST, "birch", "Proveedor:", "patio interior", "Reparte solo", "");
        in.footprints(219, 167, 219, 172);
        in.footprints(220, 172, 224, 172);
        coldRoom(in);
    }

    private static void coldRoom(Interior in) {
        in.ground(222, 167, 228, 176, "white_concrete", "light_blue_terracotta", "white_concrete", "snow_block");
        for (int z = 167; z <= 176; z++) {
            boolean gap = z == 171 || z == 172;
            in.fill(222, gap ? 4 : 1, z, 222, 4, z, gap ? "iron_block" : "white_concrete");
            for (int h = 1; h <= 3; h++) {
                in.put(228, h, z, in.pick("snow_block", "barrel[facing=west]", "white_wool", "packed_ice"));
            }
        }
        in.fill(222, 1, 170, 222, 3, 170, "iron_block");
        in.fill(222, 1, 173, 222, 3, 173, "iron_block");
        // la puerta, que no cierra: alguien ha puesto una caja
        in.fill(221, 1, 170, 221, 2, 170, "iron_trapdoor[facing=south,half=bottom,open=true]");
        in.put(223, 1, 173, "barrel[facing=up]");
        in.ceiling(223, 167, 228, 176, "smooth_stone_slab", 0);
        in.put(224, 4, 171, "sea_lantern");
        String[] days = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes"};
        for (int i = 0; i < 5; i++) {
            int z = 167 + 2 * i;
            in.put(226, 4, z, "iron_chain[axis=y]");
            if (i < 4) {
                in.fill(226, 2, z, 226, 3, z, "white_wool");
            } else {
                in.put(226, 3, z, "iron_chain[axis=y]");
            }
            in.sign(i < 4 ? 225 : 227, i < 4 ? 3 : 2, z, WEST, i < 4 ? "birch" : "pale_oak", "", days[i], i < 4 ? "" : "(falta)", "");
        }
        in.sign(221, 2, 174, WEST, "birch", "CÁMARA", "4 grados", "No cerrar con", "nadie dentro");
        in.sign(221, 3, 168, WEST, "pale_oak", "Si llama desde", "dentro, no es", "que quiera", "salir.");
        in.put(223, 3, 176, "cobweb");
    }

    // ------------------------------------------------------------------ aulas

    /** Las goteras: llueve dentro, y los pupitres tienen el paraguas abierto. */
    private static void umbrellas(Interior in) {
        in.ground(214, 178, 228, 190, "oak_planks");
        in.ceiling(214, 178, 228, 190, CEILING, 0.1);
        in.board(217, 178, 223, 178, SOUTH, new String[]{"Turno de cubos", "Se vacían", "a las 3.", "A las 4, llenos."}, new String[]{"No es lluvia.", "Encima hay", "otra clase.", ""});
        umbrella(in, 217, 182, "red");
        umbrella(in, 222, 183, "yellow");
        umbrella(in, 226, 181, "blue");
        umbrella(in, 218, 187, "green");
        umbrella(in, 226, 187, "black");
        for (int[] c : new int[][]{{218, 182}, {223, 183}, {227, 181}, {219, 187}}) {
            in.desk(c[0], c[1]);
            in.chair(c[0], c[1] + 1, NORTH, "birch");
            in.paper(c[0], 2, c[1]);
        }
        // debajo del negro no hay pupitre
        in.ground(225, 186, 227, 188, "mud", MUD);
        in.put(227, 1, 187, "brown_carpet");
        // las goteras, y su cubo
        int[][] leaks = {{214, 181}, {220, 180}, {224, 185}, {220, 185}, {222, 188}, {215, 190}, {228, 184}, {224, 179}};
        for (int i = 0; i < leaks.length; i++) {
            int x = leaks[i][0];
            int z = leaks[i][1];
            in.put(x, 4, z, "pointed_dripstone[thickness=tip,vertical_direction=down]");
            in.ground(x - 1, z - 1, x + 1, z + 1, "dark_oak_planks", "oak_planks", "dark_oak_planks");
            if (i == 4) {
                in.ground(x - 1, z, x + 1, z, "mud");
            } else {
                in.put(x, 1, z, "water_cauldron[level=" + (1 + i % 3) + "]");
            }
        }
        for (int[] c : new int[][]{{216, 179}, {223, 181}, {219, 189}, {227, 184}, {215, 187}}) {
            in.put(c[0], 4, c[1], "hanging_roots");
        }
        in.sign(228, 2, 189, WEST, "birch", "Abrirlo dentro", "trae mala", "suerte. Cerrarlo,", "peor.");
        in.sign(214, 2, 188, EAST, "pale_oak", "El negro no es", "de nadie. No os", "pongáis debajo.", "");
        in.books(214, 1, 179, EAST);
        in.books(214, 2, 179, EAST);
        in.pile(228, 190, 2);
        in.pile(227, 190, 2);
    }

    /** Un paraguas abierto de tres por tres, clavado al lado de su pupitre. */
    private static void umbrella(Interior in, int x, int z, String color) {
        in.fill(x, 1, z, x, 2, z, "dark_oak_fence");
        in.fill(x - 1, 3, z - 1, x + 1, 3, z + 1, color + "_carpet");
    }

    /** El castigo: las ventanas tapiadas y una sola frase escrita en todas las paredes. */
    private static void punishment(Interior in) {
        in.ground(214, 192, 228, 205, "oak_planks", "oak_planks", "spruce_planks");
        in.ceiling(214, 192, 228, 205, CEILING, 0.06);
        String[] line = {"No miraré por", "la ventana. No", "miraré por la", "ventana. No"};
        in.board(215, 192, 226, 192, SOUTH);
        in.board(214, 194, 214, 196, EAST);
        in.board(214, 200, 214, 204, EAST);
        for (int h = 2; h <= 3; h++) {
            for (int x = 216; x <= 226; x++) {
                in.sign(x, h, 193, SOUTH, "dark_oak", line);
            }
            for (int z = 194; z <= 204; z++) {
                if (z < 197 || z > 199) {
                    in.sign(215, h, z, EAST, "dark_oak", z == 200 && h == 2 ? new String[]{"ventana. Miré", "por la ventana.", "", "Miró."} : line);
                }
            }
        }
        // las tablas, y por dónde miró
        for (int z = 193; z <= 205; z++) {
            for (int h = 1; h <= 3; h++) {
                if (z != 199 && (h != 2 || in.chance(0.85))) {
                    in.put(228, h, z, plank(in, h, "z"));
                }
            }
        }
        for (int x = 216; x <= 227; x++) {
            for (int h = 1; h <= 3; h++) {
                if (h != 2 || in.chance(0.85)) {
                    in.put(x, h, 205, plank(in, h, "x"));
                }
            }
        }
        in.put(228, 1, 199, "spruce_slab[type=bottom]");
        in.put(226, 1, 202, "spruce_slab[type=bottom]");
        in.put(227, 1, 201, "stripped_spruce_log[axis=x]");
        in.chair(227, 199, EAST, "birch");
        in.sign(227, 2, 197, WEST, "pale_oak", "Está en el patio.", "Me ha dicho", "adiós con", "las dos.");
        // el único pupitre que queda, y lo que lleva escrito
        in.desk(221, 198);
        in.chair(221, 199, NORTH, "birch");
        in.candles(221, 2, 198, "", 1, true);
        for (int[] c : new int[][]{{219, 197}, {220, 199}, {222, 197}, {223, 199}, {220, 201}, {222, 200}, {218, 199}, {224, 197}, {221, 196}, {219, 195}, {223, 202}, {217, 201}}) {
            in.paper(c[0], 1, c[1]);
        }
        in.desk(222, 198);
        in.paper(222, 2, 198);
        in.pile(216, 204, 2);
        in.pile(217, 204, 3);
        in.pile(218, 204, 2);
        in.pile(216, 203, 1);
    }

    private static String plank(Interior in, int h, String axis) {
        return h == 2 ? "stripped_spruce_log[axis=" + axis + "]" : in.pick("spruce_planks", "stripped_spruce_log[axis=" + axis + "]", "spruce_planks");
    }

    /** El guardarropa de la fiesta: los abrigos siguen colgados, y debajo de uno hay piernas. */
    private static void cloakroom(Interior in) {
        in.ground(172, 159, 183, 169, "oak_planks");
        in.ground(179, 159, 179, 169, LINE);
        in.ceiling(172, 159, 183, 169, CEILING, 0.05);
        String[] coats = {"gray", "brown", "blue", "green", "red", "black", "light_gray", "cyan"};
        for (int x : new int[]{174, 177, 181}) {
            in.fill(x, 3, 161, x, 3, 167, "stripped_dark_oak_log[axis=z]");
            for (int z : new int[]{161, 167}) {
                in.fill(x, 1, z, x, 2, z, "dark_oak_fence");
            }
            for (int z = 161; z <= 167; z++) {
                boolean his = x == 177 && (z == 164 || z == 165);
                if (his || in.chance(0.85)) {
                    in.put(x - 1, 3, z, (his ? "black" : in.pick(coats)) + "_wall_banner[facing=west]");
                }
                if (his || in.chance(0.85)) {
                    in.put(x + 1, 3, z, (his ? "black" : in.pick(coats)) + "_wall_banner[facing=east]");
                }
            }
        }
        // el que no es un abrigo: por debajo se le ven las piernas
        in.fill(177, 1, 164, 177, 2, 165, "polished_blackstone_wall[up=true]");
        in.ground(176, 163, 178, 166, "mud", MUD);
        // el mostrador de las fichas
        in.fill(182, 1, 159, 183, 1, 159, "dark_oak_planks");
        in.put(183, 1, 160, "dark_oak_planks");
        in.put(183, 2, 159, "yellow_candle[candles=2,lit=true]");
        in.put(182, 2, 159, "bell[attachment=floor,facing=south]");
        in.paper(183, 2, 160);
        in.sign(181, 2, 159, SOUTH, "birch", "GUARDARROPA", "de la fiesta", "24 perchas", "25 abrigos");
        in.sign(177, 2, 169, NORTH, "pale_oak", "Coged el vuestro.", "Si no tiene", "ficha, no es", "un abrigo.");
        in.fill(173, 1, 169, 175, 1, 169, "spruce_slab[type=bottom]");
        in.fill(172, 1, 159, 175, 1, 159, "spruce_slab[type=bottom]");
        in.put(183, 1, 169, "barrel[facing=up]");
        in.put(183, 2, 169, "red_carpet");
        in.put(172, 3, 159, "cobweb");
    }

    /** Los aseos: alguien ha tapado los espejos, todos menos uno. */
    private static void toilets(Interior in) {
        in.ground(174, 184, 179, 187, "white_concrete", "light_blue_concrete", "light_gray_concrete");
        in.ceiling(174, 184, 179, 187, CEILING, 0.05);
        for (int x = 174; x <= 179; x++) {
            in.put(x, 1, 187, x % 2 == 0 ? "water_cauldron[level=3]" : "smooth_quartz");
            if (x == 176) {
                in.put(x, 2, 187, "light_blue_stained_glass_pane[east=true,west=true]");
                in.put(x, 3, 187, "light_blue_stained_glass_pane[east=true,west=true]");
            } else if (x != 177) {
                in.put(x, 3, 187, "white_wall_banner[facing=north]");
            }
        }
        in.sign(177, 2, 187, NORTH, "pale_oak", "Tapad este", "también.", "Llega un poco", "tarde.");
        in.fill(178, 1, 185, 179, 2, 185, "smooth_quartz");
        in.door(178, 184, "warped_door", EAST, false);
        in.chair(179, 184, WEST, "smooth_quartz");
        in.put(179, 2, 184, "smooth_quartz_slab[type=bottom]");
        in.sign(174, 2, 185, EAST, "birch", "Lávese las", "manos. Todas.", "", "");
        in.put(174, 1, 184, "barrel[facing=up]");
        in.put(174, 2, 184, "white_candle[candles=2]");
    }
}
