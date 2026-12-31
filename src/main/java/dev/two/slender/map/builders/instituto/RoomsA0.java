package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

import dev.two.slender.map.builders.instituto.Interior.Side;

/**
 * Edificio A, planta baja (1.22): cada sala cuenta una sola cosa de la noche en que se fueron todos. Coordenadas del plano
 * (InstitutoLayout.ROOMS da las paredes de cada una). Puro.
 */
final class RoomsA0 {
    private static final String TILE = "waxed_oxidized_cut_copper";
    private static final String CEILING = "smooth_quartz_slab";
    private static final String MUD = "packed_mud";

    private RoomsA0() {
    }

    static void furnish(Interior in) {
        in.walls(TILE);
        corridors(in);
        hall(in);
        teachers(in);
        exam(in);
        barricade(in);
        circle(in);
        toilets(in);
        headmaster(in);
        drawings(in);
        lagoon(in);
        cafe(in);
        janitor(in);
        cleaning(in);
        squat(in);
        sunken(in);
        audience(in);
        class1958(in);
        storage(in);
    }

    // ------------------------------------------------------------------ pasillos y entrada

    private static void corridors(Interior in) {
        in.ground(73, 167, 131, 169, "polished_andesite", "polished_andesite", "andesite");
        in.ground(98, 170, 100, 199, "polished_andesite", "polished_andesite", "andesite");
        in.ground(113, 170, 119, 190, "polished_andesite", "polished_andesite", "andesite");
        in.ground(98, 210, 100, 244, "polished_andesite", "polished_andesite", "andesite");
        in.ceiling(73, 167, 131, 169, CEILING, 0.06);
        in.ceiling(98, 170, 100, 199, CEILING, 0.06);
        in.ceiling(113, 170, 119, 190, CEILING, 0.1);
        in.ceiling(98, 211, 99, 244, CEILING, 0.08);
        in.lockers(73, 169, 96, 169, NORTH);
        in.lockers(102, 169, 111, 169, NORTH);
        in.lockers(121, 169, 131, 169, NORTH);
        in.lockers(96, 167, 101, 167, SOUTH);
        in.lockers(107, 167, 111, 167, SOUTH);
        in.lockers(98, 172, 98, 190, EAST);
        in.lockers(98, 212, 98, 217, EAST);
        in.lockers(98, 222, 98, 233, EAST);
        // el techo caído, con los cables colgando
        for (int[] c : new int[][]{{119, 168}, {120, 167}, {98, 188}, {115, 176}}) {
            in.put(c[0], 1, c[1], CEILING + "[type=bottom]");
            in.put(c[0], 4, c[1], "iron_chain[axis=y]");
        }
        in.put(99, 3, 196, "cobweb");
        in.put(73, 3, 167, "cobweb");
        // el carro de la limpieza, a medio pasillo, y el cartel de suelo mojado
        in.put(129, 1, 167, "water_cauldron[level=2]");
        in.put(130, 1, 167, "barrel[facing=up]");
        in.put(130, 2, 167, "lightning_rod[facing=up]");
        in.put(123, 1, 167, "yellow_banner[rotation=8]");
        // la zona ancha de la calle: bancos, tablón y la máquina
        in.fill(119, 1, 172, 119, 1, 177, "spruce_slab[type=bottom]");
        in.fill(113, 1, 184, 113, 1, 188, "spruce_slab[type=bottom]");
        in.sign(113, 2, 174, EAST, "birch", "Reunión de", "padres: jueves", "Es obligatorio", "volver.");
        in.sign(113, 2, 176, EAST, "pale_oak", "PERDIDO:", "1º B entero.", "", "Razón: conserje");
        in.sign(113, 3, 175, EAST, "birch", "Se ruega no", "abrir después", "de las 22:40", "");
        in.put(119, 1, 189, "red_concrete");
        in.put(119, 2, 189, "red_concrete");
        in.put(119, 3, 189, "red_concrete");
        in.put(119, 1, 188, "red_concrete");
        in.put(119, 2, 188, "sea_lantern");
        in.put(119, 3, 188, "red_concrete");
        in.put(113, 1, 182, "potted_dead_bush");
        // alguien ha entrado de la calle con barro hasta los tobillos, y va hacia el fondo
        in.footprints(116, 189, 116, 169);
        in.footprints(114, 168, 100, 168);
        in.footprints(99, 170, 99, 209);
        in.footprints(98, 211, 98, 235);
    }

    private static void hall(Interior in) {
        in.ground(86, 192, 100, 199, "smooth_stone", "polished_andesite");
        in.ground(77, 200, 100, 210, "smooth_stone", "polished_andesite");
        in.ceiling(86, 192, 97, 199, CEILING, 0.05);
        in.ceiling(77, 200, 100, 210, CEILING, 0.05);
        // el escudo del centro: la laguna y su campana
        for (int x = 84; x <= 92; x++) {
            for (int z = 201; z <= 209; z++) {
                double d = Math.hypot(x - 88, z - 205);
                if (d < 4.4) {
                    in.ground(x, z, x, z, d > 3.4 ? "yellow_terracotta" : z > 206 ? "cyan_concrete" : "blue_concrete");
                }
            }
        }
        for (int[] c : new int[][]{{88, 203}, {87, 204}, {88, 204}, {89, 204}, {87, 205}, {88, 205}, {89, 205}, {86, 206}, {87, 206}, {88, 206}, {89, 206}, {90, 206}, {88, 207}}) {
            in.ground(c[0], c[1], c[0], c[1], "yellow_concrete");
        }
        // la réplica de la campana, en su marco: suena si alguien la toca
        in.fill(92, 1, 194, 92, 3, 194, "stripped_dark_oak_log[axis=y]");
        in.fill(96, 1, 194, 96, 3, 194, "stripped_dark_oak_log[axis=y]");
        in.fill(93, 3, 194, 95, 3, 194, "stripped_dark_oak_log[axis=x]");
        in.put(94, 2, 194, "bell[attachment=ceiling,facing=south]");
        in.put(94, 1, 194, "polished_andesite_slab[type=bottom]");
        in.sign(92, 2, 195, SOUTH, "dark_oak", "Campana de", "Antioquía.", "Réplica. La otra", "sigue abajo.");
        // vitrina de trofeos
        for (int x = 79; x <= 84; x++) {
            in.put(x, 1, 200, "dark_oak_planks");
            in.put(x, 2, 200, in.pick("yellow_candle[candles=1]", "heavy_core", "yellow_candle[candles=3]", "decorated_pot[facing=south]"));
        }
        in.sign(82, 3, 200, SOUTH, "dark_oak", "Curso 57-58", "Primer premio", "de redacción:", "«El agua»");
        // bancos, plantas secas, felpudo y paragüero
        in.fill(79, 1, 210, 84, 1, 210, "spruce_slab[type=bottom]");
        in.fill(89, 1, 210, 94, 1, 210, "spruce_slab[type=bottom]");
        for (int[] c : new int[][]{{78, 210}, {86, 210}, {96, 210}, {86, 193}}) {
            in.put(c[0], 1, c[1], "decorated_pot[facing=north]");
            in.put(c[0], 2, c[1], "dead_bush");
        }
        in.fill(77, 1, 205, 79, 1, 206, "gray_carpet");
        in.sign(77, 3, 203, EAST, "dark_oak", "IES LAGOA", "DE ANTELA", "Bienvenidos", "a casa");
        in.put(87, 1, 192, "loom[facing=south]");
        in.put(88, 1, 192, "loom[facing=south]");
        in.sign(87, 3, 192, SOUTH, "birch", "SECRETARÍA", "está en el", "edificio C", "");
        in.sign(89, 2, 192, SOUTH, "pale_oak", "El reloj se", "para a las 3.", "No lo arreglen", "más.");
    }

    // ------------------------------------------------------------------ ala norte

    /** La reunión que no acabó: las tazas puestas y la silla de la cabecera por el suelo. */
    private static void teachers(Interior in) {
        in.ground(73, 139, 86, 165, "spruce_planks");
        in.ceiling(73, 139, 86, 165, CEILING, 0.03);
        in.table(79, 144, 81, 156, "dark_oak");
        for (int z = 144; z <= 156; z += 2) {
            in.chair(78, z, EAST, "dark_oak");
            in.chair(82, z, WEST, "dark_oak");
            in.put(79, 2, z, "flower_pot");
            in.put(81, 2, z, z == 150 ? "potted_wither_rose" : "flower_pot");
            in.paper(80, 2, z);
        }
        in.stairs(80, 1, 142, WEST, "dark_oak", true);
        in.chair(80, 158, NORTH, "dark_oak");
        in.put(80, 2, 145, "candle[candles=1]");
        // casilleros, uno por profesor, y el tablón
        for (int z = 140; z <= 148; z++) {
            for (int h = 1; h <= 3; h++) {
                in.books(86, h, z, WEST);
            }
        }
        in.sign(85, 2, 144, WEST, "pale_oak", "Orden del día:", "1. El agua", "2. Las faltas", "3. Quién abre");
        for (int z = 156; z <= 163; z++) {
            in.put(86, 1, z, "barrel[facing=west]");
        }
        in.put(86, 2, 157, "potted_dead_bush");
        in.put(86, 2, 160, "daylight_detector");
        in.paper(86, 2, 161);
        in.sign(86, 2, 154, WEST, "birch", "Guardias:", "lunes, Lamas", "martes, Lamas", "siempre Lamas");
        // rincón del café
        for (int x = 83; x <= 85; x++) {
            in.put(x, 1, 165, "smooth_quartz");
        }
        in.put(83, 2, 165, "smoker[facing=north,lit=false]");
        in.put(84, 2, 165, "flower_pot");
        in.put(85, 2, 165, "water_cauldron[level=1]");
        // sofás bajo las ventanas
        for (int z = 141; z <= 146; z++) {
            in.chair(73, z, EAST, "waxed_weathered_cut_copper");
        }
        for (int z = 151; z <= 156; z++) {
            in.chair(73, z, EAST, "waxed_weathered_cut_copper");
        }
        in.table(75, 142, 75, 144, "spruce");
        in.table(75, 152, 75, 154, "spruce");
        in.paper(75, 2, 143);
        in.put(75, 2, 153, "brown_candle[candles=2]");
        in.put(73, 1, 148, "decorated_pot[facing=east]");
        in.put(73, 2, 148, "dead_bush");
        // la fotocopiadora sigue sacando la misma hoja
        in.put(74, 1, 162, "smooth_quartz");
        in.put(75, 1, 162, "smooth_quartz");
        in.put(74, 2, 162, "daylight_detector");
        for (int[] c : new int[][]{{76, 162}, {76, 163}, {77, 161}, {75, 164}, {78, 163}, {74, 163}, {76, 160}}) {
            in.paper(c[0], 1, c[1]);
        }
        in.sign(74, 1, 161, NORTH, "pale_oak", "NO TIENE CARA", "NO TIENE CARA", "NO TIENE CARA", "NO TIENE CARA");
    }

    /** El examen: un folio en cada pupitre, y uno solo girado hacia la puerta. */
    private static void exam(Interior in) {
        in.ground(88, 146, 97, 165, "oak_planks");
        in.ceiling(88, 146, 97, 165, CEILING, 0.03);
        in.board(89, 146, 96, 146, SOUTH, new String[]{"EXAMEN FINAL", "Tema único:", "¿quién falta?", ""}, new String[]{"Empieza: 22:40", "Termina:", "", ""});
        in.desk(96, 149);
        in.desk(97, 149);
        in.chair(97, 148, SOUTH, "birch");
        in.paper(96, 2, 149);
        in.candles(97, 2, 149, "", 1, false);
        for (int z = 151; z <= 160; z += 3) {
            for (int x : new int[]{89, 91, 94, 96}) {
                boolean odd = x == 94 && z == 160;
                in.desk(x, z);
                in.chair(x, odd ? z - 1 : z + 1, odd ? SOUTH : NORTH, "birch");
                if (odd) {
                    in.put(x, 2, z, "black_carpet");
                } else {
                    in.paper(x, 2, z);
                }
            }
        }
        for (int z = 147; z <= 163; z += 4) {
            in.put(88, 1, z, "birch_slab[type=bottom]");
            in.put(88, 2, z, "brown_carpet");
        }
        in.sign(97, 2, 155, WEST, "pale_oak", "Se han", "presentado: 23", "Han salido: 22", "");
        in.sign(88, 3, 163, EAST, "birch", "Prohibido", "levantar", "la cabeza", "");
    }

    /** La barricada: todos los pupitres contra la puerta. Alguien no quería que entrasen. */
    private static void barricade(Interior in) {
        in.ground(99, 146, 108, 165, "oak_planks", "oak_planks", "oak_planks", "spruce_planks");
        in.ceiling(99, 146, 108, 165, CEILING, 0.12);
        in.board(100, 146, 107, 146, SOUTH, new String[]{"NO ABRÁIS", "NO ABRÁIS", "NO ABRÁIS", ""}, new String[]{"NO ES XOSÉ", "", "", ""});
        for (int x = 99; x <= 106; x++) {
            in.pile(x, 161, 3);
            in.pile(x, 160, x % 3 == 0 ? 2 : 3);
            in.pile(x, 159, x % 2);
        }
        in.pile(99, 164, 3);
        in.pile(100, 164, 2);
        in.pile(99, 165, 3);
        in.pile(100, 165, 3);
        in.pile(107, 165, 2);
        in.pile(108, 165, 3);
        in.pile(108, 157, 2);
        in.pile(107, 156, 1);
        // las marcas de haber arrastrado los muebles
        for (int x = 100; x <= 106; x += 2) {
            in.ground(x, 150, x, 158, "stripped_oak_log[axis=z]", "oak_planks");
        }
        // el rincón donde aguantaron
        in.fill(99, 1, 148, 101, 1, 149, "gray_carpet");
        in.put(99, 1, 151, "brown_carpet");
        in.put(100, 1, 151, "white_carpet");
        in.candles(102, 1, 148, "", 3, false);
        in.candles(99, 1, 153, "", 1, false);
        in.put(103, 1, 149, "light_gray_candle[candles=2]");
        in.sign(99, 2, 150, EAST, "pale_oak", "Llama con los", "nudillos. Tres", "veces. Siempre", "tres.");
        in.sign(108, 2, 151, WEST, "pale_oak", "Hemos contado", "y sobra uno.", "", "");
        in.desk(107, 149);
        in.stairs(107, 2, 149, SOUTH, "birch", true);
    }

    /** El corro: sillas alrededor de unas velas encendidas, y una en medio. */
    private static void circle(Interior in) {
        in.ground(110, 145, 119, 165, "oak_planks");
        in.ceiling(110, 145, 119, 165, CEILING, 0.05);
        in.board(111, 146, 118, 146, SOUTH, new String[]{"¿Hay alguien?", "", "SÍ", ""}, new String[]{"¿Cuántos sois?", "", "CONTIGO, 9", ""});
        for (int x = 110; x <= 119; x++) {
            for (int z = 148; z <= 160; z++) {
                double d = Math.hypot(x - 114.5, z - 154);
                if (d >= 2.4 && d < 3.2) {
                    in.ground(x, z, x, z, "black_concrete");
                }
            }
        }
        int[][] seats = {{114, 149}, {117, 150}, {119, 153}, {118, 157}, {115, 159}, {112, 158}, {110, 155}, {111, 151}};
        for (int[] s : seats) {
            double dx = 114.5 - s[0];
            double dz = 154 - s[1];
            Side look = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? EAST : WEST : dz > 0 ? SOUTH : NORTH;
            in.chair(s[0], s[1], look, "birch");
        }
        int[][] lit = {{113, 152}, {116, 152}, {117, 154}, {116, 156}, {113, 156}, {112, 154}};
        for (int[] c : lit) {
            in.candles(c[0], 1, c[1], in.pick("", "", "red_"), 1 + in.rnd.nextInt(4), true);
        }
        in.chair(114, 154, SOUTH, "dark_oak");
        // los pupitres, apartados y con las sillas encima
        for (int z = 161; z <= 165; z++) {
            for (int x : new int[]{110, 111, 118, 119}) {
                in.desk(x, z);
                if (in.chance(0.7)) {
                    in.stairs(x, 2, z, x < 114 ? WEST : EAST, "birch", true);
                }
            }
        }
        in.sign(119, 2, 159, WEST, "pale_oak", "Reglas:", "1. No soltarse", "2. No mirar al", "del centro");
    }

    /** Los aseos: cinco cabinas, y en la última el suelo es barro. */
    private static void toilets(Interior in) {
        for (int x = 121; x <= 131; x++) {
            for (int z = 145; z <= 165; z++) {
                in.ground(x, z, x, z, (x + z) % 2 == 0 ? "white_concrete" : "light_gray_concrete");
            }
        }
        in.ceiling(121, 145, 131, 165, CEILING, 0.08);
        for (int k = 0; k < 5; k++) {
            int z = 146 + 3 * k;
            in.fill(129, 1, z - 1, 131, 2, z - 1, "smooth_quartz");
            in.fill(129, 1, z + 1, 129, 2, z + 1, "smooth_quartz");
            in.door(129, z, "warped_door", EAST, k == 3);
            in.chair(131, z, WEST, "smooth_quartz");
            in.put(131, 2, z, "smooth_quartz_slab[type=bottom]");
            in.paper(130, 1, z + 1);
        }
        in.fill(129, 1, 160, 131, 2, 160, "smooth_quartz");
        // la última cabina
        in.ground(129, 146, 131, 147, "mud", "mud", "muddy_mangrove_roots");
        in.put(131, 1, 147, "mangrove_roots");
        in.put(131, 3, 147, "cobweb");
        in.ground(127, 145, 128, 148, "mud", MUD, "light_gray_concrete");
        in.footprints(127, 149, 127, 163);
        in.sign(128, 2, 147, WEST, "pale_oak", "OCUPADO", "desde el 12", "de junio", "");
        // lavabos y espejos
        for (int z = 147; z <= 159; z++) {
            in.put(121, 1, z, z % 2 == 0 ? "water_cauldron[level=" + (z == 152 ? 3 : 1) + "]" : "smooth_quartz");
            if (z != 152 && z != 153) {
                in.put(121, 2, z, (z == 157 ? "black" : "light_blue") + "_stained_glass_pane[north=true,south=true]");
                in.put(121, 3, z, (z == 157 ? "black" : "light_blue") + "_stained_glass_pane[north=true,south=true]");
            }
        }
        in.ground(122, 151, 123, 153, "light_blue_concrete", "light_gray_concrete");
        in.sign(121, 2, 162, EAST, "birch", "Cierren bien", "los grifos.", "Si sale barro,", "salgan ustedes");
        in.put(131, 1, 164, "barrel[facing=up]");
        in.put(131, 1, 162, "cauldron");
        in.put(131, 2, 164, "white_candle[candles=2]");
        in.put(121, 1, 165, "smooth_quartz");
        in.put(121, 2, 165, "white_wool");
    }

    // ------------------------------------------------------------------ en medio

    /** Dirección: sala de espera, cristalera y el sillón del director de espaldas. */
    private static void headmaster(Interior in) {
        in.ground(73, 171, 86, 179, "oak_planks");
        in.ground(73, 180, 86, 190, "dark_oak_planks");
        in.ceiling(73, 171, 86, 190, CEILING, 0.02);
        for (int z = 173; z <= 177; z++) {
            in.chair(73, z, EAST, "red_nether_brick");
        }
        in.put(73, 1, 172, "decorated_pot[facing=east]");
        in.put(73, 2, 172, "dead_bush");
        in.table(75, 174, 75, 176, "dark_oak");
        in.paper(75, 2, 175);
        in.table(83, 172, 83, 176, "dark_oak");
        in.table(84, 176, 86, 176, "dark_oak");
        in.chair(84, 174, WEST, "dark_oak");
        in.put(83, 2, 174, "repeater[facing=west,delay=2]");
        in.put(83, 2, 173, "black_candle[candles=1]");
        in.paper(83, 2, 175);
        in.paper(85, 2, 176);
        in.sign(82, 1, 174, WEST, "dark_oak", "Espere sentado", "hasta que oiga", "su nombre", "tres veces");
        // la cristalera
        for (int x = 73; x <= 86; x++) {
            if (x != 79 && x != 80 && x != 81) {
                in.put(x, 1, 179, "dark_oak_planks");
                in.fill(x, 2, 179, x, 3, 179, x == 77 ? "air" : "light_gray_stained_glass_pane[east=true,west=true]");
            }
        }
        in.sign(82, 1, 178, NORTH, "dark_oak", "DIRECTOR", "", "Llame antes", "");
        // el despacho
        in.fill(76, 1, 182, 84, 1, 188, "red_carpet");
        in.table(77, 185, 83, 185, "dark_oak");
        in.put(77, 1, 186, "dark_oak_planks");
        in.put(83, 1, 186, "dark_oak_planks");
        in.chair(80, 187, SOUTH, "dark_oak");
        in.put(78, 2, 185, "lantern[hanging=false]");
        in.paper(80, 2, 185);
        in.paper(81, 2, 185);
        in.put(82, 2, 185, "skeleton_skull[rotation=0]");
        in.chair(79, 183, SOUTH, "red_nether_brick");
        in.chair(82, 183, SOUTH, "red_nether_brick");
        for (int z = 181; z <= 189; z++) {
            for (int h = 1; h <= 3; h++) {
                if (z % 4 == 0) {
                    in.put(86, h, z, "dark_oak_planks");
                } else {
                    in.books(86, h, z, WEST);
                }
            }
        }
        // los directores, y el que falta
        String[][] names = {{"D. Amaro Rei", "1941 - 1949"}, {"D. Lois Outes", "1949 - 1956"}, {"D. Brais Seoane", "1956 - 1958"}, {"", "1958 -"}};
        for (int i = 0; i < names.length; i++) {
            in.sign(73, 3, 181 + 2 * i, EAST, "dark_oak", "", names[i][0], names[i][1], "");
            in.put(73, 1, 181 + 2 * i, "dark_oak_slab[type=bottom]");
        }
        // la caja fuerte, abierta: dentro solo hay barro
        in.fill(73, 1, 189, 74, 2, 190, "iron_block");
        in.put(75, 1, 190, "mud");
        in.put(75, 1, 189, "brown_carpet");
        in.put(74, 3, 190, "lever[face=floor,facing=north]");
        in.sign(75, 2, 190, NORTH, "pale_oak", "Actas de 1958.", "No secar.", "", "");
    }

    /** Los dibujos: la misma figura alta en todas las paredes. */
    private static void drawings(Interior in) {
        in.ground(88, 171, 96, 190, "oak_planks");
        in.ceiling(88, 171, 96, 190, CEILING, 0.03);
        for (int z = 173; z <= 188; z += 3) {
            figure(in, 88, z, EAST);
            figure(in, 96, z + 1, WEST);
        }
        for (int x = 90; x <= 95; x += 2) {
            figure(in, x, 190, NORTH);
        }
        String[] colors = {"red_", "blue_", "yellow_", "green_", "black_", "orange_"};
        for (int[] t : new int[][]{{90, 175}, {93, 175}, {90, 180}, {93, 180}, {90, 185}, {93, 185}}) {
            for (int x = t[0]; x <= t[0] + 1; x++) {
                in.desk(x, t[1]);
                in.chair(x, t[1] - 1, SOUTH, "birch");
                in.chair(x, t[1] + 1, NORTH, "birch");
            }
            in.paper(t[0], 2, t[1]);
            in.put(t[0] + 1, 2, t[1], in.pick(colors) + "candle[candles=" + (2 + in.rnd.nextInt(3)) + "]");
        }
        in.sign(89, 3, 171, SOUTH, "birch", "Hoy dibujamos:", "«Quien me lleva", "a casa»", "");
        in.sign(95, 3, 171, SOUTH, "pale_oak", "Todos han", "dibujado al", "mismo.", "");
        in.books(95, 1, 171, SOUTH);
        in.books(96, 1, 171, SOUTH);
    }

    /** Una figura colgada de la pared: la cabeza blanca y el cuerpo negro. */
    private static void figure(Interior in, int x, int z, Side face) {
        if (in.free(x, z)) {
            in.put(x, 3, z, "skeleton_wall_skull[facing=" + face.key() + "]");
            in.put(x, 2, z, "black_wall_banner[facing=" + face.key() + "]");
            in.put(x, 1, z, "black_wall_banner[facing=" + face.key() + "]");
        }
    }

    /** La maqueta de la laguna, como era antes de 1958, con su campana. */
    private static void lagoon(Interior in) {
        in.ground(102, 171, 111, 190, "oak_planks");
        in.ceiling(102, 171, 111, 190, CEILING, 0.03);
        for (int x = 104; x <= 109; x++) {
            for (int z = 175; z <= 185; z++) {
                boolean edge = x == 104 || x == 109 || z == 175 || z == 185;
                double d = Math.hypot((x - 106.5) / 2.2, (z - 180) / 4.6);
                in.put(x, 1, z, edge ? "stripped_spruce_wood" : d < 0.55 ? "blue_concrete" : d < 0.95 ? "cyan_concrete" : in.pick("moss_block", "mud", "moss_block"));
                if (!edge && d >= 0.95) {
                    in.put(x, 2, z, in.pick("short_grass", "short_grass", "fern", "heavy_core", "moss_carpet"));
                }
            }
        }
        in.put(106, 2, 180, "bell[attachment=floor,facing=north]");
        in.put(107, 2, 178, "lily_pad");
        in.put(106, 2, 183, "lily_pad");
        in.board(103, 190, 110, 190, NORTH, new String[]{"1956", "Empiezan los", "canales", ""}, new String[]{"1958", "La laguna se", "seca", ""}, new String[]{"1958", "Se oye la", "campana", ""});
        in.sign(111, 2, 176, WEST, "birch", "Laguna de", "Antela. Lo de", "abajo no sale", "en los mapas.");
        in.sign(111, 2, 181, WEST, "birch", "Escala 1:1000", "La figura de la", "orilla no es", "nuestra.");
        in.put(105, 2, 176, "black_candle[candles=1]");
        for (int z = 178; z <= 184; z += 3) {
            in.chair(102, z, EAST, "birch");
        }
        in.pile(111, 189, 2);
        in.pile(110, 188, 1);
        in.books(102, 1, 189, EAST);
        in.books(102, 2, 189, EAST);
        in.books(102, 1, 188, EAST);
        in.put(102, 2, 188, "decorated_pot[facing=east]");
    }

    /** La cafetería: una tarta con la vela encendida y una silla apartada. */
    private static void cafe(Interior in) {
        in.ground(121, 171, 131, 190, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ceiling(121, 171, 131, 190, CEILING, 0.05);
        // la barra
        in.fill(128, 1, 173, 128, 1, 185, "stripped_dark_oak_wood");
        in.fill(128, 2, 173, 128, 2, 185, "polished_andesite_slab[type=bottom]");
        for (int z = 174; z <= 184; z += 2) {
            in.put(127, 1, z, "spruce_fence");
        }
        for (int z = 173; z <= 187; z++) {
            in.put(131, 1, z, z % 3 == 0 ? "barrel[facing=west]" : "smooth_quartz");
            if (z % 3 != 0) {
                in.put(131, 2, z, in.pick("brewing_stand", "flower_pot", "green_candle[candles=4]", "flower_pot"));
            }
            in.put(131, 3, z, "spruce_slab[type=bottom]");
        }
        in.put(131, 2, 183, "smoker[facing=west,lit=false]");
        in.put(131, 2, 174, "water_cauldron[level=3]");
        in.sign(130, 3, 179, WEST, "dark_oak", "MENÚ DEL DÍA", "Caldo", "Pan", "Barro");
        // mesas
        for (int[] t : new int[][]{{123, 174}, {123, 178}, {123, 188}, {126, 188}}) {
            in.put(t[0], 1, t[1], "dark_oak_fence");
            in.put(t[0], 2, t[1], "brown_carpet");
            for (Side s : Side.values()) {
                if (in.free(t[0] + s.dx, t[1] + s.dz) && in.chance(0.75)) {
                    in.chair(t[0] + s.dx, t[1] + s.dz, s.back(), "dark_oak");
                }
            }
        }
        // la única mesa puesta
        in.table(123, 184, 124, 184, "dark_oak");
        in.put(123, 2, 184, "candle_cake[lit=true]");
        in.paper(124, 2, 184);
        in.chair(122, 183, SOUTH, "dark_oak");
        in.sign(121, 2, 184, EAST, "pale_oak", "FELICIDADES,", "XOSÉ", "", "Sopla tú.");
        // la máquina, que todavía da luz
        in.fill(121, 1, 189, 122, 1, 190, "light_blue_concrete");
        in.put(121, 2, 190, "light_blue_concrete");
        in.put(122, 2, 190, "light_blue_concrete");
        in.put(121, 2, 189, "sea_lantern");
        in.put(122, 2, 189, "sea_lantern");
        in.fill(121, 3, 189, 122, 3, 190, "light_blue_concrete");
        in.put(130, 1, 189, "brown_mushroom");
        in.put(131, 1, 190, "red_mushroom");
    }

    /** El cuarto de Xosé: catre, llaves, monitores y la hoja de rondas. */
    private static void janitor(Interior in) {
        in.ground(77, 192, 84, 198, "spruce_planks");
        in.ceiling(77, 192, 84, 198, CEILING, 0);
        in.put(77, 1, 192, "gray_bed[facing=west,part=head]");
        in.put(78, 1, 192, "gray_bed[facing=west,part=foot]");
        for (int x = 80; x <= 84; x++) {
            in.put(x, 1, 192, "barrel[facing=south]");
            in.put(x, 2, 192, "dark_oak_planks");
            in.put(x, 3, 192, "dark_oak_planks");
            if (x != 82) {
                in.put(x, 2, 193, "tripwire_hook[facing=south]");
            }
            in.put(x, 3, 193, "tripwire_hook[facing=south]");
        }
        in.sign(82, 2, 193, SOUTH, "pale_oak", "Falta la del", "sótano.", "No hay sótano.", "");
        // la mesa de los monitores
        for (int z = 194; z <= 198; z++) {
            in.put(77, 1, z, "spruce_slab[type=top]");
            in.put(77, 2, z, z % 2 == 0 ? "black_concrete" : z == 195 ? "sea_lantern" : "sculk");
            in.put(77, 3, z, "black_concrete");
            in.put(78, 1, z, "spruce_slab[type=top]");
        }
        in.put(78, 2, 195, "repeater[facing=west,delay=1]");
        in.put(78, 2, 197, "lantern[hanging=false]");
        in.put(78, 2, 194, "note_block");
        in.paper(78, 2, 196);
        in.chair(79, 196, WEST, "dark_oak");
        in.sign(77, 3, 193, EAST, "birch", "Cámara 3: sigue", "en el pasillo.", "No se mueve si", "miro.");
        in.sign(84, 2, 198, NORTH, "pale_oak", "23:00  A   bien", "00:00  C   bien", "01:00  B   bien", "02:00  ¿quién?");
        in.put(84, 1, 198, "barrel[facing=up]");
        in.put(83, 1, 198, "brown_carpet");
    }

    /** El cuarto de la limpieza. */
    private static void cleaning(Interior in) {
        in.ground(102, 192, 107, 198, "white_concrete", "light_gray_concrete");
        in.ceiling(102, 192, 107, 198, CEILING, 0.05);
        for (int x = 102; x <= 107; x++) {
            in.put(x, 1, 192, x % 2 == 0 ? "barrel[facing=south]" : "cauldron");
            in.put(x, 3, 192, "spruce_slab[type=bottom]");
            if (x % 2 == 0) {
                in.put(x, 2, 192, in.pick("white_wool", "light_blue_candle[candles=3]", "yellow_candle[candles=4]"));
            }
        }
        for (int z = 194; z <= 197; z++) {
            in.put(107, 1, z, z == 195 ? "water_cauldron[level=3]" : "smooth_quartz");
        }
        in.put(107, 2, 194, "lightning_rod[facing=up]");
        in.put(107, 2, 196, "white_wool");
        in.fill(105, 1, 198, 106, 2, 198, "white_wool");
        in.put(104, 1, 198, "light_gray_wool");
        in.put(103, 1, 198, "ladder[facing=north]");
        in.put(103, 2, 198, "ladder[facing=north]");
        in.put(103, 3, 198, "ladder[facing=north]");
        in.sign(107, 3, 195, WEST, "birch", "Lejía para el", "pasillo del", "fondo. No sale.", "");
        in.ground(103, 194, 105, 196, MUD, "white_concrete");
    }

    // ------------------------------------------------------------------ ala sur

    /** Alguien vive aquí: colchonetas, latas y rayas en la pared. */
    private static void squat(Interior in) {
        in.ground(89, 212, 96, 227, "oak_planks", "oak_planks", "spruce_planks");
        in.ceiling(89, 212, 96, 227, CEILING, 0.15);
        for (int z = 213; z <= 226; z++) {
            in.put(89, 3, z, "gray_wall_banner[facing=east]");
        }
        String[] mats = {"green", "blue", "brown", "red", "gray"};
        for (int i = 0; i < mats.length; i++) {
            int z = 214 + 3 * i;
            if (z < 227) {
                in.put(90, 1, z, "white_carpet");
                in.fill(91, 1, z, 92, 1, z, mats[i] + "_carpet");
            }
        }
        in.ground(90, 220, 92, 220, "mud", MUD);
        // la hoguera apagada y lo poco que queda
        in.put(94, 1, 215, "campfire[lit=false,facing=north]");
        in.put(95, 1, 213, "barrel[facing=up]");
        in.put(96, 1, 213, "barrel[facing=west]");
        in.put(96, 1, 214, "barrel[facing=up]");
        in.put(96, 2, 214, "candle[candles=2,lit=true]");
        in.put(95, 2, 213, "light_gray_candle[candles=4]");
        in.candles(93, 1, 224, "", 1, true);
        in.put(94, 1, 226, "light_gray_candle[candles=3]");
        in.put(96, 1, 226, "water_cauldron[level=1]");
        in.put(95, 1, 227, "brown_wool");
        in.put(96, 1, 227, "gray_wool");
        in.put(96, 2, 227, "gray_carpet");
        // la cuenta de los días
        in.sign(91, 2, 212, SOUTH, "birch", "|||| |||| ||||", "|||| |||| ||||", "|||| |||| ||||", "|||| |||| ||");
        in.sign(92, 2, 212, SOUTH, "birch", "|||| |||| ||||", "|||| |||| ||||", "||||", "");
        in.sign(94, 2, 212, SOUTH, "pale_oak", "Día 86.", "Ya no llama.", "Ya tiene llave.", "");
        in.sign(96, 2, 224, WEST, "pale_oak", "Éramos cinco.", "Hay cinco", "camas. Hoy he", "contado seis.");
        for (int[] c : new int[][]{{93, 218}, {94, 221}, {95, 222}}) {
            in.put(c[0], 1, c[1], "leaf_litter[segment_amount=" + (1 + in.rnd.nextInt(4)) + ",facing=north]");
        }
    }

    /** El suelo se ha hundido y asoma la laguna. */
    private static void sunken(Interior in) {
        in.ground(89, 229, 96, 244, "oak_planks", "oak_planks", "spruce_planks");
        in.ceiling(89, 229, 96, 244, CEILING, 0.3);
        in.board(90, 229, 95, 229, SOUTH, new String[]{"BAJO EL PATIO", "HAY AGUA", "", ""});
        for (int x = 89; x <= 94; x++) {
            for (int z = 231; z <= 244; z++) {
                double d = Math.hypot((x - 90.5) / 2.9, (z - 237.5) / 5.2);
                in.under(x, z, "mud");
                if (d < 0.85) {
                    in.ground(x, z, x, z, "water");
                    if (in.chance(0.12)) {
                        in.put(x, 1, z, "lily_pad");
                    }
                } else if (d < 1.25) {
                    in.ground(x, z, x, z, "mud", "mud", MUD, "muddy_mangrove_roots");
                }
                if (d < 1.1 && in.at(x, z) == '.' && in.chance(0.3)) {
                    in.put(x, 4, z, "hanging_roots");
                }
            }
        }
        // los pupitres que se tragó
        in.ground(91, 236, 91, 236, "birch_stairs[facing=south,half=bottom,waterlogged=true]");
        in.ground(90, 239, 90, 239, "birch_slab[type=top,waterlogged=true]");
        in.ground(92, 238, 92, 238, "birch_stairs[facing=east,half=top,waterlogged=true]");
        in.put(89, 1, 243, "mangrove_roots");
        in.put(90, 1, 244, "mangrove_roots");
        in.put(89, 1, 244, "muddy_mangrove_roots");
        in.put(89, 2, 244, "mangrove_roots");
        in.put(89, 1, 231, "muddy_mangrove_roots");
        for (int[] c : new int[][]{{94, 241}, {94, 233}, {92, 232}, {91, 243}, {94, 238}}) {
            in.put(c[0], 1, c[1], in.pick("short_grass", "fern", "brown_mushroom"));
        }
        for (int z = 232; z <= 242; z += 5) {
            in.desk(96, z);
            in.chair(95, z, EAST, "birch");
        }
        in.pile(96, 244, 3);
        in.pile(95, 244, 2);
        in.sign(96, 2, 240, WEST, "pale_oak", "Aula cerrada.", "El nivel ha", "vuelto a subir", "");
    }

    /** Sillas sin mesas, todas mirando a la misma pared: la de la página. */
    private static void audience(Interior in) {
        in.ground(102, 200, 111, 213, "oak_planks");
        in.ceiling(102, 200, 111, 213, CEILING, 0.03);
        in.board(103, 200, 110, 200, SOUTH, new String[]{"NO MIRÉIS", "LA PIZARRA", "", ""});
        for (int z : new int[]{202, 204, 206, 209}) {
            for (int x : new int[]{103, 104, 105, 109, 110, 111}) {
                if (in.free(x, z)) {
                    in.chair(x, z, SOUTH, "birch");
                }
            }
        }
        in.candles(105, 1, 213, "", 4, true);
        in.candles(109, 1, 213, "", 3, true);
        in.candles(104, 1, 213, "red_", 2, true);
        in.candles(110, 1, 213, "red_", 1, true);
        in.sign(111, 2, 207, WEST, "pale_oak", "Silencio.", "Está leyendo.", "", "");
        in.put(102, 1, 212, "decorated_pot[facing=east]");
        in.put(111, 1, 211, "potted_wither_rose");
        in.put(102, 1, 202, "potted_dead_bush");
    }

    /** Una clase de 1958, en perfecto estado. La única con flores. */
    private static void class1958(Interior in) {
        in.ground(102, 215, 111, 228, "spruce_planks");
        for (int x = 102; x <= 111; x++) {
            for (int z = 216; z <= 228; z += 4) {
                if (in.at(x, z) == '.') {
                    in.put(x, 4, z, "stripped_dark_oak_log[axis=x]");
                }
            }
        }
        in.board(103, 215, 110, 215, SOUTH, new String[]{"Jueves, 12 de", "junio de 1958", "", ""}, new String[]{"Hoy no falta", "nadie.", "", ""});
        in.put(104, 1, 217, "dark_oak_planks");
        in.put(105, 1, 217, "dark_oak_planks");
        in.put(104, 2, 217, "lantern[hanging=false]");
        in.put(105, 2, 217, "potted_poppy");
        in.chair(104, 216, SOUTH, "dark_oak");
        for (int z : new int[]{219, 222, 225}) {
            for (int x : new int[]{104, 105, 108, 109}) {
                in.put(x, 1, z, "dark_oak_slab[type=top]");
                in.chair(x, z + 1, NORTH, "dark_oak");
                in.paper(x, 2, z);
            }
        }
        // el pupitre del que sí ha vuelto
        in.ground(109, 225, 109, 226, "mud");
        in.ground(110, 226, 110, 227, MUD);
        in.put(109, 2, 226, "brown_carpet");
        in.put(111, 1, 217, "potted_lily_of_the_valley");
        in.put(111, 1, 220, "potted_poppy");
        in.put(111, 1, 223, "potted_cornflower");
        in.put(111, 1, 228, "dark_oak_planks");
        in.put(111, 2, 228, "bell[attachment=floor,facing=west]");
        in.put(102, 1, 217, "dark_oak_planks");
        in.put(102, 2, 217, "decorated_pot[facing=east]");
        in.books(102, 1, 226, EAST);
        in.books(102, 2, 226, EAST);
        in.books(102, 1, 227, EAST);
        in.books(102, 2, 227, EAST);
        in.sign(102, 2, 224, EAST, "dark_oak", "Copiad cien", "veces:", "«Volveremos", "a por él»");
    }

    /** El almacén: estanterías hasta el techo en pasillos estrechos, con huecos para ver al otro lado. */
    private static void storage(Interior in) {
        in.ground(102, 230, 111, 244, "smooth_stone", "light_gray_concrete", "stone");
        for (int x : new int[]{104, 107, 110}) {
            for (int z = 236; z <= 243; z++) {
                if (x == 110 && z > 241) {
                    continue;
                }
                for (int h = 1; h <= 3; h++) {
                    boolean post = z == 236 || z == 243 || x == 110 && z == 241;
                    if (post) {
                        in.put(x, h, z, "stripped_spruce_log[axis=y]");
                    } else if (h == 1 || in.chance(0.72)) {
                        in.put(x, h, z, in.pick("barrel[facing=west]", "barrel[facing=east]", "brown_wool", "white_wool", "spruce_planks", "hay_block[axis=x]", "bookshelf", "chiseled_bookshelf[facing=west]"));
                    }
                }
            }
        }
        for (int z = 230; z <= 234; z++) {
            in.put(111, 1, z, in.pick("barrel[facing=west]", "brown_wool"));
            in.put(111, 2, z, in.pick("barrel[facing=up]", "white_wool"));
            if (in.chance(0.6)) {
                in.put(111, 3, z, "barrel[facing=west]");
            }
        }
        // colchonetas, sillas apiladas y el árbol de Navidad de hace treinta años
        in.fill(106, 1, 230, 108, 1, 230, "blue_wool");
        in.fill(106, 2, 230, 107, 2, 230, "green_wool");
        for (int h = 1; h <= 3; h++) {
            in.stairs(103, h, 230, SOUTH, "birch", false);
            in.stairs(104, h, 230, SOUTH, "birch", false);
        }
        in.put(109, 1, 232, "spruce_fence");
        in.put(109, 2, 232, "spruce_leaves[persistent=true]");
        in.put(109, 3, 232, "spruce_leaves[persistent=true]");
        in.put(108, 2, 232, "spruce_leaves[persistent=true]");
        in.put(109, 2, 233, "spruce_leaves[persistent=true]");
        // al final del último pasillo, el esqueleto de Ciencias
        in.put(111, 1, 244, "bone_block[axis=y]");
        in.put(111, 2, 244, "bone_block[axis=y]");
        in.put(111, 3, 244, "skeleton_skull[rotation=14]");
        in.put(103, 3, 244, "cobweb");
        in.put(109, 3, 244, "cobweb");
        in.sign(102, 2, 236, EAST, "birch", "Inventario:", "sobra una", "bata blanca y", "falta quien");
    }
}
