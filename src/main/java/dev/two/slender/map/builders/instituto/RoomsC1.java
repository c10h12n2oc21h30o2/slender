package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

import java.util.ArrayList;
import java.util.List;

/**
 * Edificio C, primera planta (1.22): informática y siete aulas. Aquí ya te conocen: te escriben, te juzgan y te han hecho un
 * sustituto. Como en RoomsA0, coordenadas del plano. Puro.
 */
final class RoomsC1 {
    private static final String TILE = "quartz_bricks";
    private static final String CEILING = "smooth_quartz_slab";
    private static final String MUD = "packed_mud";
    private static final String LAMP = "ochre_froglight[axis=y]";
    private static final String MOON = "pearlescent_froglight[axis=y]";
    private static final String[] MISSING = RoomsC0.MISSING;
    private static final String[] YEARS = RoomsC0.YEARS;

    private RoomsC1() {
    }

    static void furnish(Interior in) {
        in.walls(TILE);
        landing(in);
        corridor(in);
        yearbooks(in);
        telephone(in);
        sealed(in);
        chat(in);
        doors(in);
        clocks(in);
        standIns(in);
        trial(in);
        sky(in);
        maze(in);
        forest(in);
    }

    // ------------------------------------------------------------------ pasillos

    /** Donde acaba la escalera: la barandilla, y por dónde se va a cada aula. */
    private static void landing(Interior in) {
        in.ground(81, 81, 90, 92, "polished_andesite", "polished_andesite", "andesite");
        in.ceiling(81, 81, 90, 92, CEILING, 0.05);
        for (int z = 87; z <= 90; z++) {
            in.put(86, 1, z, "iron_bars[north=true,south=true]");
            in.put(88, 1, z, "iron_bars[north=true,south=true]");
        }
        in.put(87, 1, 91, "iron_bars[east=true,west=true]");
        in.sign(90, 2, 84, WEST, "birch", "Informática y", "C.11 a C.13:", "pasillo norte", "");
        in.sign(90, 2, 86, WEST, "birch", "C.14 a C.17:", "pasillo del", "fondo", "");
        in.fill(81, 1, 88, 81, 1, 91, "spruce_slab[type=bottom]");
        in.put(83, 1, 87, "decorated_pot[facing=south]");
        in.put(83, 2, 87, "dead_bush");
        in.put(90, 1, 90, "decorated_pot[facing=west]");
        in.put(90, 2, 90, "dead_bush");
        in.put(83, 4, 89, LAMP);
        in.put(89, 4, 88, LAMP);
    }

    /** El pasillo norte: las pisadas de barro van por el techo. */
    private static void corridor(Interior in) {
        in.ground(85, 22, 87, 80, "polished_andesite", "polished_andesite", "andesite");
        in.ceiling(85, 22, 87, 80, CEILING, 0.04);
        for (int z = 35; z <= 80; z += 2) {
            in.put(z % 4 == 1 ? 85 : 87, 4, z, "mud_brick_slab[type=top]");
        }
        in.ground(85, 32, 87, 34, "mud", MUD, "polished_andesite");
        in.sign(85, 2, 79, EAST, "pale_oak", "", "No mires arriba", "", "");
        in.sign(87, 2, 36, WEST, "pale_oak", "Aquí ha bajado", "del techo.", "", "");
        in.lockers(85, 23, 85, 30, EAST);
        in.lockers(87, 60, 87, 67, WEST);
        in.lockers(85, 60, 85, 66, EAST);
        in.fill(87, 1, 40, 87, 1, 44, "spruce_slab[type=bottom]");
        in.fill(85, 1, 47, 85, 1, 50, "spruce_slab[type=bottom]");
        in.sign(85, 2, 74, EAST, "pale_oak", "Detrás hay una", "sala sin puerta.", "Desde el patio", "se ve quién hay.");
        for (int[] c : new int[][]{{87, 23}, {85, 53}, {87, 70}}) {
            in.put(c[0], 1, c[1], "decorated_pot[facing=north]");
            in.put(c[0], 2, c[1], "dead_bush");
        }
        in.chair(86, 22, SOUTH, "birch");
        in.put(85, 3, 22, "cobweb");
    }

    /** El pasillo del fondo: una orla cada trece años, y en cada una falta alguien. */
    private static void yearbooks(Interior in) {
        in.ground(81, 93, 132, 95, "polished_andesite", "polished_andesite", "andesite");
        in.ceiling(81, 93, 132, 95, CEILING, 0.05);
        for (int i = 0; i < 7; i++) {
            int x = 96 + 3 * i;
            in.put(x, 3, 95, (i == 6 ? "black" : "white") + "_wall_banner[facing=north]");
            if (i < 6) {
                in.sign(x + 1, 2, 95, NORTH, "birch", "Promoción " + YEARS[i], "Faltó a la foto:", MISSING[i], "");
            } else {
                in.sign(x + 1, 2, 95, NORTH, "pale_oak", "Promoción 2026", "Faltará a la", "foto:", "");
            }
        }
        in.lockers(103, 93, 111, 93, SOUTH);
        in.fill(125, 1, 95, 129, 1, 95, "spruce_slab[type=bottom]");
        in.sign(127, 2, 95, NORTH, "pale_oak", "Si te cansas,", "siéntate. Él no", "tiene prisa.", "");
        in.chair(132, 94, WEST, "birch");
        for (int[] c : new int[][]{{132, 93}, {84, 95}, {114, 93}}) {
            in.put(c[0], 1, c[1], "decorated_pot[facing=north]");
            in.put(c[0], 2, c[1], "dead_bush");
        }
        in.put(132, 3, 95, "cobweb");
        in.footprints(90, 94, 116, 94);
    }

    /** Un rincón sin salida con un teléfono: el cable te lleva hasta él. */
    private static void telephone(Interior in) {
        in.ground(89, 69, 90, 80, "polished_andesite", "andesite");
        in.ceiling(89, 69, 90, 80, CEILING, 0.2);
        in.fill(90, 1, 70, 90, 1, 80, "black_carpet");
        in.fill(89, 1, 69, 90, 1, 69, "dark_oak_slab[type=top]");
        in.put(89, 2, 69, "heavy_core");
        in.candles(90, 2, 69, "", 2, true);
        in.chair(89, 70, NORTH, "dark_oak");
        in.ground(89, 70, 89, 71, "mud");
        in.sign(89, 3, 69, SOUTH, "pale_oak", "Llamadas", "perdidas: 7.", "Todas, desde", "aquí.");
        in.sign(89, 2, 79, EAST, "birch", "TELÉFONO", "Si suena, es", "para ti.", "");
        in.put(90, 4, 74, LAMP);
    }

    /** La sala sin puerta: no se puede entrar, pero desde el patio se ven seis cabezas en la ventana y una más alta detrás. */
    private static void sealed(Interior in) {
        in.ground(75, 70, 83, 86, "mud", MUD);
        for (int z = 72; z <= 82; z += 2) {
            in.put(75, 1, z, "mud_bricks");
            in.put(75, 2, z, "polished_blackstone_wall[up=true]");
            in.put(75, 3, z, "diorite_wall[up=true]");
        }
        in.fill(76, 1, 77, 76, 3, 77, "polished_blackstone_wall[up=true]");
        in.put(76, 4, 77, "diorite_wall[up=true]");
    }

    // ------------------------------------------------------------------ lado oeste

    /** Informática: una conversación que sigue de pantalla en pantalla, según te adentras. */
    private static void chat(Interior in) {
        in.ground(75, 22, 83, 44, "light_blue_terracotta", "light_blue_terracotta", "cyan_terracotta");
        in.ceiling(75, 22, 83, 44, CEILING, 0.05);
        String[][] said = {{"3:00", "hola"}, {"3:00", "¿hay alguien?"}, {"3:01", "sí"}, {"3:01", "¿quién eres?"}, {"3:02", "escribo desde", "el equipo 9"}, {"3:02", "el 9 no tiene", "a nadie"},
                {"3:03", "ahora no"}, {"3:03", "¿dónde estás?"}, {"3:04", "date la vuelta"}};
        for (int row = 0; row < 5; row++) {
            int z = new int[]{30, 27, 24, 36, 39}[row];
            in.table(75, z, 80, z, "smooth_quartz");
            for (int k = 0; k < 3; k++) {
                int x = 76 + 2 * k;
                int pc = 3 * row + k;
                in.put(x, 2, z, pc == 8 ? MOON : "black_concrete");
                if (pc < 9) {
                    String[] s = said[pc];
                    in.sign(x, 2, z + 1, SOUTH, pc == 8 ? "pale_oak" : "dark_oak", "Equipo " + (pc + 1) + "  " + s[0], "", s[1], s.length > 2 ? s[2] : "");
                }
                if (pc != 8) {
                    in.chair(x, z + 1, NORTH, "birch");
                }
            }
        }
        in.ground(80, 25, 80, 26, "mud");
        in.chair(82, 26, WEST, "birch");
        in.sign(76, 2, 40, SOUTH, "dark_oak", "Contraseña:", "(tu nombre)", "", "Correcta");
        // el servidor y los cables
        for (int z : new int[]{42, 43}) {
            in.put(75, 1, z, "chiseled_polished_blackstone");
            in.put(75, 2, z, "observer[facing=east]");
            in.put(75, 3, z, "chiseled_polished_blackstone");
        }
        in.put(76, 3, 43, "redstone_wall_torch[facing=east,lit=true]");
        in.fill(81, 1, 24, 81, 1, 31, "black_carpet");
        in.fill(81, 1, 35, 81, 1, 41, "black_carpet");
        in.board(77, 22, 81, 22, SOUTH, new String[]{"Hoy: mensajería", "No contestéis a", "desconocidos", ""});
        in.sign(83, 2, 37, WEST, "birch", "Apagad los", "equipos al", "salir. Se vuelven", "a encender.");
        in.put(83, 1, 43, "decorated_pot[facing=west]");
        in.put(83, 2, 43, "dead_bush");
        in.put(79, 4, 33, LAMP);
        in.put(80, 4, 41, LAMP);
    }

    /** Las puertas: detrás de cada una hay otra, y todas dicen que son la salida. */
    private static void doors(Interior in) {
        in.ground(75, 46, 83, 68, "dark_oak_planks", "dark_oak_planks", "spruce_planks");
        in.ceiling(75, 46, 83, 68, CEILING, 0.03);
        String[] kinds = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped", "pale_oak"};
        String[] small = {"", "(esta sí)", "", "(la otra no)", "(de verdad)", "", "", "", "(casi)", "(no mires)", "", "(por fin)"};
        int[] walls = {53, 49, 61, 65};
        for (int w = 0; w < 4; w++) {
            Interior.Side look = w < 2 ? SOUTH : NORTH;
            for (int x = 75; x <= 83; x++) {
                int k = (x - 76) / 3;
                if (x == 76 + 3 * k) {
                    in.door(x, walls[w], kinds[3 * w + k] + "_door", look, false);
                    in.put(x, 3, walls[w], "stripped_dark_oak_log[axis=x]");
                    in.sign(x, 3, walls[w] + look.dz, look, "birch", "", "SALIDA", small[3 * w + k], "");
                } else {
                    in.fill(x, 1, walls[w], x, 3, walls[w], "dark_oak_planks");
                }
            }
        }
        in.chair(79, 47, SOUTH, "pale_oak");
        in.candles(80, 1, 47, "", 3, true);
        in.ground(79, 47, 79, 48, "mud", MUD);
        in.sign(79, 2, 46, SOUTH, "pale_oak", "Tampoco era", "esta. Tienes", "toda la noche.", "");
        in.door(79, 68, "pale_oak_door", NORTH, false);
        in.sign(79, 3, 68, NORTH, "birch", "", "SALIDA", "", "");
        in.sign(77, 2, 68, NORTH, "pale_oak", "Detrás de una", "está él.", "También busca", "la suya.");
        in.put(75, 1, 57, "decorated_pot[facing=east]");
        in.put(75, 2, 57, "dead_bush");
        in.fill(76, 1, 57, 77, 1, 57, "spruce_slab[type=bottom]");
        for (int z : new int[]{51, 57, 63, 67}) {
            in.put(79, 4, z, LAMP);
        }
    }

    // ------------------------------------------------------------------ lado este

    /** Los relojes: seis parados a las tres, cada uno en su año. El séptimo todavía anda. */
    private static void clocks(Interior in) {
        in.ground(89, 22, 98, 44, "spruce_planks", "spruce_planks", "dark_oak_planks");
        in.ceiling(89, 22, 98, 44, CEILING, 0.04);
        // la esfera del suelo: las tres en punto
        for (int x = 89; x <= 95; x++) {
            for (int z = 24; z <= 30; z++) {
                if (Math.hypot(x - 92, z - 27) < 3.4) {
                    in.ground(x, z, x, z, "white_concrete");
                }
            }
        }
        in.ground(92, 24, 92, 27, "black_concrete");
        in.ground(92, 27, 94, 27, "black_concrete");
        in.ground(92, 27, 92, 27, "gold_block");
        for (int k = 0; k < 12; k++) {
            int x = 92 + (int) Math.round(3 * Math.sin(k * Math.PI / 6));
            int z = 27 - (int) Math.round(3 * Math.cos(k * Math.PI / 6));
            in.candles(x, 1, z, k == 3 ? "red_" : "white_", 1 + k % 3, k == 3 || k % 2 == 0);
        }
        // los siete, de pie alrededor
        int[][] at = {{89, 38}, {89, 41}, {90, 44}, {92, 44}, {94, 44}, {96, 42}, {96, 39}};
        for (int i = 0; i < 7; i++) {
            Interior.Side look = i < 2 ? EAST : i < 5 ? NORTH : WEST;
            int x = at[i][0];
            int z = at[i][1];
            in.fill(x, 1, z, x, 2, z, "dark_oak_planks");
            in.put(x, 3, z, i == 6 ? LAMP : "chiseled_quartz_block");
            in.put(x, 4, z, "dark_oak_slab[type=bottom]");
            in.put(x + look.dx, 3, z + look.dz, "polished_blackstone_button[face=wall,facing=" + look.key() + "]");
            in.sign(x + look.dx, 2, z + look.dz, look, i == 6 ? "pale_oak" : "birch", i == 6 ? "2026" : YEARS[i], i == 6 ? "Tú" : MISSING[i], i == 6 ? "Todavía anda" : "Parado a las 3:00", "");
        }
        in.sign(89, 2, 36, EAST, "birch", "RELOJES", "Se paran solos", "con quien los", "mira.");
        in.sign(94, 2, 22, SOUTH, "pale_oak", "Al último le da", "cuerda él.", "Cada noche,", "un poco menos.");
        // la mesa de quien los arregla
        in.table(97, 34, 98, 34, "dark_oak");
        in.put(97, 2, 34, "comparator[facing=south]");
        in.candles(98, 2, 34, "", 3, true);
        in.chair(97, 35, NORTH, "dark_oak");
        in.put(98, 1, 37, "barrel[facing=up]");
        in.put(92, 4, 33, LAMP);
        in.put(93, 4, 41, LAMP);
    }

    /** Los sustitutos: hay un muñeco de paja en cada pupitre para que nadie note las faltas. El tuyo ya está. */
    private static void standIns(Interior in) {
        in.ground(89, 46, 96, 67, "birch_planks");
        in.ceiling(89, 46, 96, 67, CEILING, 0.05);
        in.board(90, 46, 95, 46, SOUTH, new String[]{"Asistencia:", "todos.", "Como siempre.", ""}, new String[]{"De lejos", "no se nota.", "", ""});
        for (int z : new int[]{49, 52, 59, 62}) {
            for (int x = 91; x <= 95; x += 2) {
                in.desk(x, z);
                if (x == 93 && z == 59) {
                    in.put(x, 1, z + 1, "hay_block[axis=x]");       // este se deshizo
                    in.put(x + 1, 1, z + 1, "diorite_wall[up=true]");
                    continue;
                }
                in.put(x, 1, z + 1, "hay_block[axis=y]");
                in.put(x, 2, z + 1, "diorite_wall[up=true]");
                in.paper(x, 2, z);
            }
        }
        for (int x = 89; x <= 96; x++) {
            for (int z = 47; z <= 66; z++) {
                if (in.free(x, z) && x % 2 == 0 && in.chance(0.3)) {
                    in.put(x, 1, z, "short_dry_grass");
                }
            }
        }
        // el banco de trabajo
        in.table(92, 67, 94, 67, "spruce");
        in.fill(95, 1, 66, 96, 1, 67, "hay_block[axis=y]");
        in.put(96, 2, 67, "hay_block[axis=x]");
        in.put(94, 2, 67, "diorite_wall[up=true]");
        in.paper(92, 2, 67);
        in.put(90, 1, 66, "hay_block[axis=y]");
        in.put(90, 2, 66, "player_head[rotation=0]");
        in.sign(90, 1, 65, NORTH, "pale_oak", "N.º 7. El tuyo.", "Nadie te echará", "de menos.", "");
        in.sign(96, 2, 57, WEST, "birch", "SUSTITUTOS", "No darles agua.", "No dejarlos", "a oscuras.");
        in.sign(93, 3, 67, NORTH, "pale_oak", "Todos se parecen", "a él.", "", "");
        in.put(92, 4, 56, LAMP);
        in.put(92, 4, 64, LAMP);
    }

    // ------------------------------------------------------------------ pasillo del fondo

    /** El juicio: el banquillo está abierto hacia la puerta, y la sentencia, escrita. */
    private static void trial(Interior in) {
        in.ground(92, 79, 111, 91, "dark_oak_planks", "dark_oak_planks", "spruce_planks");
        in.ground(99, 88, 101, 91, "red_terracotta");
        in.ceiling(92, 79, 111, 91, CEILING, 0.03);
        // quien juzga, en alto y en el mirador
        in.fill(99, 1, 81, 102, 1, 81, "dark_oak_planks");
        in.put(101, 2, 81, "bell[attachment=floor,facing=north]");
        in.paper(100, 2, 81);
        in.candles(99, 2, 81, "red_", 3, true);
        in.candles(102, 2, 81, "red_", 2, true);
        in.put(100, 1, 80, "dark_oak_planks");
        in.stairs(100, 2, 80, NORTH, "dark_oak", false);
        in.fill(100, 1, 79, 100, 3, 79, "dark_oak_planks");
        in.sign(100, 1, 82, SOUTH, "dark_oak", "SENTENCIA", "Escrita antes de", "que entraras:", "quedarse");
        // el banquillo
        String fence = "dark_oak_fence";
        in.put(99, 1, 85, fence + "[east=true,south=true]");
        in.put(100, 1, 85, fence + "[east=true,west=true]");
        in.put(101, 1, 85, fence + "[south=true,west=true]");
        in.put(99, 1, 86, fence + "[north=true,south=true]");
        in.put(101, 1, 86, fence + "[north=true,south=true]");
        in.put(99, 1, 87, fence + "[north=true]");
        in.put(101, 1, 87, fence + "[north=true]");
        in.ground(100, 86, 100, 87, "red_concrete");
        in.sign(101, 1, 88, SOUTH, "pale_oak", "ACUSADO", "Quien lea esto.", "Pasa, pasa.", "");
        // el jurado, en dos filas
        in.fill(92, 1, 83, 92, 1, 88, "dark_oak_planks");
        for (int z = 83; z <= 88; z++) {
            in.stairs(92, 2, z, WEST, "mangrove", false);
            in.chair(94, z, EAST, "mangrove");
            in.ground(95, z, 95, z, "mud", MUD, "dark_oak_planks");
        }
        in.sign(94, 2, 91, NORTH, "birch", "JURADO", "Doce vecinos de", "Antela. Subieron", "andando.");
        in.sign(97, 2, 91, NORTH, "birch", "CARGOS", "Correr. Hacer", "ruido. Llevarse", "ocho páginas.");
        // la prueba y los testigos
        in.table(104, 84, 107, 84, "birch");
        for (int x = 104; x <= 107; x++) {
            in.paper(x, 2, 84);
        }
        in.sign(105, 1, 85, SOUTH, "birch", "PRUEBA A", "La linterna", "que llevas", "");
        for (int x : new int[]{108, 110}) {
            for (int z = 83; z <= 89; z += 2) {
                in.chair(x, z, WEST, "birch");
            }
        }
        in.sign(111, 2, 86, WEST, "pale_oak", "Testigos: todos.", "Nadie vio nada.", "Estaban debajo.", "");
        in.put(103, 1, 91, "decorated_pot[facing=north]");
        in.put(103, 2, 91, "dead_bush");
        in.put(97, 4, 86, LAMP);
        in.put(106, 4, 88, LAMP);
        in.put(100, 4, 84, LAMP);
    }

    /** El planetario: no son estrellas, son las linternas de arriba vistas desde el fondo. */
    private static void sky(Interior in) {
        in.ground(113, 77, 132, 91, "blue_concrete", "blue_concrete", "black_concrete");
        List<String> lines = new ArrayList<>();
        for (int z = 80; z <= 86; z++) {
            lines.add("123," + z);
        }
        int[][] arm = {{1, 82}, {2, 82}, {3, 83}, {4, 84}, {5, 85}, {5, 86}, {1, 87}, {1, 88}, {2, 89}};
        List<String> stars = new ArrayList<>(List.of("123,79"));
        for (int side : new int[]{-1, 1}) {
            for (int[] c : arm) {
                lines.add(123 + side * c[0] + "," + c[1]);
            }
            stars.add(123 + side * 6 + ",87");
            stars.add(123 + side * 2 + ",90");
        }
        for (int x = 113; x <= 132; x++) {
            for (int z = 77; z <= 91; z++) {
                if (in.at(x, z) != '.') {
                    continue;
                }
                String cell = x + "," + z;
                boolean near = lines.contains(cell) || stars.contains(cell);
                in.put(x, 4, z, stars.contains(cell) ? MOON : lines.contains(cell) ? "white_concrete" : !near && in.chance(0.07) ? "end_rod[facing=down]" : "black_concrete");
            }
        }
        in.fill(114, 1, 77, 132, 3, 77, "black_wool");
        in.fill(132, 1, 78, 132, 3, 91, "black_wool");
        in.fill(114, 1, 78, 114, 3, 81, "black_wool");
        in.put(123, 1, 84, "polished_blackstone_wall[up=true]");
        in.put(123, 2, 84, "observer[facing=up]");
        for (int x : new int[]{118, 120, 126, 128}) {
            in.chair(x, 88, NORTH, "warped");
        }
        for (int z : new int[]{82, 85}) {
            in.chair(117, z, EAST, "warped");
            in.chair(129, z, WEST, "warped");
        }
        in.chair(121, 80, SOUTH, "warped");
        in.chair(125, 80, SOUTH, "pale_oak");
        in.ground(125, 81, 125, 82, "mud");
        in.sign(119, 2, 91, NORTH, "birch", "PLANETARIO", "Cielo de Antela", "visto desde", "abajo");
        in.sign(125, 2, 91, NORTH, "pale_oak", "No son estrellas.", "Son las linternas", "de quien nos", "busca.");
        in.sign(113, 2, 87, EAST, "birch", "Constelación:", "El Alto. Cada", "noche está un", "poco más baja.");
        in.table(113, 89, 113, 91, "dark_oak");
        in.candles(113, 2, 90, "blue_", 3, true);
        in.paper(113, 2, 89);
    }

    /** El laberinto de pizarras: por debajo se ven los pies de quien anda al otro lado. */
    private static void maze(Interior in) {
        in.ground(81, 97, 104, 116, "oak_planks", "oak_planks", "spruce_planks");
        in.ceiling(81, 97, 104, 116, CEILING, 0.08);
        int cols = 8;
        int rows = 7;
        boolean[][] east = new boolean[cols][rows];     // abierto hacia el este
        boolean[][] south = new boolean[cols][rows];
        boolean[][] seen = new boolean[cols][rows];
        carve(in, 4, 3, east, south, seen);
        east[3][0] = true;                               // por ahí está la puerta
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) {
                east[i][j] |= in.chance(0.22);
                south[i][j] |= in.chance(0.22);
                int x = 81 + 3 * i;
                int z = 97 + 3 * j;
                boolean hot = in.chance(0.5);
                if (i < cols - 1 && !east[i][j]) {
                    panel(in, x + 2, z, 0, hot ? heat(i, j) : null);
                }
                if (j < rows - 1 && !south[i][j]) {
                    panel(in, x, z + 2, 1, hot ? heat(i, j) : null);
                }
                if (i < cols - 1 && j < rows - 1) {
                    in.fill(x + 2, 1, z + 2, x + 2, 3, z + 2, "dark_oak_fence");
                }
                if (i % 3 == 1 && j % 2 == 1) {
                    in.put(x, 4, z, LAMP);
                }
            }
        }
        in.chair(93, 106, SOUTH, "pale_oak");
        in.candles(94, 1, 106, "", 3, true);
        in.ground(93, 106, 94, 107, "mud", MUD);
        in.photo(93, 3, 107, NORTH, "Aquí", "estaba.", "Ahora va", "detrás.");
        in.sign(90, 2, 97, SOUTH, "birch", "FRÍO, CALIENTE", "Te iremos", "diciendo", "");
    }

    private static void carve(Interior in, int i, int j, boolean[][] east, boolean[][] south, boolean[][] seen) {
        seen[i][j] = true;
        List<Interior.Side> ways = new ArrayList<>(List.of(NORTH, SOUTH, WEST, EAST));
        java.util.Collections.shuffle(ways, in.rnd);
        for (Interior.Side s : ways) {
            int a = i + s.dx;
            int b = j + s.dz;
            if (a < 0 || b < 0 || a >= seen.length || b >= seen[0].length || seen[a][b]) {
                continue;
            }
            if (s.dx != 0) {
                east[Math.min(i, a)][j] = true;
            } else {
                south[i][Math.min(j, b)] = true;
            }
            carve(in, a, b, east, south, seen);
        }
    }

    /** Lo que pone en las pizarras según lo cerca que está el centro. */
    private static String heat(int i, int j) {
        double d = Math.hypot(i - 4, j - 3);
        return d < 1.5 ? "TE QUEMAS" : d < 2.6 ? "Caliente" : d < 3.7 ? "Templado" : "Frío";
    }

    /** Una pizarra con patas de dos casillas, a lo largo de z (0) o de x (1). */
    private static void panel(Interior in, int x, int z, int along, String text) {
        for (int k = 0; k < 2; k++) {
            int a = x + k * along;
            int b = z + k * (1 - along);
            if (!in.free(a, b)) {
                continue;
            }
            in.put(a, 1, b, "dark_oak_fence");
            in.fill(a, 2, b, a, 3, b, "black_concrete");
            if (text != null && k == 0 && in.free(a - (1 - along), b - along)) {
                in.sign(a - (1 - along), 2, b - along, along == 0 ? WEST : NORTH, "dark_oak", "", text, "", "");
            }
        }
    }

    /** El bosque: junto a la puerta aún es un aula. Los árboles están contados, y hay algo que no es un árbol. */
    private static void forest(Interior in) {
        for (int x = 106; x <= 132; x++) {
            for (int z = 97; z <= 116; z++) {
                in.ground(x, z, x, z, in.chance((z - 97) / 7.0) ? in.pick("podzol", "podzol", "pale_moss_block", "coarse_dirt") : "oak_planks");
            }
        }
        in.ceiling(106, 97, 132, 116, CEILING, 0.12);
        // los pupitres que quedan
        int[][] desks = {{109, 101}, {113, 101}, {122, 101}, {127, 101}, {111, 105}, {125, 106}};
        for (int[] c : desks) {
            in.desk(c[0], c[1]);
            in.chair(c[0], c[1] + 1, NORTH, "birch");
        }
        List<int[]> trees = new ArrayList<>();
        for (int n = 0; n < 900 && trees.size() < 26; n++) {
            int x = 107 + in.rnd.nextInt(25);
            int z = 100 + in.rnd.nextInt(16);
            boolean clear = in.free(x, z) && Math.hypot(x - 121, z - 113) > 2.5;
            for (int[] c : desks) {
                clear &= Math.abs(x - c[0]) > 1 || z < c[1] - 1 || z > c[1] + 2;
            }
            for (int[] t : trees) {
                clear &= Math.hypot(x - t[0], z - t[1]) >= 3;
            }
            if (clear) {
                trees.add(new int[]{x, z});
            }
        }
        for (int[] t : trees) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (in.at(t[0] + dx, t[1] + dz) == '.' && in.chance(0.6)) {
                        in.put(t[0] + dx, 4, t[1] + dz, "pale_oak_leaves[persistent=true]");
                        if (in.chance(0.25)) {
                            in.put(t[0] + dx, 3, t[1] + dz, "pale_hanging_moss[tip=true]");
                        }
                    }
                }
            }
        }
        for (int[] t : trees) {
            in.fill(t[0], 1, t[1], t[0], 4, t[1], "pale_oak_log[axis=y]");
        }
        // quien los cuente encontrará uno de más
        in.figure(121, 113);
        int[] first = trees.stream().filter(t -> in.free(t[0], t[1] - 1) && Math.abs(t[0] - 118) < 7).min(java.util.Comparator.comparingInt(t -> t[1])).orElseThrow();
        in.sign(first[0], 2, first[1] - 1, NORTH, "pale_oak", "Cuenta los", "árboles.", "Ayer había " + (trees.size() - 1), "Hoy hay " + trees.size());
        in.sign(116, 2, 97, SOUTH, "birch", "PROYECTO", "Un árbol por", "cada alumno. Se", "riegan solos.");
        in.sign(121, 2, 97, SOUTH, "pale_oak", "Uno no tiene", "raíces.", "", "");
        // la maleza, donde no hay nada más
        List<int[]> taken = new ArrayList<>(trees);
        taken.add(new int[]{121, 113});
        for (int[] c : desks) {
            taken.add(c);
            taken.add(new int[]{c[0], c[1] + 1});
        }
        for (int x = 106; x <= 132; x++) {
            for (int z = 100; z <= 116; z++) {
                boolean bare = in.free(x, z) && in.chance(0.14);
                for (int[] t : taken) {
                    bare &= t[0] != x || t[1] != z;
                }
                if (bare) {
                    in.put(x, 1, z, in.pick("dead_bush", "fern", "leaf_litter[segment_amount=3]", "pale_moss_carpet[bottom=true]"));
                }
            }
        }
    }
}
