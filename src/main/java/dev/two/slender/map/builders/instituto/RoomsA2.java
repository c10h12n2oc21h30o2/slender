package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.builders.instituto.Interior.Side;
import dev.two.slender.map.gen.FloorPlan;
import java.util.List;

/**
 * Edificio A, segunda planta, «Las mismas aulas»: solo está en la última fase de la noche. El agua ya subió hasta aquí una vez, y
 * dejó el barro a la altura de la cabeza. Son las clases de abajo, pero sin nadie que las corrija. Como en RoomsA0, coordenadas
 * del plano. Puro.
 */
final class RoomsA2 {
    private static final String CEILING = "smooth_quartz_slab";
    private static final String MUD = "packed_mud";
    private static final String[] DIRTY = {"brown_terracotta", "brown_terracotta", MUD};
    private static final String[] CLEAN = {"white_concrete"};
    private static final String[] BOARDS = {"oak_planks", "oak_planks", "oak_planks", MUD};

    /**
     * Una orla: cinco caras de ancho por dos de alto.
     *
     * @param x    la x del panel
     * @param z    la z más baja de las cinco
     * @param face hacia dónde miran las caras
     */
    record Orla(int x, int z, Side face, String year) {
        /** La cara n, como se leen: de izquierda a derecha y de arriba abajo. */
        BlockPos face(int n) {
            int col = this.face == WEST ? n % 5 : 4 - n % 5;
            return new BlockPos(this.x + this.face.dx, 2 + 2 * InstitutoLayout.STOREY + 2 - n / 5, this.z + col);
        }
    }

    /** Un curso cada trece años. El último todavía no se ha hecho. */
    static final List<Orla> ORLAS = List.of(new Orla(105, 238, WEST, "1971"), new Orla(105, 238, EAST, "1984"), new Orla(109, 236, WEST, "1997"),
            new Orla(101, 236, EAST, "2010"), new Orla(109, 236, EAST, "2036"));
    /** La cara que falta en todas. */
    static final int MISSING = 3;

    private RoomsA2() {
    }

    static void furnish(Interior in) {
        in.walls(72, 138, 112, 245, DIRTY, new String[]{MUD, MUD, "brown_terracotta"}, CLEAN, CLEAN);
        plates(in);
        landing(in);
        dam(in);
        meetingPoint(in);
        corridor(in);
        maps(in);
        uniforms(in);
        exam(in);
        window(in);
        rounds(in);
        barricade(in);
        classes(in);
    }

    private static void plates(Interior in) {
        for (InstitutoLayout.Room r : UpperA.ROOMS) {
            if (r.floor() == 2) {
                plate(in, r, "birch", "", r.sign(), "", "");
            }
        }
    }

    /** El letrero de una sala, encima de su puerta y por fuera. */
    static void plate(Interior in, InstitutoLayout.Room r, String wood, String... lines) {
        Side out = r.doorZ() == r.z2() ? SOUTH : r.doorX() == r.x1() ? WEST : EAST;
        in.sign(r.doorX() + out.dx, 3, r.doorZ() + out.dz, out, wood, lines);
    }

    // ------------------------------------------------------------------ rellano y pasillo

    private static void landing(Interior in) {
        in.ground(73, 167, 107, 191, "polished_andesite", "andesite", "polished_andesite", MUD);
        in.ground(85, 192, 107, 198, MUD, "mud", MUD, "polished_andesite");
        in.ceiling(73, 167, 96, 191, CEILING, 0.14);
        in.ceiling(85, 192, 107, 198, CEILING, 0.2);
        in.sign(85, 3, 178, EAST, "birch", "12 de junio", "Hasta aquí", "llegó el agua", "▼");
        in.lockers(73, 171, 83, 171, NORTH);
        in.lockers(74, 167, 81, 167, SOUTH);
        // lo que dejó el agua al irse
        for (int[] c : new int[][]{{89, 172}, {95, 169}, {88, 183}, {94, 186}, {90, 195}, {103, 194}, {106, 196}, {77, 169}}) {
            in.put(c[0], 1, c[1], in.pick("brown_carpet", "dead_bush", "moss_carpet"));
        }
        for (int[] c : new int[][]{{92, 170}, {87, 176}, {96, 188}, {104, 197}, {94, 194}}) {
            in.put(c[0], 1, c[1], "lily_pad");
        }
        in.fill(96, 1, 172, 96, 1, 176, "spruce_slab[type=bottom]");
        in.chair(96, 178, WEST, "birch");
        in.stairs(95, 1, 183, EAST, "birch", true);
        in.sign(96, 2, 167, WEST, "pale_oak", "El agua se fue.", "Lo que trajo,", "no.", "");
        for (int x = 103; x <= 106; x++) {
            in.chair(x, 193, SOUTH, "waxed_weathered_cut_copper");
        }
        in.put(85, 4, 168, "verdant_froglight[axis=y]");
        in.put(97, 4, 197, "verdant_froglight[axis=y]");
        in.footprints(96, 196, 91, 192);
        in.footprints(90, 190, 86, 181);
    }

    /** El dique: taquillas tumbadas de lado a lado, para que no pasara. En medio hay un hueco, y se abrió desde el otro lado. */
    private static void dam(Interior in) {
        for (int x = 85; x <= 96; x++) {
            if (x >= 90 && x <= 92) {
                continue;
            }
            in.put(x, 1, 192, "light_gray_concrete");
            in.put(x, 2, 192, "iron_trapdoor[facing=" + (x % 2 == 0 ? "north" : "south") + ",half=bottom,open=false]");
            in.put(x, 1, 193, in.chance(0.6) ? "mud_brick_slab[type=bottom]" : "mud_brick_stairs[facing=north,half=bottom,shape=straight]");
        }
        // las dos que arrancó, tiradas hacia dentro
        in.put(89, 1, 190, "iron_trapdoor[facing=east,half=bottom,open=false]");
        in.put(93, 1, 189, "iron_trapdoor[facing=west,half=bottom,open=false]");
        in.put(93, 1, 191, "iron_trapdoor[facing=west,half=top,open=false]");
        in.sign(87, 1, 191, NORTH, "birch", "Que no pase", "de aquí.", "", "");
        in.sign(95, 1, 191, NORTH, "pale_oak", "Pasó. Dio las", "buenas noches.", "", "");
    }

    /** El punto de reunión: esperaron todos donde decía el cartel, y las marcas de los pies siguen ahí. */
    private static void meetingPoint(Interior in) {
        in.ground(89, 199, 96, 209, "light_gray_concrete");
        in.ceiling(89, 199, 96, 209, CEILING, 0.1);
        in.ground(90, 200, 95, 207, "green_concrete");
        in.ground(92, 201, 93, 206, "white_concrete");
        in.ground(91, 203, 94, 204, "white_concrete");
        for (int[] c : new int[][]{{90, 200}, {92, 200}, {94, 201}, {91, 202}, {95, 203}, {90, 205}, {93, 205}, {95, 206}, {91, 207}}) {
            in.ground(c[0], c[1], c[0], c[1], "mud");
        }
        in.fill(89, 1, 200, 89, 1, 206, "spruce_slab[type=bottom]");
        in.sign(96, 2, 202, WEST, "birch", "PUNTO DE REUNIÓN", "En caso de", "inundación,", "esperen aquí.");
        in.sign(96, 2, 205, WEST, "pale_oak", "Esperaron.", "Las marcas son", "de los pies.", "");
        in.put(96, 1, 208, "barrel[facing=up]");
        in.put(96, 2, 208, "orange_wool");
        in.put(95, 1, 208, "orange_carpet");
        in.sign(96, 2, 207, WEST, "birch", "CHALECOS", "Quedan: todos", "", "");
    }

    /** El mismo pasillo de abajo, con las normas al revés. */
    private static void corridor(Interior in) {
        in.ground(98, 199, 100, 244, MUD, "polished_andesite", MUD, "mud");
        in.ceiling(98, 199, 100, 244, CEILING, 0.14);
        in.lockers(98, 200, 98, 209, EAST);
        in.lockers(98, 212, 98, 216, EAST);
        in.lockers(98, 221, 98, 231, EAST);
        in.sign(100, 2, 203, WEST, "birch", "Prohibido pararse", "en el pasillo.", "Él tampoco", "se para.");
        in.sign(100, 2, 212, WEST, "birch", "Simulacro de", "regreso:", "12 de junio.", "Volvieron todos.");
        in.sign(100, 3, 227, WEST, "pale_oak", "Si no oyes tu", "nombre es que", "ya han contestado", "por ti.");
        in.sign(100, 2, 242, WEST, "birch", "▲ 3.ª planta", "No hay", "3.ª planta", "");
        in.fill(100, 1, 215, 100, 1, 218, "spruce_slab[type=bottom]");
        in.put(100, 1, 226, CEILING + "[type=bottom]");
        in.put(99, 1, 228, "iron_trapdoor[facing=east,half=bottom,open=false]");
        in.put(98, 3, 199, "cobweb");
        in.put(100, 3, 244, "cobweb");
        in.put(99, 4, 236, "verdant_froglight[axis=y]");
        // entran en todas las aulas, y no salen de ninguna
        for (int z : new int[]{206, 218, 222, 233, 235}) {
            in.ground(98, z, 100, z, "mud");
        }
    }

    // ------------------------------------------------------------------ mapas y conserje

    /** La laguna en el suelo, a escala, y debajo el instituto de verdad. En los mapas antiguos también estaba. */
    private static void maps(Interior in) {
        in.ground(73, 146, 96, 165, "dark_oak_planks");
        in.ceiling(73, 146, 96, 165, "spruce_slab", 0.06);
        List<FloorPlan> school = InstitutoLayout.BUILDINGS.keySet().stream().sorted().map(InstitutoLayout::plan).toList();
        for (int x = 77; x <= 92; x++) {
            for (int z = 147; z <= 165; z++) {
                double d = Math.hypot((x - 84.5) / 8.4, (z - 156) / 9.6);
                int there = (x - 74) * 14 + 7;
                int down = (z - 146) * 14 + 7;
                boolean built = school.stream().anyMatch(p -> p.at(0, there, down) != ' ');
                in.ground(x, z, x, z, built ? "white_concrete" : d < 0.8 ? "dark_prismarine" : d < 1.02 ? "prismarine" : in.pick("green_terracotta", "green_terracotta", "lime_terracotta"));
            }
        }
        chart(in, 75, 148, EAST, "1765", "Laguna de", "Antela", "~~~~~", "~~w~~");
        chart(in, 75, 157, EAST, "1860", "La misma,", "un poco menor", ".~~~~", "~~ww~");
        chart(in, 94, 148, WEST, "1905", "Aún sin casas", "en la orilla", ".~~~.", "~www~");
        chart(in, 94, 158, WEST, "1956", "Dos años antes", "de secarla", "..~~.", ".wwww");
        // los cajones de los planos
        for (int x = 76; x <= 93; x++) {
            if (x < 82 || x > 87) {
                in.put(x, 1, 146, "barrel[facing=" + in.pick("south", "up") + "]");
                in.paper(x, 2, 146);
            }
        }
        in.put(84, 1, 147, "lectern[facing=south,has_book=true]");
        in.candles(82, 1, 147, "", 3, true);
        in.candles(87, 1, 147, "", 2, true);
        in.sign(80, 2, 165, NORTH, "pale_oak", "No lo copiaron", "uno de otro. Lo", "vieron: ya", "estaba debajo.");
        in.sign(90, 2, 165, NORTH, "birch", "SALA DE MAPAS", "No señalen con", "el dedo. Ahí", "abajo se nota.");
        in.footprints(84, 163, 84, 150);
    }

    /** Un mapa en su caballete, a lo largo de z: dos filas de bloques (~ agua, . tierra, w el instituto) y el letrero al pie. */
    private static void chart(Interior in, int x, int z, Side face, String year, String line, String more, String... rows) {
        in.fill(x, 1, z, x, 1, z + 4, "dark_oak_planks");
        for (int i = 0; i < 5; i++) {
            for (int row = 0; row < 2; row++) {
                char c = rows[row].charAt(i);
                in.put(x, 3 - row, z + i, c == '~' ? "prismarine" : c == 'w' ? "black_concrete" : "white_terracotta");
            }
        }
        in.sign(x + face.dx, 1, z + 2, face, "birch", year, line, more, "");
    }

    /** Treinta uniformes de Xosé, colgados con sus zapatos debajo. Uno chorrea, y los zapatos ya se han ido. */
    private static void uniforms(Interior in) {
        in.ground(73, 173, 83, 191, "smooth_stone", "smooth_stone", MUD);
        in.ceiling(73, 173, 83, 191, CEILING, 0.08);
        for (int z : new int[]{176, 178, 185, 187, 189}) {
            in.fill(74, 3, z, 79, 3, z, "stripped_spruce_log[axis=x]");
            for (int x = 74; x <= 79; x++) {
                boolean wet = x == 78 && z == 187;
                in.put(x, 2, z, (wet ? "cyan" : "blue") + "_wall_banner[facing=south]");
                if (wet) {
                    in.ground(x - 1, z - 1, x + 1, z + 1, "mud");
                    in.put(x, 1, z, "water_cauldron[level=3]");
                } else if (x != 76 || z != 176) {
                    in.put(x, 1, z, "polished_blackstone_button[face=floor,facing=south]");
                }
            }
        }
        in.footprints(79, 186, 82, 181);
        // el cuadro de las llaves
        for (int z = 185; z <= 190; z++) {
            in.put(83, 2, z, "tripwire_hook[facing=west]");
            if (z != 188) {
                in.put(83, 3, z, "tripwire_hook[facing=west]");
            }
        }
        in.sign(83, 1, 188, WEST, "birch", "LLAVES", "Están todas.", "Falta la de", "fuera.");
        in.sign(83, 2, 178, WEST, "birch", "PARTE DE HORAS", "Entra: 22:40", "Sale:", "");
        in.sign(83, 2, 176, WEST, "pale_oak", "Treinta uniformes", "Un solo conserje.", "Uno, recién", "quitado.");
        // la mesa de planchar
        in.table(78, 173, 82, 173, "spruce");
        in.put(79, 2, 173, "heavy_core");
        in.put(81, 2, 173, "lantern[hanging=false]");
        in.put(80, 2, 173, "blue_carpet");
        in.put(82, 1, 191, "gray_bed[facing=west,part=foot]");
        in.put(81, 1, 191, "gray_bed[facing=west,part=head]");
    }

    // ------------------------------------------------------------------ aulas

    /** El examen de la planta baja, trece años después: sigue sin entregarse y todas las hojas las firma el mismo. */
    private static void exam(Interior in) {
        in.ground(89, 211, 96, 226, BOARDS);
        in.ceiling(89, 211, 96, 226, CEILING, 0.06);
        in.board(90, 211, 95, 211, SOUTH, new String[]{"EXAMEN FINAL", "1. ¿Quién eres?", "2. ¿Seguro?", ""}, new String[]{"Tiempo: lo que", "tarde en subir", "el agua.", ""});
        int n = 0;
        for (int z : new int[]{213, 216, 220, 223}) {
            for (int x : new int[]{89, 92, 96}) {
                in.put(x, 1, z, "birch_slab[type=top]");
                in.card(x, 2, z, SOUTH, "birch", "Examen " + ++n, "Xosé Lamas", "", "");
                in.chair(x, z + 1, NORTH, "birch");
            }
        }
        // la mesa de quien vigila: queda una hoja
        in.table(94, 212, 95, 212, "dark_oak");
        in.card(95, 2, 212, SOUTH, "pale_oak", "Examen 13", "..............", "Coge sitio.", "");
        in.put(94, 2, 212, "brown_candle[candles=2,lit=true]");
        in.sign(96, 2, 225, WEST, "pale_oak", "Todas con su", "letra. Él nunca", "estudió aquí.", "");
        in.footprints(96, 218, 91, 218);
        in.footprints(91, 217, 91, 212);
    }

    /** Las sillas miran a la ventana, no a la pizarra: esperan a que suba quien les saluda. */
    private static void window(Interior in) {
        in.ground(89, 228, 96, 244, BOARDS);
        in.ground(89, 229, 89, 244, "mud");
        in.ceiling(89, 228, 96, 244, CEILING, 0.06);
        in.board(90, 228, 95, 228, SOUTH, new String[]{"Hoy no hay", "pizarra.", "Mirad por la", "ventana."});
        for (int z = 230; z <= 243; z += 2) {
            for (int x : new int[]{91, 93, 95}) {
                if (in.free(x, z)) {
                    in.chair(x, z, WEST, "birch");
                }
            }
        }
        for (int x : new int[]{92, 94}) {
            for (int z = 231; z <= 244; z += 3) {
                in.put(x, 1, z, in.pick("brown_carpet", "moss_carpet", "lily_pad"));
            }
        }
        // el catalejo, para verlo venir
        in.put(89, 1, 238, "spruce_fence");
        in.put(89, 2, 238, "waxed_exposed_lightning_rod[facing=west]");
        in.candles(89, 1, 232, "", 2, true);
        in.candles(89, 1, 242, "", 3, true);
        in.sign(96, 2, 231, WEST, "pale_oak", "No miran el", "patio. Miran a", "quien les saluda", "desde abajo.");
        in.sign(96, 2, 242, WEST, "birch", "TUTORÍA", "Cuando llegue", "al alféizar.", "");
    }

    /** Las rondas de Xosé, de cinco en cinco: llenó la pizarra, siguió por la pared y acabó en el suelo. */
    private static void rounds(Interior in) {
        in.ground(102, 199, 111, 213, "dark_oak_planks");
        in.ceiling(102, 199, 111, 213, CEILING, 0.06);
        for (int x : new int[]{103, 105, 107, 109}) {
            in.ground(x, 202, x, 211, "white_concrete");
        }
        for (int i = 0; i <= 8; i++) {
            in.ground(102 + i, 211 - i, 103 + i, 211 - i, "white_concrete");
        }
        String[] five = {"||||/  ||||/", "||||/  ||||/", "||||/  ||||/", "||||/  ||||/"};
        in.board(103, 213, 111, 213, NORTH, five, five, five, new String[]{"||||/  ||||/", "||||/  ||||/", "||||/  |||", ""});
        in.board(102, 208, 102, 211, EAST, five, five);
        in.board(102, 200, 102, 203, EAST, five, five);
        in.sign(102, 2, 213, EAST, "pale_oak", "23.741 rondas.", "La de hoy no la", "apunto: no se", "ha acabado.");
        // se le fueron gastando las tizas
        for (int[] c : new int[][]{{104, 212}, {107, 212}, {110, 211}, {103, 209}, {108, 207}, {104, 204}, {110, 202}, {103, 201}, {109, 212}}) {
            in.put(c[0], 1, c[1], "birch_button[face=floor,facing=" + in.anySide().key() + "]");
        }
        in.put(106, 1, 208, "spruce_stairs[facing=south,half=bottom,shape=straight]");
        in.put(107, 1, 209, "lantern[hanging=false]");
        in.pile(111, 199, 3);
        in.pile(110, 199, 2);
        in.pile(111, 200, 1);
    }

    /** La barricada de abajo, otra vez: cerraron bien la puerta. Las pisadas vienen de la ventana. */
    private static void barricade(Interior in) {
        in.ground(102, 215, 111, 229, BOARDS);
        in.ceiling(102, 215, 111, 229, CEILING, 0.08);
        for (int z = 218; z <= 226; z++) {
            int height = 4 - Math.abs(z - 222) / 2;
            if (z != 222) {
                in.pile(102, z, Math.min(3, height));
                in.pile(103, z, Math.min(3, height - 1));
            }
        }
        in.pile(104, 220, 1);
        in.pile(104, 225, 1);
        in.pile(105, 224, 1);
        // la ventana, abierta: las cortinas, hacia dentro, y el charco
        for (int z : new int[]{221, 225}) {
            in.put(111, 3, z, "white_wall_banner[facing=west]");
        }
        in.ground(109, 221, 111, 225, "mud");
        in.ground(106, 222, 108, 223, "mud", MUD);
        in.put(110, 1, 225, "lily_pad");
        in.footprints(108, 223, 103, 222);
        // donde se quedaron a esperar
        in.fill(108, 1, 228, 110, 1, 228, "gray_carpet");
        in.put(107, 1, 228, "lantern[hanging=false]");
        in.put(106, 1, 227, "flower_pot");
        in.board(104, 229, 109, 229, NORTH, new String[]{"Dentro: 14", "Fuera: uno", "", ""}, new String[]{"Dentro: 15", "", "", ""});
        in.sign(102, 2, 228, EAST, "birch", "Atrancad bien", "la puerta. Por", "ahí no va a", "entrar.");
        in.sign(111, 2, 220, WEST, "pale_oak", "Tenían razón.", "", "", "");
    }

    /** Las orlas: diez caras por curso, y en todas falta la misma. En la que aún no se ha hecho, es la única que está. */
    private static void classes(Interior in) {
        in.ground(102, 231, 111, 244, "dark_oak_planks", "dark_oak_planks", MUD);
        in.ceiling(102, 231, 111, 244, CEILING, 0.04);
        for (Orla o : ORLAS) {
            boolean last = o == ORLAS.get(ORLAS.size() - 1);
            for (int i = 0; i < 10; i++) {
                BlockPos f = o.face(i);
                int h = f.y() - 1 - 2 * InstitutoLayout.STOREY;
                if (o.x() > 101) {
                    in.put(o.x(), h, f.z(), "white_terracotta");
                    in.put(o.x(), 1, f.z(), "dark_oak_planks");
                }
                if ((i == MISSING) == last) {
                    in.put(f.x(), h, f.z(), "skeleton_wall_skull[facing=" + o.face().key() + "]");
                }
            }
            in.sign(o.x() + o.face().dx, 1, o.z() + 2, o.face(), last ? "pale_oak" : "birch", "Curso " + o.year(), last ? "Ya ha venido" : "Faltó a la foto", last ? "el primero." : "el de siempre.", "");
        }
        // la cámara, apuntando al taburete
        in.put(108, 1, 243, "spruce_fence");
        in.put(108, 2, 243, "dispenser[facing=west]");
        in.put(104, 1, 243, "birch_slab[type=bottom]");
        in.candles(102, 1, 243, "", 3, true);
        in.sign(106, 2, 244, NORTH, "pale_oak", "No se mueva.", "Falta la suya.", "", "");
        in.put(111, 1, 231, "barrel[facing=up]");
        in.put(111, 2, 231, "brown_candle[candles=3,lit=true]");
    }
}
