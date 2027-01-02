package dev.two.slender.map.builders.instituto;

import static dev.two.slender.map.builders.instituto.Interior.Side.EAST;
import static dev.two.slender.map.builders.instituto.Interior.Side.NORTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.SOUTH;
import static dev.two.slender.map.builders.instituto.Interior.Side.WEST;

import dev.two.slender.map.builders.instituto.Interior.Side;
import java.util.List;

/**
 * Edificio A, tercera planta, «La ciudad»: aquí arriba no hay clases desde hace años. El pasillo es una calle del pueblo de la
 * laguna, seca y con luz: seis casas, una por cada uno de los que faltan, y la séptima. Como en RoomsA0, coordenadas del plano. Puro.
 */
final class RoomsA3 {
    private static final String[] PLASTER = {"calcite"};
    private static final String[] COBBLE = {"cobblestone", "mossy_cobblestone", "cobblestone"};
    private static final String[] STREET = {"cobblestone", "cobblestone", "mossy_cobblestone", "andesite"};
    private static final String PLATE = "heavy_weighted_pressure_plate";
    /** Los sitios de la mesa de la séptima: tantos como jugadores caben. */
    static final List<int[]> SEATS = List.of(new int[]{104, 239}, new int[]{105, 239}, new int[]{106, 239}, new int[]{107, 239},
            new int[]{104, 240}, new int[]{105, 240}, new int[]{106, 240}, new int[]{107, 240});

    /** La altura de esos platos, en el plano: encima de la mesa. */
    static final int PLATES = 1 + 3 * InstitutoLayout.STOREY + 2;

    private RoomsA3() {
    }

    static void furnish(Interior in) {
        in.walls(72, 138, 112, 245, COBBLE, PLASTER, PLASTER, new String[]{"stripped_dark_oak_wood"});
        square(in);
        street(in);
        washhouse(in);
        belfry(in);
        chapel(in);
        tavern(in);
        school(in);
        bedroom(in);
        loomRoom(in);
        kitchen(in);
        seventh(in);
    }

    /** La fachada de una casa: su puerta, su número y quién vive en ella. */
    private static void house(Interior in, String sign, String door, int number, String who) {
        InstitutoLayout.Room r = UpperA.ROOMS.stream().filter(q -> q.sign().equals(sign)).findFirst().orElseThrow();
        in.frontDoor(r.doorX(), r.doorZ(), door);
        RoomsA2.plate(in, r, who.isEmpty() ? "pale_oak" : "dark_oak", number + " · " + sign, "", "Aquí vive", who.isEmpty() ? "..." : who);
    }

    /** Una ventana de dos en una pared que va a lo largo de z, con sus contraventanas por el lado de la calle. */
    private static void window(Interior in, int x, int z, Side street, String glass) {
        for (int h = 2; h <= 3; h++) {
            in.inWall(x, h, z, glass + "[north=true,south=true]");
            in.inWall(x, h, z + 1, glass + "[north=true,south=true]");
            for (int side : new int[]{z - 1, z + 2}) {
                in.put(x + street.dx, h, side, "spruce_trapdoor[facing=" + street.key() + ",half=bottom,open=true]");
            }
        }
    }

    // ------------------------------------------------------------------ la calle

    private static void square(Interior in) {
        in.ground(73, 167, 107, 198, STREET);
        in.ceiling(73, 167, 96, 192, "polished_blackstone_slab", 0);
        in.ceiling(85, 193, 100, 198, "polished_blackstone_slab", 0);
        // el pozo
        in.fill(90, 1, 180, 92, 1, 182, "mossy_cobblestone");
        in.ground(91, 181, 91, 181, "black_concrete");
        in.put(91, 1, 181, "air");
        in.fill(90, 2, 181, 90, 3, 181, "spruce_fence");
        in.fill(92, 2, 181, 92, 3, 181, "spruce_fence");
        in.fill(90, 4, 180, 92, 4, 182, "spruce_slab[type=bottom]");
        in.put(91, 3, 181, "iron_chain[axis=y]");
        in.put(91, 2, 181, "lantern[hanging=true]");
        in.sign(91, 1, 183, SOUTH, "pale_oak", "Di tu nombre.", "Contesta otro.", "", "");
        // el puesto de los faroles
        in.fill(95, 1, 172, 95, 1, 176, "spruce_planks");
        for (int z : new int[]{172, 174, 176}) {
            in.put(95, 2, z, "lantern[hanging=false]");
        }
        in.put(95, 2, 173, "candle[candles=3,lit=true]");
        in.put(95, 2, 175, "sea_pickle[pickles=3,waterlogged=false]");
        for (int z = 172; z <= 176; z++) {
            for (int x = 94; x <= 96; x++) {
                in.put(x, 4, z, z % 2 == 0 ? "red_wool" : "white_wool");
            }
        }
        in.sign(94, 1, 174, WEST, "birch", "SE CAMBIAN", "linternas por", "compañía", "");
        // geranios, que alguien riega
        for (int[] c : new int[][]{{73, 167}, {73, 171}, {96, 188}, {89, 197}, {85, 194}, {107, 197}}) {
            in.put(c[0], 1, c[1], "composter[level=7]");
            in.put(c[0], 2, c[1], "potted_red_tulip");
        }
        in.fill(74, 1, 171, 80, 1, 171, "stone_brick_slab[type=bottom]");
        in.sign(85, 3, 190, EAST, "dark_oak", "ANTIOQUÍA", "Vecinos: 6", "Camas: 7", "");
        in.sign(85, 2, 190, EAST, "pale_oak", "La secaron. Nos", "subimos a", "esperar.", "");
        for (int[] c : new int[][]{{84, 168}, {76, 169}, {92, 189}, {93, 197}, {88, 178}}) {
            in.put(c[0], 4, c[1], "lantern[hanging=true]");
        }
    }

    private static void street(Interior in) {
        in.ground(98, 199, 100, 244, STREET);
        in.ground(99, 199, 99, 244, "smooth_stone", "andesite", "smooth_stone");
        in.ceiling(98, 199, 100, 244, "polished_blackstone_slab", 0);
        // la ropa tendida de fachada a fachada
        for (int z : new int[]{208, 220, 240}) {
            in.fill(98, 4, z, 100, 4, z, "iron_chain[axis=x]");
            in.put(99, 3, z, (z == 220 ? "blue" : "white") + "_wall_banner[facing=south]");
        }
        for (int z = 200; z <= 244; z += 5) {
            int x = z % 2 == 0 ? 98 : 100;
            if (in.at(x, z) == '.') {
                in.put(x, 4, z, "lantern[hanging=true]");
            }
        }
        for (int[] c : new int[][]{{98, 208}, {100, 208}, {98, 220}, {100, 224}, {98, 244}, {100, 230}}) {
            in.put(c[0], 1, c[1], "composter[level=7]");
            in.put(c[0], 2, c[1], in.pick("potted_red_tulip", "potted_white_tulip", "potted_blue_orchid"));
        }
        in.sign(100, 3, 199, WEST, "dark_oak", "RÚA DO MEDIO", "Seis casas", "con luz", "");
        in.sign(100, 2, 199, WEST, "pale_oak", "y la tuya", "", "", "");
    }

    /** El lavadero: aquí lavan un traje, y el agua no se aclara. */
    private static void washhouse(Interior in) {
        in.ground(89, 199, 96, 209, "stone_bricks", "mossy_stone_bricks", "stone_bricks");
        in.ceiling(89, 199, 96, 209, "spruce_slab", 0);
        for (int x = 91; x <= 94; x++) {
            in.put(x, 1, 204, "water_cauldron[level=" + (x == 93 ? 3 : 2) + "]");
            in.put(x, 1, 203, "stone_brick_slab[type=top]");
            in.put(x, 1, 205, "stone_brick_slab[type=top]");
        }
        in.put(90, 1, 204, "stone_bricks");
        in.put(95, 1, 204, "stone_bricks");
        in.put(90, 2, 204, "lantern[hanging=false]");
        in.fill(92, 2, 203, 94, 2, 203, "black_carpet");
        in.put(91, 2, 205, "white_carpet");
        in.fill(90, 4, 208, 95, 4, 208, "iron_chain[axis=x]");
        for (int x = 90; x <= 95; x += 2) {
            in.put(x, 3, 208, "white_wall_banner[facing=north]");
        }
        in.put(95, 3, 208, "black_wall_banner[facing=north]");
        in.sign(96, 2, 203, WEST, "birch", "LAVADERO", "Blanca: lunes", "Negra: la noche", "que venga");
        in.sign(96, 2, 206, WEST, "pale_oak", "Mangas de dos", "metros. No cabe", "en la pila.", "");
    }

    /** El pie del campanario, tras la reja: la cuerda, la campana y la escalera al tejado. */
    private static void belfry(Interior in) {
        in.walls(101, 193, 107, 198, COBBLE, new String[]{"stone_bricks", "mossy_stone_bricks"}, new String[]{"stone_bricks"}, new String[]{"stone_bricks", "cracked_stone_bricks"});
        in.ground(102, 194, 107, 197, "stone_bricks", "mossy_stone_bricks");
        in.ground(107, 193, 107, 193, "stone_bricks");
        in.put(103, 4, 195, "bell[attachment=ceiling,facing=west]");
        in.fill(103, 2, 195, 103, 3, 195, "iron_chain[axis=y]");
        in.put(102, 1, 194, "barrel[facing=up]");
        in.put(102, 2, 194, "lantern[hanging=false]");
        in.sign(107, 2, 196, WEST, "pale_oak", "Él tiraba de la", "cuerda. Ahora", "sube sola.", "");
        in.sign(100, 2, 195, WEST, "dark_oak", "CAMPANARIO", "Sale al tejado.", "Se abre con las", "páginas.");
    }

    // ------------------------------------------------------------------ las casas

    /** La capilla: seis velas encendidas, una por cada uno, y la séptima sin encender. La santa no tiene cara. */
    private static void chapel(Interior in) {
        in.walls(72, 166, 97, 166, COBBLE, new String[]{"stone_bricks"}, new String[]{"stone_bricks", "mossy_stone_bricks"}, new String[]{"stone_bricks"});
        house(in, "CAPILLA", "dark_oak_door", 1, "Carme");
        for (int x : new int[]{77, 91}) {
            for (int h = 2; h <= 3; h++) {
                in.inWall(x, h, 166, "blue_stained_glass_pane[east=true,west=true]");
            }
        }
        in.ground(73, 146, 96, 165, "stone_bricks", "stone_bricks", "cracked_stone_bricks");
        in.ceiling(73, 146, 96, 165, "dark_oak_slab", 0);
        in.ground(84, 150, 85, 165, "blue_terracotta");
        for (int z = 153; z <= 163; z += 2) {
            for (int x = 76; x <= 93; x++) {
                if (x < 83 || x > 86) {
                    in.chair(x, z, NORTH, "dark_oak");
                }
            }
        }
        // el altar, y la santa detrás
        in.ground(80, 146, 89, 149, "polished_diorite");
        in.fill(82, 1, 148, 87, 1, 148, "smooth_quartz");
        for (int x : new int[]{84, 85}) {
            in.fill(x, 1, 146, x, 2, 146, "dark_prismarine");
        }
        // la cabeza es solo la capucha
        in.put(84, 3, 146, "dark_prismarine_stairs[facing=east,half=bottom,shape=straight]");
        in.put(85, 3, 146, "dark_prismarine_stairs[facing=west,half=bottom,shape=straight]");
        for (int i = 0; i < 7; i++) {
            in.put(81 + i + (i > 2 ? 1 : 0), 1, 150, "red_candle[candles=1,lit=" + (i < 6) + "]");
        }
        in.put(82, 2, 148, "candle[candles=4,lit=true]");
        in.put(87, 2, 148, "candle[candles=4,lit=true]");
        in.put(86, 2, 148, "bell[attachment=floor,facing=north]");
        in.put(89, 1, 151, "lectern[facing=south,has_book=true]");
        in.put(82, 1, 165, "water_cauldron[level=3]");
        in.sign(80, 2, 165, NORTH, "birch", "Salmo 69", "Las aguas han", "entrado hasta", "el alma.");
        in.sign(90, 2, 165, NORTH, "pale_oak", "Seis velas dan", "luz. La otra se", "enciende cuando", "bajes.");
    }

    /** La taberna: una partida a medias. Son cuatro sillas, y han repartido para cinco. */
    private static void tavern(Interior in) {
        in.walls(73, 172, 84, 192, COBBLE, new String[]{"spruce_planks"}, new String[]{"spruce_planks"}, new String[]{"stripped_spruce_wood"});
        house(in, "TABERNA", "spruce_door", 2, "Suso");
        window(in, 84, 176, EAST, "yellow_stained_glass_pane");
        in.ground(73, 173, 83, 191, "spruce_planks", "spruce_planks", "stripped_spruce_wood");
        in.ceiling(73, 173, 83, 191, "dark_oak_slab", 0);
        // la barra y las cubas
        for (int x = 73; x <= 80; x++) {
            in.fill(x, 1, 173, x, 2, 173, "barrel[facing=south]");
            in.put(x, 3, 173, x % 3 == 0 ? "flower_pot" : "spruce_slab[type=bottom]");
        }
        in.fill(74, 1, 176, 80, 1, 176, "dark_oak_planks");
        in.fill(80, 1, 174, 80, 1, 175, "dark_oak_planks");
        in.put(75, 2, 176, "flower_pot");
        in.put(77, 2, 176, "candle[candles=2,lit=true]");
        in.put(79, 2, 176, "brewing_stand");
        for (int x = 75; x <= 79; x += 2) {
            in.put(x, 1, 178, "spruce_slab[type=bottom]");
        }
        // la partida
        in.table(78, 186, 79, 187, "spruce");
        in.put(78, 2, 186, PLATE);
        in.put(79, 2, 187, PLATE);
        in.put(79, 2, 186, "lantern[hanging=false]");
        in.put(78, 2, 187, "flower_pot");
        in.chair(77, 186, EAST, "spruce");
        in.chair(80, 187, WEST, "spruce");
        in.chair(78, 185, SOUTH, "spruce");
        in.chair(79, 188, NORTH, "spruce");
        in.stairs(81, 1, 189, NORTH, "spruce", true);
        in.table(74, 190, 75, 190, "spruce");
        in.put(74, 2, 190, "candle[candles=1,lit=true]");
        in.chair(75, 191, NORTH, "spruce");
        in.put(83, 1, 191, "jukebox[has_record=true]");
        in.put(83, 1, 173, "smoker[facing=south,lit=true]");
        in.sign(83, 2, 186, WEST, "pale_oak", "Juegan cuatro y", "reparten cinco.", "No mires tus", "cartas.");
        in.sign(79, 3, 174, SOUTH, "birch", "VINO: 3 PTAS.", "AGUA: la que", "traigas dentro", "");
    }

    /** La escuela de 1958: la primera lección es abrir la boca. */
    private static void school(Interior in) {
        in.walls(101, 199, 101, 214, COBBLE, new String[]{"smooth_sandstone"}, new String[]{"smooth_sandstone"}, new String[]{"stripped_oak_wood"});
        house(in, "ESCUELA", "jungle_door", 3, "Iria");
        window(in, 101, 202, WEST, "glass_pane");
        window(in, 101, 210, WEST, "glass_pane");
        in.ground(102, 199, 111, 213, "birch_planks");
        in.ceiling(102, 199, 111, 213, "oak_slab", 0);
        in.board(108, 199, 111, 199, SOUTH, new String[]{"Lección 1", "abrir la boca", "Lección 2", "no cerrarla"});
        // los pupitres de dos, con su pizarrín
        String[] slates = {"a", "a g u a", "agua", "agua", "a  a", "..."};
        int n = 0;
        for (int z : new int[]{203, 207, 210}) {
            for (int x : new int[]{103, 108}) {
                if (z != 207 || x != 103) {
                    in.fill(x, 1, z, x + 1, 1, z, "spruce_slab[type=top]");
                    in.card(x + 1, 2, z, SOUTH, "dark_oak", "", slates[n], "", "");
                    in.put(x, 2, z, "black_carpet");
                    in.chair(x, z + 1, NORTH, "spruce");
                    in.chair(x + 1, z + 1, NORTH, "spruce");
                }
                n++;
            }
        }
        in.put(106, 1, 212, "smoker[facing=north,lit=true]");
        in.fill(106, 2, 212, 106, 4, 212, "polished_blackstone_wall[up=true]");
        // el castigado, de cara al rincón
        in.put(111, 1, 213, "mud_brick_wall[up=true]");
        in.put(111, 2, 213, "skeleton_skull[rotation=14]");
        in.sign(109, 2, 213, NORTH, "pale_oak", "Castigado por", "contener la", "respiración.", "");
        in.sign(102, 2, 208, EAST, "birch", "Hoy es 12 de", "junio de 1958.", "Mañana también.", "");
        in.books(102, 1, 213, EAST);
        in.books(102, 2, 213, EAST);
    }

    /** La alcoba: una cama de cuatro metros, y al lado una pequeña con la sábana abierta. */
    private static void bedroom(Interior in) {
        house(in, "ALCOBA", "oak_door", 4, "Brais");
        window(in, 97, 213, EAST, "glass_pane");
        window(in, 97, 223, EAST, "glass_pane");
        in.ground(89, 211, 96, 226, "oak_planks", "stripped_oak_wood", "oak_planks");
        in.ceiling(89, 211, 96, 226, "spruce_slab", 0);
        in.fill(90, 1, 218, 95, 1, 222, "gray_carpet");
        in.fill(89, 1, 211, 91, 3, 211, "dark_oak_planks");
        in.fill(89, 1, 212, 91, 1, 213, "white_wool");
        in.fill(89, 1, 214, 91, 1, 220, "red_wool");
        in.fill(89, 2, 212, 91, 2, 212, "white_carpet");
        // el bulto: está dormido, y le salen los pies
        in.fill(90, 2, 214, 90, 2, 219, "red_carpet");
        in.put(90, 2, 213, "smooth_quartz_slab[type=bottom]");
        in.fill(90, 1, 221, 91, 1, 221, "polished_blackstone_slab[type=top]");
        // la tuya
        in.put(95, 1, 212, "white_bed[facing=east,part=foot]");
        in.put(96, 1, 212, "white_bed[facing=east,part=head]");
        in.put(96, 1, 211, "spruce_slab[type=top]");
        in.put(96, 2, 211, "candle[candles=1,lit=true]");
        // el ropero
        in.fill(95, 1, 225, 96, 3, 225, "dark_oak_planks");
        in.put(95, 1, 226, "black_wool");
        in.put(95, 2, 226, "black_wool");
        in.put(90, 1, 225, "decorated_pot[facing=north]");
        in.put(90, 2, 225, "potted_white_tulip");
        in.sign(96, 2, 216, WEST, "birch", "CARPINTERO", "Cama de cuatro", "metros. Duerme", "encogido.");
        in.sign(96, 2, 221, WEST, "pale_oak", "La pequeña es la", "tuya. La luz la", "apaga él.", "");
    }

    /** El telar: los hilos entran por la ventana. Vienen del agua, son negros y no se acaban. */
    private static void loomRoom(Interior in) {
        in.walls(101, 214, 112, 229, COBBLE, new String[]{"stripped_birch_wood"}, new String[]{"stripped_birch_wood"}, new String[]{"stripped_dark_oak_wood"});
        house(in, "TELAR", "birch_door", 5, "Noa");
        window(in, 101, 217, WEST, "glass_pane");
        window(in, 101, 225, WEST, "glass_pane");
        in.ground(102, 215, 111, 229, "dark_oak_planks", "spruce_planks", "dark_oak_planks");
        in.ceiling(102, 215, 111, 229, "spruce_slab", 0);
        in.fill(105, 1, 223, 105, 3, 223, "stripped_oak_log[axis=y]");
        in.fill(105, 1, 229, 105, 3, 229, "stripped_oak_log[axis=y]");
        in.fill(105, 3, 224, 105, 3, 228, "stripped_oak_log[axis=z]");
        in.fill(105, 1, 224, 105, 1, 228, "black_wool");
        in.fill(105, 2, 224, 105, 2, 228, "black_stained_glass_pane[north=true,south=true]");
        in.fill(104, 1, 224, 104, 1, 228, "black_carpet");
        for (int z = 224; z <= 228; z++) {
            in.fill(106, 3, z, 111, 3, z, "iron_chain[axis=x]");
        }
        in.chair(103, 226, EAST, "oak");
        for (int z : new int[]{215, 216, 217}) {
            in.put(111, 1, z, "loom[facing=west]");
        }
        in.put(103, 1, 229, "composter[level=8]");
        in.put(102, 1, 229, "black_wool");
        in.put(102, 2, 229, "black_wool");
        in.put(102, 1, 215, "candle[candles=3,lit=true]");
        in.sign(102, 2, 220, EAST, "birch", "El hilo sube", "solo. Aquí solo", "tiramos.", "");
        in.sign(102, 2, 224, EAST, "pale_oak", "No es hilo. Es", "pelo, y todavía", "crece.", "");
    }

    /** La cocina: el caldo lleva hirviendo desde 1958. */
    private static void kitchen(Interior in) {
        in.walls(97, 227, 97, 245, COBBLE, new String[]{"bricks"}, new String[]{"bricks"}, new String[]{"stripped_dark_oak_wood"});
        house(in, "COCINA", "acacia_door", 6, "Xosé");
        window(in, 97, 231, EAST, "orange_stained_glass_pane");
        window(in, 97, 241, EAST, "orange_stained_glass_pane");
        in.ground(89, 228, 96, 244, "terracotta", "terracotta", "brown_terracotta");
        in.ceiling(89, 228, 96, 244, "dark_oak_slab", 0);
        // la lareira
        for (int x : new int[]{90, 94}) {
            in.fill(x, 1, 228, x, 3, 229, "bricks");
        }
        in.fill(91, 4, 229, 94, 4, 229, "bricks");
        in.ground(91, 228, 93, 228, "shroomlight");
        in.ground(91, 229, 93, 229, "stone_bricks");
        in.put(91, 1, 228, "campfire[facing=north,lit=false,signal_fire=false]");
        in.put(93, 1, 228, "campfire[facing=north,lit=false,signal_fire=false]");
        in.put(92, 1, 228, "water_cauldron[level=3]");
        in.fill(92, 2, 228, 92, 4, 228, "iron_chain[axis=y]");
        // la mesa, con el pan y un cuenco de más
        in.table(93, 239, 94, 243, "oak");
        in.put(93, 2, 240, "cake[bites=1]");
        in.put(94, 2, 242, "candle[candles=2,lit=true]");
        for (int z : new int[]{239, 241, 243}) {
            in.put(94, 2, z == 241 ? 240 : z, PLATE);
            in.chair(95, z, WEST, "oak");
        }
        in.put(93, 2, 242, PLATE);
        in.put(96, 1, 228, "smoker[facing=south,lit=true]");
        in.put(95, 1, 228, "crafting_table");
        in.put(96, 2, 228, "flower_pot");
        in.put(89, 1, 229, "barrel[facing=up]");
        in.put(89, 1, 230, "barrel[facing=east]");
        in.put(89, 2, 229, "pumpkin");
        in.fill(89, 1, 242, 89, 1, 244, "barrel[facing=east]");
        for (int x = 90; x <= 95; x += 2) {
            in.put(x, 4, 233, "hanging_roots");
        }
        in.sign(96, 2, 229, WEST, "birch", "RECETA", "Agua de abajo,", "sal de los ojos.", "Remover 13 años.");
        in.sign(96, 2, 240, WEST, "pale_oak", "Come algo antes", "de bajar. Abajo", "no hay fuego.", "");
    }

    /** La séptima: a oscuras, limpia y recién puesta. En la mesa está la linterna de Xosé, encendida. */
    private static void seventh(Interior in) {
        String[] dark = {"polished_deepslate"};
        in.walls(101, 230, 112, 245, new String[]{"deepslate_bricks"}, dark, dark, new String[]{"deepslate_tiles"});
        house(in, "LA SÉPTIMA", "pale_oak_door", 7, "");
        window(in, 101, 237, WEST, "black_stained_glass_pane");
        window(in, 101, 242, WEST, "black_stained_glass_pane");
        in.ground(102, 231, 111, 244, "dark_oak_planks");
        in.ceiling(102, 231, 111, 244, "dark_oak_slab", 0);
        in.fill(103, 1, 237, 109, 1, 242, "red_carpet");
        in.table(103, 239, 108, 240, "dark_oak");
        for (int[] c : SEATS) {
            in.put(c[0], 2, c[1], PLATE);
            in.chair(c[0], c[1] == 239 ? 238 : 241, c[1] == 239 ? SOUTH : NORTH, "dark_oak");
        }
        in.put(103, 2, 239, "candle[candles=3,lit=true]");
        in.put(108, 2, 240, "candle[candles=3,lit=true]");
        in.put(108, 2, 239, "lantern[hanging=false]");
        // quien preside no cabe en la silla
        in.fill(110, 1, 239, 110, 1, 240, "polished_blackstone_stairs[facing=east,half=bottom,shape=straight]");
        in.fill(111, 1, 239, 111, 3, 240, "polished_blackstone");
        // las perchas: cada uno tiene la suya
        for (int x = 108; x <= 111; x++) {
            in.put(x, 2, 231, "tripwire_hook[facing=south]");
            in.put(x, 3, 231, "tripwire_hook[facing=south]");
        }
        in.fill(108, 1, 231, 111, 1, 231, "dark_oak_slab[type=bottom]");
        in.fill(104, 1, 244, 108, 1, 244, "chiseled_bookshelf[facing=north]");
        in.put(105, 2, 244, "potted_white_tulip");
        in.put(107, 2, 244, "candle[candles=1,lit=true]");
        in.sign(102, 2, 235, EAST, "birch", "Dejen aquí las", "linternas. Ya", "no harán falta.", "");
        in.sign(102, 2, 240, EAST, "pale_oak", "Os ha costado", "llegar. Se sirve", "cuando estéis", "todos.");
        in.put(102, 1, 244, "decorated_pot[facing=east]");
        in.put(102, 2, 244, "potted_wither_rose");
    }
}
