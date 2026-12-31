package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

import dev.two.slender.map.builders.instituto.Interior.Side;

/**
 * Edificio A, primera planta (1.22): la biblioteca, el laboratorio, el seminario y cinco aulas, cada una con lo suyo. Como en
 * RoomsA0, coordenadas del plano. Puro.
 */
final class RoomsA1 {
    private static final String TILE = "waxed_exposed_cut_copper";
    private static final String CEILING = "smooth_quartz_slab";
    private static final String MUD = "packed_mud";

    private RoomsA1() {
    }

    static void furnish(Interior in) {
        in.walls(TILE);
        hall(in);
        corridor(in);
        infirmary(in);
        library(in);
        laboratory(in);
        missing(in);
        reeds(in);
        statues(in);
        upsideDown(in);
        interview(in);
        projection(in);
    }

    // ------------------------------------------------------------------ pasillos

    /** La exposición: cinco fotos de la laguna, y en cada una la mancha negra está más cerca. */
    private static void hall(Interior in) {
        in.ground(73, 167, 107, 198, "polished_andesite", "polished_andesite", "andesite");
        in.ceiling(73, 167, 96, 191, CEILING, 0.06);
        in.ceiling(85, 192, 107, 198, CEILING, 0.06);
        in.ceiling(97, 189, 104, 191, CEILING, 0.3);
        photo(in, 85, 188, false, new String[]{"....", "~~~~"}, "1954", "La laguna,", "desde la orilla", "");
        photo(in, 85, 182, false, new String[]{"....", "~~#~"}, "1955", "La misma orilla.", "Hay alguien", "al fondo.");
        photo(in, 85, 174, false, new String[]{"..#.", "~~#~"}, "1956", "La misma orilla.", "No saluda.", "");
        photo(in, 92, 167, true, new String[]{".##.", "~##~"}, "1957", "El fotógrafo", "no se movió", "del sitio.");
        photo(in, 87, 167, true, new String[]{"####", "####"}, "1958", "Última foto", "del carrete.", "");
        in.sign(96, 2, 178, WEST, "dark_oak", "EXPOSICIÓN", "Antela,", "cinco veranos", "");
        // bancos para mirarlas, y plantas que nadie riega
        in.fill(90, 1, 174, 90, 1, 177, "spruce_slab[type=bottom]");
        in.fill(90, 1, 182, 90, 1, 186, "spruce_slab[type=bottom]");
        in.fill(95, 1, 173, 95, 1, 176, "spruce_slab[type=bottom]");
        for (int[] c : new int[][]{{96, 172}, {96, 184}, {85, 178}, {96, 167}, {89, 197}}) {
            in.put(c[0], 1, c[1], "decorated_pot[facing=west]");
            in.put(c[0], 2, c[1], "dead_bush");
        }
        // el fondo del pasillo: taquillas y una silla que mira por la ventana
        in.lockers(73, 171, 83, 171, NORTH);
        in.lockers(75, 167, 82, 167, SOUTH);
        in.chair(74, 169, WEST, "birch");
        in.candles(73, 1, 170, "", 2, true);
        in.sign(78, 3, 167, SOUTH, "pale_oak", "Desde aquí se", "le ve venir.", "", "");
        // donde cedió el techo
        in.put(103, 1, 191, "smooth_quartz");
        in.put(103, 2, 191, CEILING + "[type=bottom]");
        in.put(102, 1, 190, CEILING + "[type=bottom]");
        in.put(104, 1, 192, CEILING + "[type=bottom]");
        in.put(101, 1, 191, CEILING + "[type=bottom]");
        in.put(103, 1, 189, "gravel");
        in.put(104, 1, 190, "andesite_slab[type=bottom]");
        for (int[] c : new int[][]{{102, 189}, {101, 190}, {103, 190}}) {
            in.put(c[0], 4, c[1], "iron_chain[axis=y]");
            in.put(c[0], 3, c[1], "iron_chain[axis=y]");
        }
        // el rincón de los sofás
        for (int z = 193; z <= 196; z++) {
            in.chair(107, z, WEST, "waxed_weathered_cut_copper");
        }
        for (int x = 102; x <= 105; x++) {
            in.chair(x, 197, NORTH, "waxed_weathered_cut_copper");
        }
        in.table(104, 194, 105, 195, "spruce");
        in.paper(104, 2, 194);
        in.put(105, 2, 195, "brown_candle[candles=2]");
        in.put(98, 3, 190, "cobweb");
        // las luces de emergencia, que marcan la escalera y la puerta del fondo
        in.put(84, 4, 168, "verdant_froglight[axis=y]");
        in.put(97, 4, 197, "verdant_froglight[axis=y]");
        // subió por la escalera y fue derecho a la biblioteca
        in.footprints(97, 195, 88, 186);
        in.footprints(87, 185, 87, 171);
        in.footprints(86, 170, 84, 168);
    }

    /** Una foto de cuatro por dos cuadros en la pared, con su pie a un lado: cielo, agua y lo que se acerca. */
    private static void photo(Interior in, int x, int z, boolean alongX, String[] rows, String... caption) {
        Side face = alongX ? SOUTH : EAST;
        for (int i = 0; i < 4; i++) {
            int px = alongX ? x + i : x;
            int pz = alongX ? z : z + i;
            in.stairs(px, 1, pz, face.back(), "dark_oak", true);
            for (int row = 0; row < 2; row++) {
                char c = rows[row].charAt(i);
                in.put(px, 3 - row, pz, c == '#' ? "black_concrete" : c == '~' ? "gray_concrete" : "light_gray_concrete");
            }
        }
        in.sign(alongX ? x + 4 : x, 2, alongX ? z : z + 4 == 192 ? z - 1 : z + 4, face, "birch", caption);
    }

    private static void corridor(Interior in) {
        in.ground(98, 199, 100, 244, "polished_andesite", "polished_andesite", "andesite");
        in.ceiling(98, 199, 100, 237, CEILING, 0.08);
        in.ceiling(98, 238, 99, 244, CEILING, 0.08);
        in.lockers(98, 200, 98, 209, EAST);
        in.lockers(98, 212, 98, 216, EAST);
        in.lockers(98, 221, 98, 231, EAST);
        in.lockers(98, 238, 98, 243, EAST);
        in.sign(100, 2, 203, WEST, "birch", "Prohibido correr", "por el pasillo.", "Él también", "cumple.");
        in.sign(100, 2, 212, WEST, "birch", "Simulacro de", "evacuación:", "12 de junio.", "Nadie volvió.");
        in.sign(100, 3, 227, WEST, "pale_oak", "Si oyes tu", "nombre desde un", "aula vacía,", "sigue andando");
        in.fill(100, 1, 215, 100, 1, 218, "spruce_slab[type=bottom]");
        in.put(100, 1, 226, CEILING + "[type=bottom]");
        in.put(100, 4, 226, "iron_chain[axis=y]");
        in.put(100, 3, 226, "iron_chain[axis=y]");
        in.put(98, 3, 199, "cobweb");
        in.footprints(98, 236, 98, 199);
    }

    /** La enfermería, a la vuelta del pasillo: una cama hecha y otra con barro hasta la almohada. */
    private static void infirmary(Interior in) {
        in.ground(89, 199, 96, 209, "white_concrete", "white_concrete", "light_gray_concrete");
        in.ceiling(89, 199, 96, 209, CEILING, 0.04);
        in.sign(97, 3, 198, NORTH, "birch", "", "ENFERMERÍA", "", "");
        for (int z : new int[]{201, 205}) {
            String color = z == 201 ? "white" : "brown";
            in.put(89, 1, z, color + "_bed[facing=west,part=head]");
            in.put(90, 1, z, color + "_bed[facing=west,part=foot]");
            in.put(89, 1, z + 1, "smooth_quartz");
        }
        in.put(89, 2, 202, "potted_white_tulip");
        in.put(89, 2, 206, "water_cauldron[level=2]");
        for (int x = 89; x <= 91; x++) {
            in.fill(x, 1, 203, x, 2, 203, "white_stained_glass_pane[east=true,west=true]");
        }
        in.ground(89, 204, 91, 206, "mud", MUD);
        in.ground(92, 205, 92, 205, MUD);
        in.put(90, 1, 204, "iron_bars");
        in.put(90, 2, 204, "iron_bars");
        // el armario de las medicinas
        for (int x = 90; x <= 95; x++) {
            in.put(x, 1, 209, x % 2 == 0 ? "smooth_quartz" : "barrel[facing=north]");
            in.put(x, 3, 209, "smooth_quartz_slab[type=bottom]");
        }
        in.put(90, 2, 209, "flower_pot");
        in.put(91, 2, 209, "white_candle[candles=4]");
        in.put(92, 2, 209, "brewing_stand");
        in.put(94, 2, 209, "white_candle[candles=2,lit=true]");
        in.put(95, 2, 209, "red_candle[candles=3]");
        // para graduar la vista: se lee de arriba abajo
        in.sign(96, 3, 204, WEST, "birch", "N", "O  M", "I  R  E  S", "A  T  R  Á  S");
        in.put(93, 1, 204, "heavy_weighted_pressure_plate");
        in.chair(96, 207, WEST, "birch");
        in.chair(96, 201, WEST, "birch");
        in.sign(96, 2, 202, WEST, "pale_oak", "Paciente: Xosé", "Pulso: no", "Fiebre: no", "Habla: sí");
    }

    // ------------------------------------------------------------------ biblioteca

    /** Alguien se ha llevado todos los libros al fondo, y con ellos está aprendiendo a hablar. */
    private static void library(Interior in) {
        in.ground(73, 139, 96, 165, "spruce_planks");
        in.ceiling(73, 139, 96, 165, "spruce_slab", 0.03);
        String[] west = {"Historia", "Geografía", "Religión", "Literatura"};
        String[] east = {"Laguna de Antela", "Ciencias", "Idiomas", "Música"};
        for (int i = 0; i < 4; i++) {
            int z = 148 + 3 * i;
            shelves(in, 74, 81, z, i != 2);
            shelves(in, 88, 95, z, i != 0);
            in.sign(82, 2, z, EAST, "dark_oak", "", west[i], i == 2 ? "(prestados)" : "", "");
            in.sign(87, 2, z, WEST, "dark_oak", "", east[i], i == 0 ? "(prestados)" : "", "");
        }
        for (int h = 1; h <= 3; h++) {
            in.put(92, h, 155, "ladder[facing=south]");
        }
        // los que se le cayeron por el camino
        for (int[] c : new int[][]{{83, 157}, {85, 154}, {84, 151}, {82, 149}, {85, 148}, {84, 146}, {90, 149}, {93, 150}, {78, 155}, {76, 153}}) {
            in.paper(c[0], 1, c[1]);
        }
        in.footprints(84, 165, 84, 147);
        // el mostrador y el fichero
        in.fill(82, 1, 159, 82, 1, 164, "dark_oak_planks");
        in.fill(79, 1, 159, 81, 1, 159, "dark_oak_planks");
        in.put(82, 2, 160, "bell[attachment=floor,facing=east]");
        in.paper(82, 2, 161);
        in.put(82, 2, 163, "lantern[hanging=false]");
        in.put(80, 2, 159, "potted_dead_bush");
        in.chair(80, 162, EAST, "dark_oak");
        in.sign(83, 1, 162, EAST, "dark_oak", "PRÉSTAMOS", "Devuélvanlos", "antes de que", "suba el agua");
        for (int x = 74; x <= 79; x++) {
            in.fill(x, 1, 165, x, 2, 165, "barrel[facing=north]");
        }
        in.sign(77, 3, 165, NORTH, "pale_oak", "Se los lleva", "de noche. Los", "devuelve", "mojados.");
        // las mesas de lectura
        for (int z : new int[]{160, 163}) {
            in.table(90, z, 94, z, "dark_oak");
            for (int x = 90; x <= 94; x += 2) {
                in.chair(x, z - 1, SOUTH, "dark_oak");
                in.chair(x, z + 1, NORTH, "dark_oak");
                in.paper(x, 2, z);
            }
        }
        in.put(91, 2, 160, "green_candle[candles=1,lit=true]");
        in.put(93, 2, 163, "green_candle[candles=1]");
        in.put(96, 1, 165, "decorated_pot[facing=west]");
        in.put(96, 2, 165, "dead_bush");
        den(in);
    }

    /** Una estantería de lado a lado, con huecos por los que se ve la calle siguiente. */
    private static void shelves(Interior in, int x1, int x2, int z, boolean full) {
        for (int x = x1; x <= x2; x++) {
            for (int h = 1; h <= 3; h++) {
                if (x == x1 || x == x2) {
                    in.put(x, h, z, "stripped_dark_oak_log[axis=y]");
                } else if (!full) {
                    in.put(x, h, z, "chiseled_bookshelf[facing=" + (x % 2 == 0 ? "north" : "south") + "]");
                } else if (h != 2 || in.chance(0.8)) {
                    if (in.chance(0.7)) {
                        in.put(x, h, z, "bookshelf");
                    } else {
                        in.books(x, h, z, in.chance(0.5) ? NORTH : SOUTH);
                    }
                }
            }
        }
    }

    /** El fondo de la biblioteca, tras la reja: el nido de libros y la cartilla. */
    private static void den(Interior in) {
        for (int x = 73; x <= 86; x++) {
            if (x < 83 || x > 85) {
                in.fill(x, 1, 146, x, 3, 146, "iron_bars[east=true,west=true]");
            }
        }
        for (int x = 73; x <= 85; x++) {
            for (int z = 139; z <= 145; z++) {
                double d = Math.hypot(x - 78.5, (z - 142) * 1.35);
                boolean gap = x > 79 && z >= 141 && z <= 143 || (x == 76 || x == 82) && z <= 140 || x == 73 || x == 74 && z == 142;
                if (d >= 3 && d < 5.3 && !gap) {
                    int height = 1 + in.rnd.nextInt(d > 4 ? 3 : 2);
                    for (int h = 1; h <= height; h++) {
                        if (in.chance(0.8)) {
                            in.put(x, h, z, "bookshelf");
                        } else {
                            in.books(x, h, z, in.anySide());
                        }
                    }
                } else if (d < 3 && in.chance(0.35)) {
                    in.paper(x, 1, z);
                }
            }
        }
        in.ground(77, 141, 80, 143, "mud", MUD);
        in.put(77, 1, 142, "lectern[facing=east,has_book=true]");
        in.chair(79, 142, WEST, "dark_oak");
        in.candles(77, 1, 141, "", 3, true);
        in.candles(77, 1, 143, "", 2, true);
        // la cartilla: cada noche le sale mejor
        in.sign(82, 3, 139, SOUTH, "birch", "m  a", "m  a", "m  á", "");
        in.sign(82, 2, 139, SOUTH, "birch", "mi ma má", "mi ma má", "mi mamá", "");
        in.sign(76, 3, 139, SOUTH, "birch", "mi mamá", "me mima", "mi mamá", "me oye");
        in.sign(76, 2, 139, SOUTH, "birch", "mi mamá está", "abajo", "mi mamá está", "abajo");
        in.sign(73, 3, 142, EAST, "birch", "ya sé decir", "ven", "ya sé decir", "no pasa nada");
        in.sign(73, 2, 142, EAST, "pale_oak", "ya sé decir", "tu nombre", "", "");
    }

    // ------------------------------------------------------------------ laboratorio

    /** Tres tanques con agua de la laguna: el tercero está roto, y se rompió desde dentro. */
    private static void laboratory(Interior in) {
        for (int x = 73; x <= 83; x++) {
            for (int z = 173; z <= 191; z++) {
                in.ground(x, z, x, z, (x / 2 + z / 2) % 2 == 0 ? "light_gray_concrete" : "smooth_stone");
            }
        }
        in.ceiling(73, 173, 83, 191, CEILING, 0.04);
        in.board(73, 173, 76, 173, SOUTH, new String[]{"AGUA DEL PATIO", "Sal: no", "Cloro: no", "Pelo: sí"});
        // el armario de los frascos
        String[] jars = {"brewing_stand", "flower_pot", "green_candle[candles=4]", "potted_warped_fungus", "brown_candle[candles=3]"};
        for (int x = 80; x <= 83; x++) {
            in.put(x, 1, 173, "barrel[facing=south]");
            in.put(x, 2, 173, jars[x - 80]);
            in.put(x, 3, 173, "smooth_quartz_slab[type=bottom]");
        }
        // las mesas, con un mechero que nadie apagó
        for (int z : new int[]{176, 179, 182, 185}) {
            in.fill(76, 1, z, 80, 1, z, "smooth_quartz");
            for (int x = 76; x <= 80; x++) {
                String thing = in.pick("", jars[x - 76], jars[x - 76], "", "heavy_core", "flower_pot");
                if (!thing.isEmpty()) {
                    in.put(x, 2, z, thing);
                }
            }
            for (int x = 76; x <= 80; x += 2) {
                in.put(x, 1, z + 1, "birch_slab[type=bottom]");
            }
        }
        in.put(78, 2, 179, "soul_torch");
        in.put(78, 2, 182, "water_cauldron[level=2]");
        in.put(79, 2, 179, "brewing_stand[has_bottle_0=true,has_bottle_1=true,has_bottle_2=false]");
        // el cubo de cada día: el agua sube sola
        String[][] days = {{"2 de junio", "un dedo"}, {"5 de junio", "dos dedos"}, {"8 de junio", "Nadie la llena"}, {"12 de junio", "Ya no cabe"}};
        for (int i = 0; i < days.length; i++) {
            int z = 175 + 3 * i;
            in.put(73, 1, z, i == 0 ? "cauldron" : "water_cauldron[level=" + i + "]");
            in.put(73, 1, z + 1, "smooth_quartz");
            in.sign(74, 1, z, EAST, "birch", "", days[i][0], days[i][1], "");
        }
        in.ground(73, 183, 75, 185, "light_blue_concrete", "mud", "light_gray_concrete");
        tanks(in);
        in.sign(83, 2, 178, WEST, "birch", "Bata puesta.", "Pelo recogido.", "No le hable", "al tercero.");
        in.sign(83, 2, 186, WEST, "pale_oak", "Hoy ha puesto", "la mano en el", "cristal. Cinco", "dedos. Largos.");
    }

    private static void tanks(Interior in) {
        in.ground(73, 189, 83, 191, "mud", "mud", "clay");
        for (int x = 73; x <= 82; x++) {
            boolean wall = x % 3 == 1;      // 73, 76, 79 y 82
            for (int h = 1; h <= 3; h++) {
                in.put(x, h, 189, wall ? "gray_concrete" : "glass");
                if (wall) {
                    in.fill(x, h, 190, x, h, 191, "glass");
                }
            }
        }
        for (int x : new int[]{74, 75, 77, 78}) {
            in.fill(x, 1, 190, x, 2, 191, "water");
        }
        // la luz de los dos que quedan sigue encendida
        in.put(75, 3, 191, "sea_lantern");
        in.put(78, 3, 191, "sea_lantern");
        in.put(74, 1, 191, "kelp_plant");
        in.put(74, 2, 191, "kelp");
        in.put(75, 1, 190, "seagrass");
        in.put(75, 1, 191, "seagrass");
        // en el segundo hay algo que se está haciendo
        in.put(77, 1, 191, "bone_block[axis=y]");
        in.put(77, 2, 191, "skeleton_skull[rotation=0]");
        in.put(78, 1, 191, "kelp");
        // y del tercero ya ha salido
        in.fill(80, 1, 189, 81, 2, 189, "air");
        in.put(80, 3, 189, "glass_pane[west=true]");
        in.put(81, 3, 189, "glass_pane[east=true]");
        in.put(80, 1, 191, "mangrove_roots");
        in.put(81, 1, 190, "brown_carpet");
        in.ground(79, 187, 82, 188, "mud", MUD);
        in.sign(75, 3, 188, NORTH, "birch", "MUESTRA 1", "Fondo de laguna", "1958", "");
        in.sign(78, 3, 188, NORTH, "birch", "MUESTRA 2", "Crece de noche", "", "");
        in.sign(79, 2, 188, NORTH, "birch", "MUESTRA 3", "NO DAR DE COMER", "", "");
        in.put(83, 1, 191, "barrel[facing=up]");
        in.put(83, 1, 190, "barrel[facing=west]");
        in.footprints(81, 187, 81, 181);
        in.footprints(82, 180, 86, 180);
    }

    // ------------------------------------------------------------------ aulas

    /** La investigación: uno cada trece años, y todos los caminos del mapa acaban en el instituto. */
    private static void missing(Interior in) {
        in.ground(89, 211, 96, 226, "oak_planks");
        in.ceiling(89, 211, 96, 226, CEILING, 0.05);
        // el mapa, en el suelo
        in.ground(89, 214, 96, 223, "white_terracotta");
        for (int x = 89; x <= 96; x++) {
            for (int z = 214; z <= 223; z++) {
                if (Math.hypot((x - 92.5) / 2.6, (z - 218.5) / 3.2) < 1) {
                    in.ground(x, z, x, z, "light_blue_terracotta");
                }
            }
        }
        int[][] homes = {{89, 214}, {96, 214}, {89, 220}, {90, 223}, {96, 223}};
        for (int[] c : homes) {
            for (int i = 0; i <= 12; i++) {
                int x = (int) Math.round(c[0] + (92.5 - c[0]) * i / 12.0);
                int z = (int) Math.round(c[1] + (218.5 - c[1]) * i / 12.0);
                in.ground(x, z, x, z, "red_concrete");
            }
            in.candles(c[0], 1, c[1], "red_", 1, true);
        }
        in.ground(92, 218, 93, 219, "black_concrete");
        // el corcho
        for (int x = 90; x <= 95; x++) {
            in.stairs(x, 1, 211, NORTH, "dark_oak", true);
            in.fill(x, 2, 211, x, 3, 211, "stripped_oak_wood");
        }
        String[][] names = {{"1958", "Carme, 9 años", "El patio"}, {"1971", "Suso, 11 años", "El pozo"}, {"1984", "Iria, 10 años", "Los aseos"},
                {"1997", "Brais, 12 años", "El gimnasio"}, {"2010", "Noa, 9 años", "Esta aula"}, {"2023", "Xosé Lamas", "La ronda"}};
        for (int i = 0; i < names.length; i++) {
            in.sign(90 + i, i % 2 == 0 ? 3 : 2, 212, SOUTH, i == 5 ? "pale_oak" : "birch", names[i][0], names[i][1], names[i][2], "");
        }
        in.sign(96, 2, 215, WEST, "pale_oak", "Uno cada trece", "años. ¿Y si se", "ha cansado de", "esperar?");
        // la mesa de quien lo investigaba, y los pupitres apartados
        in.table(91, 225, 93, 225, "dark_oak");
        in.put(91, 2, 225, "lantern[hanging=false]");
        in.paper(92, 2, 225);
        in.put(93, 2, 225, "flower_pot");
        in.chair(92, 226, NORTH, "dark_oak");
        in.put(95, 1, 226, "barrel[facing=up]");
        in.put(96, 1, 226, "barrel[facing=north]");
        in.put(96, 2, 226, "brown_carpet");
        in.pile(89, 226, 3);
        in.pile(89, 225, 2);
        in.desk(96, 220);
        in.desk(96, 221);
        in.paper(96, 2, 220);
    }

    /** El juncal: ha subido desde el aula hundida, y el alumno al que regaban sigue en su sitio. */
    private static void reeds(Interior in) {
        in.ceiling(89, 228, 96, 244, CEILING, 0.25);
        in.board(90, 228, 95, 228, SOUTH, new String[]{"Turno de riego", "lunes: Iria", "martes: Brais", "los demás, él"});
        for (int z = 231; z <= 243; z += 3) {
            for (int x : new int[]{90, 93, 95}) {
                if (z != 234) {
                    in.desk(x, z);
                    in.chair(x, z + 1, NORTH, "birch");
                    in.put(x, 2, z, in.pick("moss_carpet", "moss_carpet", "potted_fern"));
                }
            }
        }
        for (int x = 89; x <= 96; x++) {
            for (int z = 229; z <= 244; z++) {
                double d = Math.hypot((x - 90.5) / 3.2, (z - 237.5) / 5.5);
                if (d < 0.42) {
                    // las raíces han atravesado el suelo: entre ellas se ve el agua de abajo
                    in.ground(x, z, x, z, "mangrove_roots");
                    in.under(x, z, "mangrove_roots");
                } else {
                    in.ground(x, z, x, z, d < 1 ? in.pick("mud", "muddy_mangrove_roots", "moss_block") : d < 1.7 ? in.pick("moss_block", "moss_block", "podzol")
                            : in.pick("oak_planks", "moss_block", "oak_planks"));
                }
                boolean path = x >= 90 && z >= 234 && z <= 236;
                if (!path && in.at(x, z) != 'L' && in.chance(0.3)) {
                    in.put(x, 4, z, "hanging_roots");
                }
                boolean used = z >= 231 && (z % 3 == 0 || z % 3 == 1) && (x == 90 || x == 93 || x == 95);
                if (!path && !used && in.free(x, z)) {
                    if (in.chance(0.5)) {
                        in.fill(x, 1, z, x, 1 + in.rnd.nextInt(3), z, "sugar_cane");
                    } else if (in.chance(0.4)) {
                        in.put(x, 1, z, in.pick("fern", "short_grass", "firefly_bush", "moss_carpet"));
                    }
                }
            }
        }
        for (int z = 229; z <= 243; z++) {
            if (in.chance(0.6)) {
                in.fill(89, in.pick("a", "b").equals("a") ? 2 : 3, z, 89, 3, z, "vine[west=true]");
            }
        }
        // él
        in.desk(91, 235);
        in.put(91, 2, 235, "moss_carpet");
        in.chair(90, 235, EAST, "birch");
        in.put(90, 2, 235, "mossy_cobblestone_wall[up=true]");
        in.put(90, 3, 235, "skeleton_skull[rotation=4]");
        in.candles(92, 1, 236, "", 1, true);
        in.put(96, 1, 233, "water_cauldron[level=1]");
        in.sign(96, 2, 238, WEST, "pale_oak", "No lo arranquéis", "de la silla.", "Todavía crece.", "");
    }

    /** El escondite inglés: once quietos, y el que la liga está de cara a la pared. No es un niño. */
    private static void statues(Interior in) {
        in.ground(102, 199, 111, 213, "oak_planks");
        in.ceiling(102, 199, 111, 213, CEILING, 0.03);
        in.board(103, 199, 108, 199, SOUTH, new String[]{"Un, dos, tres,", "al escondite", "inglés", ""}, new String[]{"sin mover las", "manos ni", "los pies", ""});
        in.fill(106, 1, 201, 106, 2, 201, "polished_blackstone_wall[up=true]");
        in.put(106, 3, 201, "skeleton_skull[rotation=0]");
        String[] smocks = {"diorite_wall", "brick_wall", "sandstone_wall", "prismarine_wall", "diorite_wall", "andesite_wall"};
        for (int[] c : new int[][]{{108, 203}, {104, 204}, {106, 205}, {110, 205}, {108, 207}, {105, 208}, {110, 208}, {107, 210}, {103, 210}, {110, 211}, {105, 212}}) {
            // uno ya no mira a la pared: mira a la puerta
            boolean moved = c[1] == 207;
            in.put(c[0], 1, c[1], in.pick(smocks) + "[up=true]");
            in.put(c[0], 2, c[1], "skeleton_skull[rotation=" + (moved ? 12 : (15 + in.rnd.nextInt(3)) % 16) + "]");
        }
        // la raya de salida, y los pupitres apartados
        in.ground(103, 212, 111, 212, "red_concrete");
        for (int z = 200; z <= 206; z += 2) {
            in.desk(111, z);
            in.stairs(111, 2, z, EAST, "birch", true);
        }
        in.pile(111, 213, 3);
        in.pile(110, 213, 2);
        in.pile(102, 213, 2);
        in.candles(109, 1, 200, "", 2, true);
        in.sign(102, 2, 203, EAST, "pale_oak", "Si se da la", "vuelta, no", "respires.", "");
        in.sign(102, 2, 211, EAST, "birch", "Han jugado: 11", "Han vuelto a", "casa:", "");
        in.books(102, 1, 200, EAST);
        in.books(102, 1, 201, EAST);
    }

    /** La clase del revés: los pupitres en el techo, las lámparas en el suelo, y una sola silla como es debido. */
    private static void upsideDown(Interior in) {
        in.ground(102, 215, 111, 229, "smooth_quartz", "smooth_quartz", "smooth_quartz", "smooth_quartz", "light_gray_concrete");
        for (int x = 102; x <= 111; x++) {
            for (int z = 215; z <= 229; z++) {
                if (in.at(x, z) == '.') {
                    in.put(x, 4, z, "oak_planks");
                }
            }
        }
        for (int[] c : new int[][]{{104, 218}, {109, 218}, {104, 226}, {109, 226}}) {
            in.ground(c[0], c[1], c[0], c[1], "redstone_lamp[lit=true]");
        }
        in.ground(108, 220, 108, 220, "black_concrete");
        in.ground(106, 225, 106, 225, "black_concrete");
        // la pizarra, con la repisa arriba
        for (int x = 104; x <= 109; x++) {
            in.fill(x, 1, 215, x, 2, 215, "black_concrete");
            in.stairs(x, 3, 215, NORTH, "dark_oak", false);
        }
        in.sign(106, 2, 216, SOUTH, "dark_oak", "", "OJABA ACOB", "", "");
        in.fill(105, 3, 217, 107, 3, 217, "dark_oak_slab[type=bottom]");
        for (int z : new int[]{219, 221, 224, 227}) {
            for (int x : new int[]{103, 105, 108, 110}) {
                if (in.free(x, z) && in.free(x, z + 1)) {
                    in.put(x, 3, z, "iron_trapdoor[facing=north,half=bottom,open=false]");
                    if (z != 219) {
                        in.stairs(x, 3, z + 1, SOUTH, "birch", true);
                    }
                }
            }
        }
        for (int z = 216; z <= 218; z++) {
            in.books(111, 3, z, WEST);
            in.books(111, 2, z, WEST);
        }
        in.chair(107, 226, NORTH, "birch");
        in.sign(107, 2, 229, NORTH, "pale_oak", "¿Qué haces tú", "en el techo?", "", "");
        in.sign(102, 2, 218, EAST, "birch", "Siéntate bien.", "Te vas a caer.", "", "");
        for (int[] c : new int[][]{{104, 220}, {106, 222}, {110, 224}, {109, 228}, {103, 227}}) {
            in.paper(c[0], 1, c[1]);
        }
    }

    /** La entrevista a la última vecina de Antela: la grabadora en la mesa y su silla, chorreando. */
    private static void interview(Interior in) {
        in.ground(102, 231, 111, 235, "dark_oak_planks");
        in.ceiling(102, 231, 111, 235, CEILING, 0);
        in.fill(105, 1, 232, 109, 1, 234, "red_carpet");
        in.table(106, 233, 108, 233, "dark_oak");
        in.put(107, 2, 233, "jukebox");
        in.put(106, 2, 233, "repeater[facing=west,delay=1]");
        in.candles(108, 2, 233, "", 1, true);
        in.chair(105, 233, EAST, "dark_oak");
        in.ground(109, 232, 111, 234, "mud", MUD);
        in.put(109, 1, 232, "air");
        in.put(109, 1, 234, "air");
        in.chair(109, 233, WEST, "dark_oak");
        for (int x = 105; x <= 111; x++) {
            for (int h = 1; h <= 3; h++) {
                if (x % 3 == 0) {
                    in.put(x, h, 231, "stripped_dark_oak_log[axis=y]");
                } else {
                    in.books(x, h, 231, SOUTH);
                }
            }
        }
        for (int x = 104; x <= 110; x += 2) {
            in.chair(x, 235, NORTH, "dark_oak");
        }
        in.sign(104, 2, 235, NORTH, "birch", "Cinta 4, cara B", "P: ¿Su nombre?", "R: Aún no me", "dejan decirlo.");
        in.sign(106, 2, 235, NORTH, "birch", "P: ¿Quién vive", "en la laguna?", "R: Vivir, nadie.", "Esperan.");
        in.sign(108, 2, 235, NORTH, "birch", "P: ¿A quién?", "R: A quien toque", "la campana.", "");
        in.sign(110, 2, 235, NORTH, "pale_oak", "P: ¿Y cuántos", "son?", "R: Cuente las", "sillas.");
        in.put(111, 1, 235, "decorated_pot[facing=west]");
        in.put(111, 2, 235, "dead_bush");
        in.put(111, 1, 232, "water_cauldron[level=3]");
    }

    /** La proyección: la sala a oscuras, la pantalla encendida y alguien delante del foco. */
    private static void projection(Interior in) {
        in.ground(102, 237, 111, 244, "gray_concrete");
        in.ceiling(102, 237, 111, 244, "blackstone_slab", 0);
        for (int x = 103; x <= 110; x++) {
            in.fill(x, 1, 237, x, 3, 237, "white_concrete");
        }
        // la sombra: hombros y cabeza
        in.fill(104, 1, 237, 109, 1, 237, "black_concrete");
        in.fill(106, 2, 237, 107, 3, 237, "black_concrete");
        in.put(103, 2, 238, "light[level=11]");
        in.put(110, 2, 238, "light[level=11]");
        for (int z : new int[]{240, 242}) {
            for (int x = 103; x <= 110; x++) {
                if (x != 106 && x != 107) {
                    in.chair(x, z, NORTH, "mangrove");
                }
            }
        }
        in.put(107, 1, 243, "dark_oak_planks");
        in.put(107, 2, 243, "dispenser[facing=north]");
        in.put(107, 3, 243, "heavy_core");
        in.put(108, 1, 243, "dark_oak_planks");
        in.put(108, 2, 243, "yellow_candle[candles=1,lit=true]");
        // las cortinas, echadas
        for (int z = 238; z <= 243; z++) {
            in.put(111, 3, z, "black_wall_banner[facing=west]");
        }
        for (int x = 104; x <= 111; x++) {
            in.put(x, 3, 244, "black_wall_banner[facing=north]");
        }
        // la butaca que no está vacía
        in.ground(105, 240, 105, 241, "mud");
        in.put(111, 1, 238, "potted_dead_bush");
        in.sign(102, 2, 241, EAST, "birch", "Sesión única:", "22:40", "No se admite", "salir antes");
        in.sign(102, 2, 239, EAST, "pale_oak", "La película", "acaba cuando", "él se levanta.", "");
    }
}
