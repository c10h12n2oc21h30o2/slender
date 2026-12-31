package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

/**
 * Edificio C, planta baja (1.22): secretaría, seis aulas, los tres talleres y el salón de actos. Aquí te esperan a ti: es tu
 * primer día. Como en RoomsA0, coordenadas del plano. Puro.
 */
final class RoomsC0 {
    private static final String TILE = "prismarine_bricks";
    private static final String CEILING = "smooth_quartz_slab";
    private static final String MUD = "packed_mud";
    private static final String LAMP = "ochre_froglight[axis=y]";
    /** Los seis que faltan, uno cada trece años. */
    static final String[] MISSING = {"Carme", "Suso", "Iria", "Brais", "Noa", "Xosé"};
    static final String[] YEARS = {"1958", "1971", "1984", "1997", "2010", "2023"};

    private RoomsC0() {
    }

    static void furnish(Interior in) {
        in.walls(TILE);
        corridors(in);
        welcome(in);
        pickup(in);
        dressingRoom(in);
        playpen(in);
        radio(in);
        darkroom(in);
        office(in);
        bus(in);
        chess(in);
        dig(in);
        confiscated(in);
        grades(in);
        stage(in);
        boat(in);
        bell(in);
        suit(in);
    }

    // ------------------------------------------------------------------ vestíbulos y pasillos

    /** Los dos pasillos: las flechas del suelo llevan de verdad a la calle. */
    private static void corridors(Interior in) {
        in.ground(85, 22, 87, 81, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ground(81, 93, 132, 95, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ceiling(85, 22, 87, 81, CEILING, 0.06);
        in.ceiling(91, 93, 132, 95, CEILING, 0.06);
        in.footprints(130, 93, 92, 93);
        for (int z = 26; z <= 76; z += 10) {
            in.ground(86, z + 1, 86, z + 1, "lime_concrete");
            in.ground(85, z, 85, z, "lime_concrete");
            in.ground(87, z, 87, z, "lime_concrete");
        }
        for (int x : new int[]{100, 94, 112, 122, 130}) {
            in.ground(x < 105 ? x - 1 : x + 1, 94, x < 105 ? x - 1 : x + 1, 94, "lime_concrete");
            in.ground(x, 93, x, 93, "lime_concrete");
            in.ground(x, 95, x, 95, "lime_concrete");
        }
        in.sign(85, 2, 78, EAST, "birch", "SALIDA", "Siga las flechas", "del suelo", "");
        in.lockers(85, 31, 85, 43, EAST);
        in.lockers(87, 47, 87, 57, WEST);
        in.lockers(85, 63, 85, 72, EAST);
        in.lockers(102, 93, 114, 93, SOUTH);
        in.sign(85, 3, 38, EAST, "pale_oak", "Taquilla 7", "(la tuya)", "Ya tiene dentro", "tu abrigo");
        in.fill(87, 1, 32, 87, 1, 36, "spruce_slab[type=bottom]");
        in.fill(98, 1, 95, 103, 1, 95, "spruce_slab[type=bottom]");
        // de cara a la pared
        in.chair(87, 42, EAST, "birch");
        in.sign(87, 2, 42, WEST, "birch", "Expulsado", "de clase.", "Que no mire.", "");
        in.chair(86, 22, NORTH, "birch");
        in.sign(85, 2, 23, EAST, "pale_oak", "Desde aquí se", "ve la verja.", "Nadie ha salido", "por ella.");
        // donde cedió el techo
        in.put(85, 1, 65, CEILING + "[type=bottom]");
        in.put(87, 1, 66, CEILING + "[type=bottom]");
        in.fill(87, 3, 65, 87, 4, 65, "iron_chain[axis=y]");
        in.sign(110, 3, 93, SOUTH, "birch", "Se busca", "compañero de", "pupitre. Razón:", "aquí mismo");
        in.sign(126, 2, 93, SOUTH, "pale_oak", "Cuando oigas", "aplausos, entra.", "Es por ti.", "");
        in.sign(100, 2, 95, NORTH, "pale_oak", "En los talleres", "trabajan para ti.", "Da las gracias.", "");
        for (int[] c : new int[][]{{85, 25}, {87, 62}, {115, 95}, {128, 95}}) {
            in.put(c[0], 1, c[1], "decorated_pot[facing=north]");
            in.put(c[0], 2, c[1], "dead_bush");
        }
        in.put(87, 3, 22, "cobweb");
        in.put(85, 3, 58, "cobweb");
    }

    /** La entrada: el comité de bienvenida, con todo listo para quien falta. */
    private static void welcome(Interior in) {
        in.ground(75, 82, 90, 92, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ground(75, 93, 80, 93, "smooth_stone");
        in.ceiling(75, 82, 90, 93, CEILING, 0.04);
        in.fill(75, 1, 91, 85, 1, 92, "red_carpet");
        in.board(76, 82, 82, 82, SOUTH, new String[]{"¡BIENVENIDA!", "Te estábamos", "esperando.", ""}, new String[]{"TU PRIMER DÍA", "1. Matrícula", "2. Foto: C.03", "3. Notas"},
                new String[]{"4. Traje:", "taller 3", "5. Presentación:", "salón de actos"});
        // las chapas con el nombre: hay siete
        in.table(76, 84, 82, 85, "birch");
        for (int i = 0; i < 7; i++) {
            in.sign(76 + i, 1, 86, SOUTH, i == 6 ? "pale_oak" : "birch", "Hola, me llamo", i == 6 ? "¿cómo era?" : MISSING[i].toUpperCase(java.util.Locale.ROOT), "", "");
            if (i != 3) {
                in.paper(76 + i, 2, 85);
            }
        }
        in.put(79, 2, 85, "potted_wither_rose");
        in.candles(77, 2, 84, "white_", 3, true);
        in.candles(81, 2, 84, "white_", 2, true);
        // el comité, mirando a la alfombra
        for (int x = 76; x <= 81; x++) {
            in.chair(x, 89, SOUTH, "birch");
            in.ground(x, 89, x, 90, "mud", MUD);
        }
        in.chair(83, 89, SOUTH, "pale_oak");
        in.sign(83, 1, 88, NORTH, "pale_oak", "", "La tuya", "", "");
        String[] paper = {"red_wool", "yellow_wool", "light_blue_wool", "lime_wool"};
        for (int x = 76; x <= 84; x += 2) {
            in.put(x, 4, 90, x == 80 ? LAMP : paper[x / 2 % 4]);
        }
        // al otro lado de la escalera
        in.fill(90, 1, 84, 90, 1, 88, "spruce_slab[type=bottom]");
        in.put(90, 1, 90, "decorated_pot[facing=west]");
        in.put(90, 2, 90, "dead_bush");
        in.put(89, 4, 87, LAMP);
        in.sign(88, 3, 82, SOUTH, "birch", "ABAJO: talleres,", "secretaría y", "salón de actos", "ARRIBA: aulas");
        in.put(75, 3, 82, "cobweb");
    }

    /** La otra entrada: la recogida. Siguen esperando a que vengan a por ellos. */
    private static void pickup(Interior in) {
        in.ground(133, 92, 142, 101, "smooth_stone", "smooth_stone", "light_gray_concrete");
        in.ceiling(133, 92, 142, 101, CEILING, 0.05);
        String[][] notes = {{"Carme", "Vienen a por", "ella a las 17:00", "(1958)"}, {"Suso", "Su madre llega", "tarde", "(1971)"}, {"Iria", "Dice que ya oye", "el coche", "(1984)"},
                {"Brais", "Teléfono: no", "contestan", "(1997)"}, {"Noa", "Se ha dormido", "esperando", "(2010)"}, {"Xosé", "No es un niño,", "pero también", "espera"}};
        String[] colors = {"white_", "yellow_", "light_blue_", "lime_", "pink_", "orange_"};
        for (int i = 0; i < 6; i++) {
            in.chair(134 + i, 101, NORTH, "birch");
            in.sign(134 + i, 2, 101, NORTH, "birch", notes[i]);
            in.candles(134 + i, 1, 100, colors[i], 1, i > 3);
        }
        in.chair(140, 101, NORTH, "pale_oak");
        in.sign(140, 2, 101, NORTH, "pale_oak", "", "Libre", "", "");
        in.sign(133, 2, 97, EAST, "birch", "RECOGIDA", "No se entregan", "sin la firma", "de un adulto");
        in.put(134, 1, 98, "lectern[facing=east,has_book=true]");
        in.sign(133, 2, 99, EAST, "pale_oak", "Hoy sí ha", "venido alguien", "a por ellos:", "tú.");
        in.chair(141, 99, EAST, "birch");
        in.put(142, 1, 98, "decorated_pot[facing=west]");
        in.put(142, 2, 98, "dead_bush");
        in.fill(142, 1, 99, 142, 1, 100, "spruce_slab[type=bottom]");
        in.put(140, 1, 92, "decorated_pot[facing=south]");
        in.put(140, 2, 92, "dead_bush");
        in.put(136, 4, 98, LAMP);
        in.ground(133, 95, 138, 95, "smooth_stone", "lime_concrete");
        in.footprints(137, 97, 137, 83);
    }

    /** Al final del pasillo más estrecho, el camerino: es el tuyo. */
    private static void dressingRoom(Interior in) {
        in.ground(137, 82, 137, 91, "red_terracotta");
        in.ground(134, 80, 137, 81, "dark_oak_planks");
        in.ceiling(134, 80, 137, 91, CEILING, 0.1);
        in.footprints(137, 92, 137, 82);
        in.fill(134, 1, 80, 134, 1, 81, "dark_oak_slab[type=top]");
        in.put(134, 2, 81, "light_gray_stained_glass_pane[north=true,south=true]");
        in.candles(134, 2, 80, "red_", 3, true);
        in.chair(135, 81, WEST, "mangrove");
        in.put(136, 1, 80, "dark_oak_fence");
        in.put(136, 2, 80, "black_banner[rotation=0]");
        in.sign(135, 2, 80, SOUTH, "pale_oak", "CAMERINO 7", "Tu traje, tu voz", "y tu cara ya", "están listos");
        in.sign(137, 2, 81, WEST, "birch", "Cinco minutos", "para salir", "a escena", "");
        in.put(136, 4, 81, LAMP);
        in.put(137, 4, 87, LAMP);
    }

    // ------------------------------------------------------------------ lado oeste

    /** El parque de juegos: unos barrotes demasiado altos para un niño, y reventados desde dentro. */
    private static void playpen(Interior in) {
        String[] mats = {"light_blue_wool", "yellow_wool", "pink_wool", "lime_wool"};
        for (int x = 75; x <= 83; x++) {
            for (int z = 22; z <= 36; z++) {
                in.ground(x, z, x, z, mats[(x / 2 + z / 2) % 4]);
            }
        }
        in.ceiling(75, 22, 83, 36, CEILING, 0.04);
        for (int h = 1; h <= 3; h++) {
            for (int x = 75; x <= 81; x++) {
                if (x != 78 && x != 79) {
                    in.put(x, h, 28, "birch_fence[east=" + (x != 77) + ",west=" + (x != 80) + "]");
                }
            }
            for (int z = 22; z <= 27; z++) {
                in.put(82, h, z, "birch_fence[north=true,south=true]");
            }
            in.put(82, h, 28, "birch_fence[north=true,west=true]");
        }
        in.put(78, 1, 30, "birch_slab[type=bottom]");
        in.put(80, 1, 30, "birch_trapdoor[facing=east,half=bottom,open=false]");
        in.put(77, 1, 31, "birch_trapdoor[facing=north,half=bottom,open=false]");
        in.ground(78, 26, 79, 29, "mud", MUD);
        // el oso, de cara a quien entre en la jaula
        in.fill(75, 1, 22, 77, 2, 22, "brown_wool");
        in.put(75, 1, 23, "brown_wool");
        in.put(77, 1, 23, "brown_wool");
        in.put(76, 3, 22, "brown_wool");
        in.sign(76, 2, 23, SOUTH, "birch", "Me llamo Osiño.", "Él me abraza", "muy fuerte.", "");
        // los cubos y la casa de muñecas
        in.put(80, 1, 23, "red_concrete");
        in.put(81, 1, 23, "yellow_concrete");
        in.put(80, 2, 23, "light_blue_concrete");
        in.put(81, 1, 25, "lime_concrete");
        in.put(75, 1, 26, "birch_planks");
        in.put(75, 1, 27, "birch_planks");
        in.stairs(75, 2, 26, SOUTH, "dark_oak", false);
        in.stairs(75, 2, 27, NORTH, "dark_oak", false);
        in.sign(75, 2, 24, EAST, "pale_oak", "", "YA NO QUEPO", "", "");
        in.sign(83, 2, 24, WEST, "birch", "PARQUE INFANTIL", "De 3 a 5 años.", "Cerrar siempre", "con llave.");
        in.sign(83, 2, 27, WEST, "pale_oak", "No es para los", "niños. Es para", "lo que juega", "con ellos.");
        // fuera, las mesas bajas
        for (int x : new int[]{76, 80}) {
            in.fill(x, 1, 33, x + 1, 1, 33, "birch_slab[type=bottom]");
            in.put(x, 1, 32, "red_carpet");
            in.put(x + 1, 1, 34, "blue_carpet");
            in.put(x - 1, 1, 33, "orange_carpet");
        }
        in.fill(83, 1, 32, 83, 1, 35, "barrel[facing=west]");
        in.put(83, 2, 33, "jukebox");
        in.put(83, 2, 35, "potted_dandelion");
        in.board(77, 36, 81, 36, NORTH, new String[]{"Normas:", "No metáis la", "mano entre", "los barrotes."});
        in.put(79, 4, 32, LAMP);
        in.put(78, 4, 25, LAMP);
    }

    /** La radio del instituto: emite todo lo que haces. */
    private static void radio(Interior in) {
        in.ground(75, 38, 83, 44, "gray_wool");
        in.ground(75, 45, 83, 52, "spruce_planks");
        in.ceiling(75, 38, 83, 52, CEILING, 0.02);
        for (int z = 38; z <= 52; z++) {
            in.fill(75, 1, z, 75, 3, z, z % 2 == 0 ? "gray_wool" : "light_gray_wool");
        }
        for (int x = 76; x <= 83; x++) {
            in.fill(x, 1, 38, x, 3, 38, x % 2 == 0 ? "light_gray_wool" : "gray_wool");
        }
        // el cristal entre el estudio y los mandos
        for (int x = 76; x <= 81; x++) {
            in.put(x, 1, 44, "spruce_planks");
            in.put(x, 2, 44, "glass");
            in.put(x, 3, 44, "spruce_planks");
        }
        in.table(78, 41, 80, 41, "dark_oak");
        in.put(78, 2, 41, "lightning_rod[facing=up]");
        in.put(80, 2, 41, "lightning_rod[facing=up]");
        in.candles(79, 2, 41, "red_", 1, true);
        in.chair(78, 42, NORTH, "birch");
        in.chair(80, 42, NORTH, "birch");
        in.chair(79, 40, SOUTH, "pale_oak");
        in.ground(78, 39, 80, 40, "mud", MUD);
        in.sign(79, 3, 43, NORTH, "birch", "", "EN EL AIRE", "", "");
        in.put(77, 3, 43, "redstone_wall_torch[facing=north,lit=true]");
        in.put(81, 3, 43, "redstone_wall_torch[facing=north,lit=true]");
        // los mandos
        for (int x = 76; x <= 80; x++) {
            in.put(x, 1, 45, "polished_blackstone_slab[type=top]");
            in.put(x, 2, 45, x % 2 == 0 ? "repeater[facing=north,delay=" + ((x - 75) % 4 + 1) + "]" : "comparator[facing=north]");
        }
        in.sign(79, 3, 45, SOUTH, "birch", "SILENCIO", "Está hablando", "él", "");
        in.chair(77, 46, NORTH, "dark_oak");
        in.chair(79, 46, NORTH, "dark_oak");
        in.fill(78, 1, 47, 78, 1, 51, "black_carpet");
        in.fill(76, 1, 51, 76, 2, 51, "note_block");
        in.fill(83, 1, 51, 83, 2, 51, "note_block");
        in.put(76, 1, 48, "jukebox");
        in.put(76, 1, 49, "jukebox");
        for (int z = 48; z <= 50; z++) {
            in.books(83, 1, z, WEST);
            in.books(83, 2, z, WEST);
        }
        in.sign(83, 2, 47, WEST, "birch", "RADIO LAGOA", "105.8 FM", "La voz del fondo", "");
        in.board(77, 52, 82, 52, NORTH, new String[]{"22:47 escucha", "22:48 nos oye", "22:49 dice que", "es el viento"}, new String[]{"SE OYE:", "22:41 entra", "22:43 corre", "22:46 se para"});
        in.sign(77, 2, 51, NORTH, "pale_oak", "Ahora mismo:", "está leyendo", "esto.", "");
        in.put(79, 4, 49, LAMP);
        in.put(79, 4, 40, LAMP);
    }

    /** El cuarto oscuro: las fotos cuentan tu noche, en orden, y la última aún se revela. */
    private static void darkroom(Interior in) {
        in.ground(75, 54, 83, 68, "polished_blackstone", "polished_blackstone", "blackstone");
        in.ceiling(75, 54, 83, 68, "polished_blackstone_slab", 0.02);
        in.fill(75, 1, 54, 75, 3, 68, "black_wool");
        for (int z : new int[]{56, 61, 66}) {
            in.put(76, 3, z, "redstone_wall_torch[facing=east,lit=true]");
        }
        in.put(83, 3, 57, "redstone_wall_torch[facing=west,lit=true]");
        in.put(83, 3, 66, "redstone_wall_torch[facing=west,lit=true]");
        // las cubetas
        String[] baths = {"1. Revelador", "2. Paro", "3. Fijador", "4. Laguna"};
        for (int i = 0; i < 4; i++) {
            in.put(77 + i, 1, 55, i == 3 ? "mud" : "water_cauldron[level=" + (3 - i) + "]");
            in.sign(77 + i, 1, 56, SOUTH, i == 3 ? "pale_oak" : "birch", "", baths[i], "", "");
        }
        in.table(77, 54, 83, 54, "dark_oak");
        in.candles(78, 2, 54, "red_", 3, true);
        in.candles(82, 2, 54, "red_", 2, true);
        in.paper(80, 2, 54);
        // los cordeles
        String[][] roll = {{"1", "La verja"}, {"2", "Entras"}, {"3", "Miras", "el mapa"}, {"4", "Enciendes", "la luz"}, {"5", "Este", "pasillo"}, {"6", "Esta", "puerta"}, {"7", "Tú,", "leyendo"},
                {"8", "Tu nuca"}};
        for (int i = 0; i < 8; i++) {
            in.photo(i < 4 ? 81 : 78, 2, new int[]{65, 63, 61, 59}[i % 4], EAST, roll[i]);
        }
        for (int x : new int[]{81, 78}) {
            in.fill(x, 3, 58, x, 3, 66, "iron_chain[axis=z]");
        }
        in.sign(76, 2, 62, EAST, "pale_oak", "9", "(aún se está", "revelando)", "");
        in.sign(76, 2, 64, EAST, "pale_oak", "La cámara está", "detrás de ti,", "junto a la", "puerta.");
        in.put(83, 1, 63, "dark_oak_fence");
        in.put(83, 2, 63, "observer[facing=west]");
        in.sign(83, 2, 59, WEST, "birch", "CUARTO OSCURO", "No entrar con la", "luz roja. Nunca", "se apaga.");
        in.table(77, 68, 80, 68, "dark_oak");
        in.put(77, 2, 68, "dropper[facing=up]");
        in.candles(79, 2, 68, "red_", 4, true);
        in.chair(79, 67, SOUTH, "dark_oak");
        in.put(82, 1, 68, "barrel[facing=up]");
        in.put(82, 2, 68, "black_carpet");
    }

    /** Secretaría: la matrícula número siete ya está hecha. */
    private static void office(Interior in) {
        in.ground(75, 70, 83, 80, "light_gray_concrete", "light_gray_concrete", "smooth_stone");
        in.ceiling(75, 70, 83, 80, CEILING, 0.04);
        for (int z = 70; z <= 78; z++) {
            in.put(80, 1, z, "birch_planks");
            in.put(80, 3, z, "birch_planks");
            if (z < 74 || z > 76) {
                in.put(80, 2, z, "glass_pane[north=true,south=true]");
            }
        }
        in.paper(80, 2, 75);
        in.sign(81, 1, 75, EAST, "pale_oak", "MATRÍCULA N.º 7", "Nombre: el tuyo", "Firma: 22:41", "CONFORME");
        in.sign(81, 3, 75, EAST, "birch", "VENTANILLA", "Turno: 7", "Ahora: 7", "");
        in.put(83, 1, 72, "dispenser[facing=west]");
        in.sign(83, 2, 72, WEST, "birch", "Coja número.", "Del 1 al 6 ya", "están atendidos", "");
        for (int z = 77; z <= 79; z++) {
            in.chair(83, z, WEST, "birch");
        }
        in.put(83, 1, 80, "decorated_pot[facing=west]");
        in.put(83, 2, 80, "dead_bush");
        // quien atiende
        in.chair(78, 75, EAST, "dark_oak");
        in.ground(77, 74, 79, 77, "mud", MUD);
        in.table(79, 71, 79, 72, "birch");
        in.paper(79, 2, 71);
        in.candles(79, 2, 72, "", 2, true);
        // los expedientes, con el último cajón abierto
        for (int i = 0; i < 7; i++) {
            in.put(75, 1, 72 + i, "barrel[facing=east]");
            in.put(75, 2, 72 + i, "barrel[facing=east,open=" + (i == 6) + "]");
            in.sign(76, 2, 72 + i, EAST, i == 6 ? "pale_oak" : "birch", String.valueOf(i + 1), i == 6 ? "Tú" : MISSING[i], "Alta: " + (i == 6 ? "hoy" : YEARS[i]), "Baja: nunca");
        }
        in.fill(75, 1, 70, 78, 2, 70, "barrel[facing=south]");
        in.put(77, 3, 70, "cobweb");
        in.put(75, 1, 80, "smoker[facing=north]");
        in.put(76, 1, 80, "birch_slab[type=top]");
        in.paper(76, 2, 80);
        in.sign(78, 2, 80, NORTH, "pale_oak", "Aquí nadie se", "ha dado de baja.", "", "");
        in.paper(82, 1, 71);
        in.paper(82, 1, 78);
    }

    // ------------------------------------------------------------------ lado este

    /** El autobús de la excursión: los asientos en fila, el volante y tu plaza reservada. */
    private static void bus(Interior in) {
        in.ground(89, 22, 95, 33, "gray_concrete", "gray_concrete", "gray_concrete", "mud");
        in.ground(89, 34, 98, 37, "smooth_stone", "light_gray_concrete");
        in.ceiling(89, 22, 98, 37, "smooth_stone_slab", 0.02);
        in.fill(89, 1, 22, 95, 1, 22, "polished_blackstone_slab[type=top]");
        in.put(90, 2, 22, "dark_oak_trapdoor[facing=south,half=bottom,open=true]");
        in.put(92, 2, 22, "repeater[facing=north,delay=2]");
        in.put(93, 2, 22, "comparator[facing=north]");
        in.chair(90, 23, NORTH, "dark_oak");
        in.ground(90, 23, 90, 24, "mud");
        in.sign(92, 3, 22, SOUTH, "dark_oak", "LÍNEA 7", "22:40", "EL FONDO", "");
        in.sign(93, 1, 23, SOUTH, "birch", "No hablen con", "quien conduce.", "No contesta.", "");
        for (int z : new int[]{25, 27, 32}) {
            in.chair(89, z, NORTH, "warped");
            in.chair(90, z, NORTH, "warped");
        }
        for (int z = 25; z <= 33; z += 2) {
            in.chair(94, z, NORTH, z == 33 ? "pale_oak" : "warped");
            in.chair(95, z, NORTH, "warped");
        }
        in.sign(94, 1, 34, SOUTH, "pale_oak", "ASIENTO 7", "Reservado", "Te toca con él.", "");
        in.fill(95, 3, 24, 95, 3, 33, "iron_trapdoor[facing=west,half=bottom,open=false]");
        in.fill(89, 3, 24, 89, 3, 28, "iron_trapdoor[facing=east,half=bottom,open=false]");
        in.fill(91, 1, 28, 91, 3, 28, "iron_chain[axis=y]");
        in.fill(93, 1, 30, 93, 3, 30, "iron_chain[axis=y]");
        in.put(92, 4, 26, LAMP);
        in.put(92, 4, 32, LAMP);
        // la parada, con lo que se dejaron
        in.board(90, 37, 95, 37, NORTH, new String[]{"Traer merienda", "y bañador.", "No hace falta", "toalla."}, new String[]{"EXCURSIÓN", "Laguna de Antela", "12 de junio", ""});
        in.put(97, 1, 34, "barrel[facing=up]");
        in.put(98, 1, 34, "brown_wool");
        in.put(98, 1, 35, "red_wool");
        in.put(98, 2, 34, "brown_carpet");
        in.put(97, 1, 35, "blue_wool");
        in.sign(98, 2, 36, WEST, "pale_oak", "Volvió vacío", "y mojado", "por dentro.", "");
        in.sign(97, 2, 37, NORTH, "birch", "Ida: 23", "Vuelta:", "", "");
    }

    /** El ajedrez: a las blancas les queda una pieza, y eres tú. */
    private static void chess(Interior in) {
        in.ground(89, 39, 96, 52, "birch_planks");
        in.ceiling(89, 39, 96, 52, CEILING, 0.03);
        for (int x = 89; x <= 96; x++) {
            for (int z = 42; z <= 49; z++) {
                in.ground(x, z, x, z, (x + z) % 2 == 0 ? "white_concrete" : "black_concrete");
            }
        }
        String post = "polished_blackstone_wall[up=true]";
        in.figure(92, 42);
        for (int[] rook : new int[][]{{89, 42}, {96, 42}}) {
            in.put(rook[0], 1, rook[1], "polished_blackstone_bricks");
            in.put(rook[0], 2, rook[1], "polished_blackstone_brick_wall[up=true]");
        }
        for (int[] c : new int[][]{{91, 42, 2}, {95, 44, 2}, {95, 48, 2}, {90, 48, 2}, {91, 44, 1}, {94, 45, 1}, {92, 47, 1}, {94, 47, 1}, {93, 43, 1}, {96, 46, 1}}) {
            in.fill(c[0], 1, c[1], c[0], c[2], c[1], post);
        }
        in.put(95, 3, 44, "black_candle[candles=1,lit=true]");
        // la última blanca
        in.put(93, 1, 49, "diorite_wall[up=true]");
        in.put(93, 2, 49, "white_candle[candles=1,lit=true]");
        in.sign(93, 1, 50, SOUTH, "pale_oak", "", "TÚ", "", "");
        // las que ya se ha comido
        for (int i = 0; i < 6; i++) {
            in.put(91 + i, 1, 52, "diorite_wall[up=true]");
            in.sign(91 + i, 1, 51, NORTH, "birch", "Comida:", MISSING[i], YEARS[i], "");
        }
        for (int x = 91; x <= 95; x++) {
            in.chair(x, 39, SOUTH, "dark_oak");
        }
        in.sign(96, 2, 40, WEST, "birch", "TORNEO ESCOLAR", "Mueven: blancas", "Tiempo: hasta", "las 3:00");
        in.sign(89, 2, 47, EAST, "pale_oak", "Puedes mover", "adonde quieras.", "Da igual.", "");
        in.put(93, 4, 46, LAMP);
    }

    /** La excavación: debajo de esta clase hay otra, y tiene la luz dada. */
    private static void dig(Interior in) {
        in.ground(89, 54, 96, 67, "oak_planks", "oak_planks", "coarse_dirt");
        in.ceiling(89, 54, 96, 67, CEILING, 0.08);
        for (int x = 91; x <= 96; x++) {
            for (int z = 55; z <= 65; z++) {
                if (x % 3 == 0 || z == 58 || z == 62) {
                    in.ground(x, z, x, z, "coarse_dirt", "coarse_dirt", "dirt");
                } else if (x < 93 || z < 62) {
                    in.under(x, z, in.pick(MUD, "coarse_dirt", "gravel"));
                    in.ground(x, z, x, z, "air");
                }
            }
        }
        for (int[] c : new int[][]{{93, 58}, {96, 58}, {93, 62}, {96, 62}}) {
            in.put(c[0], 1, c[1], "bamboo_fence");
        }
        // lo que asoma en cada cata
        in.ground(91, 55, 91, 55, "decorated_pot[facing=south]");
        in.ground(94, 55, 94, 55, "birch_stairs[facing=north,half=bottom]");
        in.ground(95, 56, 95, 56, "birch_stairs[facing=east,half=top]");
        in.ground(94, 61, 94, 61, "bone_block[axis=x]");
        in.ground(95, 59, 95, 59, "skeleton_skull[rotation=6]");
        in.ground(92, 65, 92, 65, "bell[attachment=floor,facing=north]");
        // la clase de abajo, a través del cristal
        String[] below = {LAMP, "birch_stairs[facing=south,half=bottom]", "birch_stairs[facing=south,half=bottom]", LAMP, LAMP, "birch_stairs[facing=south,half=bottom]"};
        for (int i = 0; i < 6; i++) {
            in.under(94 + i % 2, 63 + i / 2, below[i]);
            in.ground(94 + i % 2, 63 + i / 2, 94 + i % 2, 63 + i / 2, "glass");
        }
        in.sign(91, 2, 54, SOUTH, "birch", "Estrato 1 (2023)", "Tizas y chicles", "", "");
        in.sign(93, 2, 54, SOUTH, "birch", "Estrato 2 (1958)", "Otra clase,", "igual que esta", "");
        in.sign(95, 2, 54, SOUTH, "pale_oak", "Estrato 3", "Otra. Con la luz", "encendida.", "");
        in.sign(96, 2, 64, WEST, "pale_oak", "No piséis el", "cristal. Están", "mirando hacia", "arriba.");
        in.table(90, 67, 95, 67, "spruce");
        in.put(90, 2, 67, "decorated_pot[facing=north]");
        in.put(92, 2, 67, "flower_pot");
        in.put(94, 2, 67, "skeleton_skull[rotation=0]");
        in.paper(93, 2, 67);
        in.sign(92, 3, 67, NORTH, "birch", "HALLAZGOS", "1 campanilla", "1 reloj: las 3:00", "23 zapatos");
        in.put(89, 1, 65, "coarse_dirt");
        in.put(89, 1, 66, "coarse_dirt");
        in.put(89, 2, 66, "mud_brick_slab[type=bottom]");
        in.put(89, 1, 63, "cauldron");
        in.put(92, 4, 60, LAMP);
        in.put(91, 4, 64, "hanging_roots");
        in.put(95, 4, 57, "hanging_roots");
    }

    /** El armario de lo confiscado: seis linternas que todavía alumbran. */
    private static void confiscated(Interior in) {
        in.ground(89, 69, 90, 80, "smooth_stone");
        in.ceiling(89, 69, 90, 80, CEILING, 0.05);
        String[] kept = {"end_rod[facing=up]", "end_rod[facing=up]", "end_rod[facing=up]", "end_rod[facing=up]", "end_rod[facing=up]", "", "end_rod[facing=up]", "jukebox", "decorated_pot[facing=west]", "yellow_wool",
                "note_block", "skeleton_skull[rotation=12]"};
        for (int z = 69; z <= 80; z++) {
            if (z != 74) {
                in.put(90, 1, z, "spruce_slab[type=top]");
                in.put(90, 2, z, kept[z - 69]);
                in.put(90, 3, z, "spruce_slab[type=top]");
            }
        }
        in.sign(89, 2, 69, SOUTH, "birch", "LINTERNAS", "1958, 1971, 1984", "1997, 2010, 2023", "Falta la tuya");
        in.sign(89, 2, 80, NORTH, "birch", "CONFISCADO", "Se devuelve al", "acabar el curso.", "Este no acaba.");
        in.ground(89, 69, 89, 70, "mud");
    }

    /** La junta de evaluación: te están poniendo nota. */
    private static void grades(Interior in) {
        in.ground(92, 79, 103, 91, "dark_oak_planks", "spruce_planks");
        in.ceiling(92, 79, 103, 91, CEILING, 0.04);
        in.table(95, 85, 100, 86, "dark_oak");
        for (int x = 95; x <= 99; x += 2) {
            in.chair(x, 84, SOUTH, "dark_oak");
            in.chair(x + 1, 87, NORTH, "dark_oak");
            in.paper(x, 2, 85);
            in.paper(x + 1, 2, 86);
        }
        in.candles(96, 2, 85, "red_", 2, true);
        in.candles(99, 2, 86, "red_", 3, true);
        in.put(98, 2, 85, "flower_pot");
        in.board(92, 83, 92, 90, EAST, new String[]{"JUNTA DE", "EVALUACIÓN", "Alumnado: n.º 7", ""}, new String[]{"Correr: 4", "Se cansa pronto", "Esconderse: 3", "Se le ve el pie"},
                new String[]{"Silencio: 2", "Respira fuerte", "Mirar atrás: 9", "Demasiado"});
        for (int z = 83; z <= 89; z += 2) {
            in.put(103, 1, z, "birch_slab[type=top]");
            in.books(103, 1, z + 1, WEST);
            in.books(103, 2, z + 1, WEST);
        }
        in.paper(103, 2, 83);
        in.put(103, 2, 85, "potted_fern");
        in.candles(103, 2, 87, "", 2, false);
        in.sign(94, 2, 91, NORTH, "pale_oak", "Observaciones:", "se para a leer", "todos los", "carteles.");
        in.sign(101, 2, 91, NORTH, "birch", "Recuperación:", "esta noche,", "sin cita previa", "");
        // la tutoría, en el mirador
        in.table(99, 80, 101, 80, "dark_oak");
        in.chair(100, 79, SOUTH, "pale_oak");
        in.candles(101, 2, 80, "", 3, true);
        in.paper(100, 2, 80);
        in.sign(100, 1, 81, SOUTH, "pale_oak", "TUTORÍA", "Martes, 3:00", "Ya sabe dónde", "vives");
        in.put(98, 4, 88, LAMP);
    }

    // ------------------------------------------------------------------ salón de actos

    /** Las butacas no miran al escenario: miran a la puerta por la que entras. */
    private static void stage(Interior in) {
        in.ground(105, 77, 132, 91, "dark_oak_planks");
        in.ground(117, 81, 119, 91, "red_terracotta");
        in.ceiling(105, 81, 132, 91, CEILING, 0.04);
        in.fill(114, 1, 77, 132, 1, 80, "stripped_dark_oak_log[axis=x]");
        in.put(117, 1, 81, "dark_oak_slab[type=bottom]");
        in.put(129, 1, 81, "dark_oak_slab[type=bottom]");
        in.fill(114, 2, 77, 132, 4, 77, "black_wool");
        in.put(129, 3, 77, "pearlescent_froglight[axis=y]");
        in.fill(114, 2, 79, 115, 4, 79, "red_wool");
        in.fill(131, 2, 79, 132, 4, 79, "red_wool");
        in.fill(116, 4, 79, 130, 4, 79, "red_wool");
        // el decorado es la verja, abierta
        for (int x : new int[]{120, 126}) {
            in.fill(x, 2, 78, x, 3, 78, "stone_bricks");
        }
        in.fill(120, 4, 78, 126, 4, 78, "stone_brick_slab[type=bottom]");
        for (int x : new int[]{121, 122, 124, 125}) {
            in.fill(x, 2, 78, x, 3, 78, "iron_bars[east=true,west=true]");
        }
        in.sign(120, 3, 79, SOUTH, "birch", "IES LAGOA", "SALIDA", "(decorado)", "");
        in.put(123, 1, 79, "red_concrete");
        in.sign(126, 3, 79, SOUTH, "pale_oak", "Ponte en la", "marca roja.", "", "");
        in.put(123, 4, 80, LAMP);
        for (int x = 116; x <= 130; x += 2) {
            in.candles(x, 2, 80, "white_", 1 + x % 3, x % 4 != 0);
        }
        in.sign(121, 1, 81, SOUTH, "dark_oak", "«LA SALIDA»", "Obra en un acto.", "No tiene final.", "");
        in.sign(125, 1, 81, SOUTH, "dark_oak", "Protagonista:", "quien entre por", "esa puerta", "");
        for (int z = 83; z <= 89; z += 2) {
            for (int x = 106; x <= 131; x++) {
                boolean aisle = x >= 117 && x <= 119;
                if (!aisle && (z < 89 || x < 114 || x > 123)) {
                    in.chair(x, z, SOUTH, "mangrove");
                    if (in.chance(0.2)) {
                        in.ground(x, z + 1, x, z + 1, "mud");
                    }
                }
            }
        }
        // el que ve la función de pie
        in.figure(105, 84);
        in.sign(115, 2, 91, NORTH, "birch", "HOY ACTÚAS TÚ", "Entrada: libre", "Salida: no hay", "");
        in.sign(112, 2, 91, NORTH, "pale_oak", "Siempre miran a", "la puerta. Nunca", "al escenario.", "");
        in.table(105, 89, 105, 91, "dark_oak");
        in.put(105, 2, 89, "repeater[facing=east,delay=3]");
        in.put(105, 2, 90, "comparator[facing=east]");
        in.put(132, 1, 91, "decorated_pot[facing=west]");
        in.put(132, 2, 91, "dead_bush");
        in.put(109, 4, 87, LAMP);
        in.put(125, 4, 87, LAMP);
    }

    // ------------------------------------------------------------------ talleres

    /** Taller 1: una barca de siete plazas que no cabe por la puerta. No le va a hacer falta. */
    private static void boat(Interior in) {
        in.ground(81, 97, 97, 116, "spruce_planks");
        in.ground(85, 100, 93, 115, "smooth_sandstone", "spruce_planks", "birch_planks");
        in.ceiling(81, 97, 97, 116, CEILING, 0.05);
        int[] half = {0, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1};
        for (int i = 0; i < half.length; i++) {
            int z = 101 + i;
            int w = half[i];
            for (int x = 89 - w; x <= 89 + w; x++) {
                boolean end = i == 0 || i == half.length - 1;
                if (x == 91 && (z == 107 || z == 109)) {
                    continue;       // las tablas que faltan: por ahí se sube
                }
                if (!end && Math.abs(x - 89) < w) {
                    in.put(x, 1, z, (z % 2 == 0 && z < 112 ? "dark_oak_slab[type=top]" : z == 112 ? "mud_brick_slab[type=bottom]" : "spruce_slab[type=bottom]"));
                } else {
                    in.stairs(x, 1, z, i == 0 ? SOUTH : i == half.length - 1 ? NORTH : x < 89 ? EAST : WEST, "spruce", true);
                    in.put(x, 2, z, i < 2 ? "spruce_planks" : "dark_oak_slab[type=bottom]");
                }
            }
        }
        in.put(89, 3, 101, "soul_lantern[hanging=false]");
        for (int i = 0; i < 7; i++) {
            in.sign(86, 1, 104 + i, WEST, i == 6 ? "pale_oak" : "birch", "Plaza " + (i + 1), i == 6 ? "Tú" : MISSING[i], "", "");
        }
        in.sign(89, 2, 114, SOUTH, "pale_oak", "El barquero", "va de pie.", "No cabe", "sentado.");
        // las máquinas y la madera
        for (int z : new int[]{101, 106, 111}) {
            in.put(96, 1, z, "stonecutter[facing=west]");
            in.fill(96, 1, z + 1, 96, 1, z + 2, "spruce_slab[type=top]");
        }
        in.put(96, 2, 102, "stripped_spruce_log[axis=z]");
        in.put(96, 2, 103, "stripped_spruce_log[axis=z]");
        in.paper(96, 2, 107);
        in.put(96, 2, 112, "lantern[hanging=false]");
        in.put(97, 1, 98, "smithing_table");
        in.put(97, 1, 99, "crafting_table");
        in.put(97, 1, 115, "fletching_table");
        in.fill(81, 1, 101, 82, 1, 108, "stripped_spruce_log[axis=z]");
        in.fill(81, 2, 101, 81, 2, 108, "stripped_spruce_log[axis=z]");
        in.fill(81, 1, 111, 82, 1, 114, "spruce_planks");
        in.fill(81, 2, 112, 82, 2, 114, "spruce_slab[type=bottom]");
        in.put(84, 1, 99, "spruce_slab[type=bottom]");
        in.put(93, 1, 116, "grindstone[face=floor,facing=north]");
        in.sign(83, 2, 97, SOUTH, "birch", "TALLER 1", "Encargo: barca", "de siete plazas", "");
        in.sign(94, 2, 97, SOUTH, "birch", "¿Y cómo la vais", "a sacar por esa", "puerta?", "");
        in.sign(96, 2, 97, SOUTH, "pale_oak", "No la sacamos.", "Ya subirá", "el agua.", "");
        in.put(85, 4, 108, LAMP);
        in.put(93, 4, 108, LAMP);
    }

    /** Taller 2: funden los pomos y las cerraduras para hacer una campana que conteste a la de abajo. */
    private static void bell(Interior in) {
        in.ground(99, 97, 115, 116, "polished_andesite", "polished_andesite", "stone");
        in.ceiling(99, 97, 115, 116, CEILING, 0.05);
        int cx = 105;
        int cz = 107;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int far = Math.max(Math.abs(dx), Math.abs(dz));
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                if (far == 2 && !corner && !(dx == 0 && dz == 2)) {
                    in.put(cx + dx, 1, cz + dz, "waxed_cut_copper");
                    in.put(cx + dx, 2, cz + dz, "waxed_copper_block");
                }
                if (far == 2 && !corner) {
                    in.stairs(cx + dx, 3, cz + dz, dx == -2 ? EAST : dx == 2 ? WEST : dz == -2 ? SOUTH : NORTH, "waxed_cut_copper", false);
                } else if (far == 1) {
                    in.put(cx + dx, 3, cz + dz, "waxed_copper_block");
                }
                if (far <= 1) {
                    in.put(cx + dx, 4, cz + dz, "waxed_cut_copper");
                    in.ground(cx + dx, cz + dz, cx + dx, cz + dz, "mud", MUD);
                }
            }
        }
        in.put(cx, 3, cz, "iron_chain[axis=y]");
        in.sign(cx, 2, cz - 1, SOUTH, "pale_oak", "Falta el badajo.", "Vale cualquiera", "de tu altura.", "");
        in.sign(cx, 2, cz - 3, NORTH, "birch", "CAMPANA N.º 6", "Para contestar", "a la de abajo", "");
        // el horno y el caño del metal
        for (int z : new int[]{104, 105, 109, 110}) {
            in.put(99, 1, z, "blast_furnace[facing=east,lit=true]");
            in.put(99, 2, z, "bricks");
            in.put(99, 3, z, "brick_wall[up=true]");
        }
        in.fill(99, 1, 106, 99, 2, 108, "polished_blackstone_bricks");
        in.put(99, 1, 107, "shroomlight");
        in.ground(100, 107, 102, 107, "shroomlight");
        // de dónde sale el metal
        for (int[] c : new int[][]{{109, 112}, {110, 112}, {110, 113}, {111, 113}, {109, 113}}) {
            in.put(c[0], 1, c[1], c[0] == 110 ? "raw_iron_block" : "iron_block");
        }
        in.put(110, 2, 112, "iron_trapdoor[facing=east,half=bottom,open=false]");
        in.put(110, 2, 113, "raw_iron_block");
        in.put(108, 1, 113, "iron_chain[axis=x]");
        String[] doors = {"oak_door", "birch_door", "spruce_door", "oak_door", "dark_oak_door"};
        for (int i = 0; i < doors.length; i++) {
            in.door(101 + i, 116, doors[i], NORTH, false);
        }
        in.fill(113, 1, 110, 113, 1, 113, "smooth_stone_slab[type=top]");
        for (int z = 110; z <= 112; z++) {
            in.put(113, 2, z, "bell[attachment=floor,facing=west]");
        }
        in.sign(112, 1, 111, WEST, "birch", "Pruebas 3 a 5:", "no contestaron", "", "");
        in.put(112, 1, 100, "anvil[facing=north]");
        in.put(112, 1, 102, "anvil[facing=east]");
        in.put(110, 1, 99, "water_cauldron[level=3]");
        in.put(100, 1, 99, "smithing_table");
        in.put(99, 1, 99, "smithing_table");
        in.put(114, 1, 115, "grindstone[face=floor,facing=north]");
        in.sign(102, 2, 97, SOUTH, "birch", "TALLER 2", "Material: pomos,", "llaves y", "cerraduras");
        in.sign(112, 2, 97, SOUTH, "pale_oak", "Ya no queda", "ninguna puerta", "que se cierre.", "");
        in.put(110, 4, 107, LAMP);
    }

    /** Taller 3: le están cosiendo el traje, y a ti el uniforme. */
    private static void suit(Interior in) {
        in.ground(117, 97, 131, 116, "birch_planks");
        in.ceiling(117, 97, 131, 116, CEILING, 0.03);
        in.ground(122, 106, 126, 110, "white_concrete");
        // el traje: sin cabeza, y con las mangas por el suelo
        in.put(124, 1, 108, "iron_chain[axis=y]");
        in.fill(123, 2, 108, 125, 3, 108, "black_wool");
        in.fill(124, 2, 108, 124, 3, 108, "white_wool");
        in.fill(124, 2, 107, 124, 3, 107, "iron_chain[axis=y]");
        in.put(124, 4, 108, "iron_chain[axis=y]");
        for (int x : new int[]{122, 126}) {
            in.fill(x, 1, 108, x, 3, 108, "polished_blackstone_wall[up=true]");
            in.fill(x, 1, 101, x, 1, 107, "black_carpet");
        }
        // los uniformes ya acabados
        for (int i = 0; i < 7; i++) {
            int z = 101 + 2 * i;
            in.put(117, 3, z, (i == 6 ? "black" : "blue") + "_wall_banner[facing=east]");
            in.sign(117, 2, z + 1, EAST, i == 6 ? "pale_oak" : "birch", i == 6 ? "El tuyo." : MISSING[i], i == 6 ? "Te medimos" : "Entregado", i == 6 ? "mientras leías." : YEARS[i], "");
        }
        // las máquinas de coser
        for (int z = 100; z <= 112; z += 4) {
            in.put(130, 1, z, "loom[facing=west]");
            in.put(130, 1, z + 1, "birch_slab[type=top]");
            in.put(130, 2, z + 1, z % 8 == 4 ? "black_wool" : "black_carpet");
            in.chair(129, z, EAST, "birch");
        }
        for (int x = 119; x <= 130; x++) {
            in.put(x, 1, 116, x % 3 == 0 ? "gray_wool" : "black_wool");
            if (in.chance(0.6)) {
                in.put(x, 2, 116, x % 2 == 0 ? "black_wool" : "white_wool");
            }
        }
        in.board(126, 97, 130, 97, SOUTH, new String[]{"Alto: 2,90 m", "Manga: 1,90 m", "Cuello: no tiene", "Cara: tampoco"});
        in.sign(120, 2, 97, SOUTH, "birch", "TALLER 3", "Corte y", "confección", "");
        in.sign(118, 2, 97, SOUTH, "pale_oak", "Pide siempre el", "mismo modelo", "desde 1958.", "");
        in.put(124, 4, 105, LAMP);
        in.put(120, 4, 109, LAMP);
        in.put(128, 4, 109, LAMP);
    }
}
