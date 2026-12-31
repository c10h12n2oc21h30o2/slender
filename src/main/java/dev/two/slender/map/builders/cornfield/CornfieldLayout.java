package dev.two.slender.map.builders.cornfield;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.logic.MazeGenerator;
import dev.two.slender.logic.Noise;
import dev.two.slender.map.Ambience;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.MapLight;
import dev.two.slender.map.SoundZone;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.map.gen.Note;
import dev.two.slender.map.gen.PageWall;
import dev.two.slender.map.gen.Place;
import dev.two.slender.map.gen.Post;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class CornfieldLayout {
    public static final int R = 76;
    public static final int TERRAIN = 88;
    public static final int WATER = -1;
    public static final int MILL_TOP = 16;
    public static final int FX = -42;
    public static final int FZ = -36;
    public static final int CELLS_X = 20;
    public static final int CELLS_Z = 17;
    public static final int MAZE_X2 = 39;
    public static final int MAZE_Z2 = 33;
    public static final List<Place> PLACES = List.of(new Place("casa", "Casa Roldán", 28, -62, 11), new Place("granero", "Granero", -26, -60, 12), new Place("silo", "Silo", -6, -67, 5), new Place("molino", "Molino", -62, -12, 4, 5), new Place("deposito", "Depósito", -52, -56, 4), new Place("circulo", "Círculo", 0, -2, 7), new Place("cosechadora", "Cosechadora", -22, 16, 4), new Place("calabazas", "Calabazas", 64, 22, 6), new Place("gallinero", "Gallinero", 12, -50, 4), new Place("pozo", "Pozo", 2, -58, 3), new Place("puente", "Puente", 0, 47, 0, -1), new Place("letrina", "Letrina", 44, -52, 3));
    public static final List<Place> SCARECROWS = List.of(new Place("espantapajaros1", "Espantapájaros", -28, -22, 3), new Place("espantapajaros2", "Espantapájaros", 26, -24, 3), new Place("espantapajaros3", "Espantapájaros", 28, 18, 3), new Place("espantapajaros4", "Espantapájaros", -6, 24, 3));
    public static final int[][] LOOP = new int[][]{{0, 40}, {48, 38}, {56, 0}, {48, -40}, {0, -42}, {-48, -40}, {-56, 0}, {-48, 38}, {0, 40}};
    public static final int[][][] SPURS = new int[][][]{{{0, 76}, {0, 40}}, {{0, 33}, {0, 40}}, {{0, -36}, {0, -42}}, {{-42, -2}, {-55, -2}}, {{39, -2}, {55, -2}}, {{-26, -42}, {-26, -49}}, {{28, -41}, {28, -53}}, {{0, -42}, {0, -55}}, {{44, -41}, {44, -49}}, {{-48, -41}, {-51, -51}}, {{0, -50}, {-6, -61}}, {{1, -46}, {12, -46}}, {{-54, -12}, {-58, -12}}, {{53, 22}, {57, 22}}};
    public static final int[][] BRIDGE = new int[][]{{0, 56}, {0, 42}};
    public static final int[][] STREAM = new int[][]{{-92, 47}, {-60, 52}, {-30, 46}, {0, 50}, {28, 45}, {58, 51}, {92, 47}};
    public static final int[][] SPAWNS = new int[][]{{-6, 70}, {-3, 72}, {0, 70}, {3, 72}, {6, 70}, {-4, 67}, {0, 66}, {4, 67}};
    static final List<String> CASA_0 = List.of("#################", "#k.mm.#...#.....#", "#.....#.L.#.sss.#", "W.....d...d.....W", "#.tt..#..^#..t..#", "#.tt..#..^#.....#", "W....L#..^#..L..W", "#.....#..^#.....#", "#c....d...d....r#", "#.....#...#.....#", "###W####d####W###");
    static final List<String> CASA_1 = List.of("#################", "#b...b#...#.bb..#", "#.....#.L.#.bb..#", "W..L..d...d.....W", "#.....#..o#..L..#", "#t....#..o#.....#", "#######..o#.....#", "#.....#..o#.....W", "#.u...#...d....t#", "W.....d...#.....#", "#################");
    static final List<String> GRANERO_0 = List.of("###############", "#hh.f.....f.hh#", "#hh.f.....f.hh#", "#......L......#", "#fff.......fff#", "W.w.f.....f.w.W", "#...f.....f...#", "#.............#", "#fff...L...fff#", "W.w.f.....f.w.W", "#...f.....f...#", "#.............#", "#^.....cc.....#", "#^.....cc.....#", "#^......L.....#", "#^............#", "#^.........hh.#", "#...........hh#", "#####DDDDD#####");
    static final List<String> GRANERO_1 = List.of("###############", "#hhh.....hhhhh#", "#hh.......hhhh#", "#......L....hh#", "#.............#", "W.............W", "#..........h..#", "#.............#", "#......L......#", "W.............W", "#hh...........#", "#.............#", "#o............#", "#o............#", "#o.....L......#", "#o............#", "#o..........h.#", "#...........hh#", "#####WWWWW#####");
    public static final FloorPlan CASA;
    public static final FloorPlan GRANERO;
    public static final int[][] BATTERIES_OUT;
    public static final int[][] BATTERIES_CASA;
    public static final int[][] BATTERIES_GRANERO;
    public static final List<Post> POSTS;
    public static final List<PageWall> PAGES;
    public static final List<Note> NOTES;
    public static final Note HOUSE_SIGN;
    public static final List<String> PHRASES;

    private CornfieldLayout() {
    }

    public static Place place(String name) {
        for (Place place : all()) {
            if (place.id().equals(name)) {
                return place;
            }
        }

        throw new IllegalArgumentException("Lugar desconocido: " + name);
    }

    public static List<Place> all() {
        ArrayList<Place> out = new ArrayList<>(PLACES);
        out.addAll(SCARECROWS);
        return out;
    }

    public static boolean inMaze(int x, int z) {
        return x >= -42 && x <= 39 && z >= -36 && z <= 33;
    }

    public static Heightmap terrain(long seed) {
        Heightmap out = new Heightmap(88, -1);
        out.hills(new Noise(seed), 60.0, 3, 1.5, 3.0, -1, 5);
        out.channel(STREAM, 1, 2);
        for (Place place : all()) {
            if (place.pad() > 0) {
                out.flatten(place.x(), place.z(), place.pad(), place.y() == Integer.MIN_VALUE ? out.at(place.x(), place.z()) : place.y(), place.id().equals("molino") ? 9 : 3);
            }
        }

        out.flattenRect(-9, 60, 9, 88, 0, 6);
        out.road(LOOP, 2);
        for (int[][] points : SPURS) {
            out.road(points, 1);
        }

        out.road(BRIDGE, 2);
        out.clampSlope();
        return out;
    }

    public static boolean[][] maze(long seed) {
        boolean[][] generate = MazeGenerator.generate(20, 17, 0.35, new Random(seed));
        for (Place place : all()) {
            if (inMaze(place.x(), place.z())) {
                int x = place.pad() + 1;
                MazeGenerator.carve(generate, gx(place.x() - x), gz(place.z() - x), gx(place.x() + x), gz(place.z() + x));
            }
        }

        int gx = gx(0);
        int gz = gz(-2);
        generate[gx][0] = true;
        generate[gx][generate[0].length - 1] = true;
        generate[0][gz] = true;
        generate[generate.length - 1][gz] = true;
        return generate;
    }

    public static int gx(int x) {
        return Math.floorDiv(x - -42, 2);
    }

    public static int gz(int z) {
        return Math.floorDiv(z - -36, 2);
    }

    public static boolean corn(boolean[][] oks, Heightmap heights, int x, int z) {
        if (inMaze(x, z) && !oks[gx(x)][gz(z)]) {
            return !heights.is(x, z, (byte)7);
        } else {
            return false;
        }
    }

    public static List<int[]> poles(Heightmap heights) {
        ArrayList<int[]> out = new ArrayList<>();
        int n = 0;

        for(int i = 0; i + 1 < LOOP.length; ++i) {
            double d = (double)LOOP[i][0];
            double d2 = (double)LOOP[i][1];
            double d3 = (double)LOOP[i + 1][0];
            double d4 = (double)LOOP[i + 1][1];
            int distance = (int)Math.ceil(Math.hypot(d3 - d, d4 - d2));

            for(int j = 0; j < distance; ++n) {
                if (n % 14 == 7) {
                    double d5 = d + (d3 - d) * j / distance;
                    double d6 = d2 + (d4 - d2) * j / distance;
                    double distance2 = Math.hypot(d5, d6);
                    int x = (int)Math.round(d5 + 4.0 * d5 / distance2);
                    int z = (int)Math.round(d6 + 4.0 * d6 / distance2);
                    if (poleFits(heights, x, z)) {
                        out.add(new int[]{x, z});
                    }
                }

                ++j;
            }
        }

        if (poleFits(heights, 4, 54)) {
            out.add(new int[]{4, 54});
        }

        return out;
    }

    private static boolean poleFits(Heightmap heights, int x, int z) {
        if (Math.abs(x) <= 73 && Math.abs(z) <= 73 && !inMaze(x, z)) {
            for(int i = -1; i <= 1; ++i) {
                for(int j = -1; j <= 1; ++j) {
                    if (heights.is(x + i, z + j, (byte)15)) {
                        return false;
                    }
                }
            }

            for (Post post : POSTS) {
                if (Math.abs(post.x() - x) <= 3 && Math.abs(post.z() - z) <= 3) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public static Ambience ambience(Heightmap heights) {
        ArrayList<SoundZone> sounds = new ArrayList<>();
        sounds.add(zone(heights, 0, -2, 42, "BLOCK_BAMBOO_STEP", 0.5F, 0.6F, 0.12));
        sounds.add(zone(heights, 0, -2, 46, "ENTITY_BAT_TAKEOFF", 0.3F, 0.6F, 0.03));
        sounds.add(zone(heights, -62, -12, 14, "BLOCK_CHAIN_STEP", 0.6F, 0.5F, 0.15));
        sounds.add(zone(heights, 12, -50, 10, "ENTITY_CHICKEN_HURT", 0.4F, 0.8F, 0.06));
        sounds.add(zone(heights, 0, 0, 90, "ITEM_ELYTRA_FLYING", 0.15F, 0.5F, 0.04));
        sounds.add(zone(heights, 0, 49, 14, "BLOCK_WATER_AMBIENT", 0.6F, 0.8F, 0.2));
        sounds.add(zone(heights, -26, -60, 14, "ENTITY_COW_AMBIENT", 0.3F, 0.5F, 0.03));
        sounds.add(zone(heights, 28, -62, 12, "BLOCK_WOODEN_DOOR_CLOSE", 0.4F, 0.7F, 0.03));
        sounds.add(zone(heights, 0, -2, 10, "BLOCK_BEACON_AMBIENT", 0.5F, 0.6F, 0.3));
        sounds.add(zone(heights, -22, 16, 8, "BLOCK_IRON_TRAPDOOR_CLOSE", 0.3F, 0.6F, 0.03));
        ArrayList<MapLight> lights = new ArrayList<>();
        Place place = place("molino");
        lights.add(new MapLight(new BlockPos(place.x(), place.y() + 16, place.z()), "blink"));
        lamps(lights, CASA, heights.at(place("casa").x(), place("casa").z()));
        lamps(lights, GRANERO, heights.at(place("granero").x(), place("granero").z()));
        for (int[] a : poles(heights)) {
            lights.add(new MapLight(new BlockPos(a[0], heights.at(a[0], a[1]) + 7, a[1]), "flicker"));
        }

        return new Ambience(sounds, lights, PHRASES);
    }

    private static void lamps(List<MapLight> mapLights, FloorPlan plan, int y) {
        for (FloorPlan.Cell cell : plan.cells('L')) {
            mapLights.add(new MapLight(new BlockPos(cell.x(), y + plan.lampDy(cell.floor()), cell.z()), "flicker"));
        }

    }

    private static SoundZone zone(Heightmap heights, int x, int z, int radius, String sound, float volume, float pitch, double chance) {
        return new SoundZone(new BlockPos(x, heights.at(x, z) + 1, z), radius, sound, volume, pitch, chance);
    }

    static {
        CASA = new FloorPlan(20, -67, 0, 4, List.of(CASA_0, CASA_1));
        GRANERO = new FloorPlan(-33, -69, 0, 5, List.of(GRANERO_0, GRANERO_1));
        BATTERIES_OUT = new int[][]{{-4, 58}, {10, 43}, {58, 30}, {60, -20}, {-60, 20}, {-58, -28}, {-44, -52}, {40, -46}, {66, 18}, {-30, -46}, {16, -56}, {-25, -22}, {29, -24}, {-19, 16}, {5, -2}};
        BATTERIES_CASA = new int[][]{{0, 22, -61}, {1, 33, -61}};
        BATTERIES_GRANERO = new int[][]{{0, -24, -56}, {1, -26, -62}};
        POSTS = List.of(new Post(-4, 43, "SOUTH", List.of("circulo", "casa", "molino", "calabazas")), new Post(-4, -45, "SOUTH", List.of("casa", "granero", "silo", "deposito")), new Post(-60, 4, "EAST", List.of("molino", "deposito", "cosechadora", "salida")), new Post(60, -6, "WEST", List.of("calabazas", "casa", "letrina", "salida")));
        PAGES = List.of(new PageWall("casa", -8, 2, -1, "EAST", "Cocina", "spruce_planks"), new PageWall("casa", 8, 2, 2, "WEST", "Salón", "spruce_planks"), new PageWall("casa", -5, 6, -5, "SOUTH", "Cuarto de los niños", "spruce_planks"), new PageWall("casa", 8, 6, 1, "WEST", "Cuarto de los padres", "spruce_planks"), new PageWall("granero", 7, 2, -2, "WEST", "Establo", "red_terracotta"), new PageWall("granero", 0, 7, -9, "SOUTH", "Pajar", "red_terracotta"), new PageWall("silo", -4, 2, 0, "EAST", "Silo", "light_gray_terracotta"), new PageWall("molino", -2, 2, 0, "EAST", "Molino", "cobblestone"), new PageWall("deposito", 2, 2, 2, "SOUTH", "Depósito de agua", "spruce_log"), new PageWall("circulo", 0, 2, 0, "SOUTH", "Círculo en el maíz", "polished_blackstone"), new PageWall("cosechadora", 0, 2, 1, "SOUTH", "Cosechadora", "yellow_concrete"), new PageWall("calabazas", 0, 2, -6, "SOUTH", "Huerto de calabazas", "spruce_planks"), new PageWall("gallinero", 0, 2, -2, "SOUTH", "Gallinero", "oak_planks"), new PageWall("pozo", 2, 2, 0, "EAST", "Pozo", "spruce_log"), new PageWall("puente", 2, 2, 1, "WEST", "Puente", "spruce_log"), new PageWall("letrina", 0, 2, -1, "SOUTH", "Letrina", "spruce_planks"), new PageWall("espantapajaros1", 0, 2, 0, "SOUTH", "Espantapájaros del oeste", "hay_block"), new PageWall("espantapajaros3", 0, 2, 0, "SOUTH", "Espantapájaros del este", "hay_block"));
        NOTES = List.of(new Note("casa", -7, 2, -3, "EAST", List.of("Familia Roldán", "Anselmo, Pilar,", "Marta y Tomás.", "Cosecha 1994."), "spruce_planks"), new Note("casa", -7, 6, -1, "EAST", List.of("Marta dibuja", "un hombre muy", "alto entre el", "maíz. Sin cara."), "spruce_planks"), new Note("casa", 7, 6, -3, "WEST", List.of("Anselmo salió", "a buscarlos.", "No volvió.", "P."), "spruce_planks"), new Note("granero", -6, 2, -3, "EAST", List.of("Las vacas no", "quieren entrar", "en el maíz.", ""), "red_terracotta"), new Note("granero", 6, 7, 2, "WEST", List.of("Tomás se", "escondía aquí.", "Dijo que lo", "veía venir."), "red_terracotta"), new Note("silo", 5, 2, 0, "EAST", List.of("Algo golpea", "el silo por", "dentro. Está", "vacío."), "light_gray_terracotta"), new Note("molino", 0, 2, 3, "SOUTH", List.of("El molino gira", "sin viento.", "Las cadenas", "suenan solas."), "cobblestone"), new Note("deposito", -2, 2, 3, "SOUTH", List.of("Desde arriba", "se ve un", "camino nuevo", "cada noche."), "spruce_log"), new Note("circulo", 0, 2, -1, "NORTH", List.of("Amaneció así.", "Nadie pisó", "el maíz.", ""), "polished_blackstone"), new Note("cosechadora", 0, 2, -2, "NORTH", List.of("Se paró sola", "a medio campo.", "La cabina", "estaba vacía."), "yellow_concrete"), new Note("calabazas", -2, 2, -5, "SOUTH", List.of("Marta talló", "todas las", "calabazas.", "Ninguna sonríe."), "spruce_planks"), new Note("gallinero", 3, 2, 0, "EAST", List.of("Las gallinas", "ya no ponen.", "Miran al maíz", "toda la noche."), "oak_planks"), new Note("pozo", -3, 2, 0, "WEST", List.of("No bajes", "el cubo", "de noche.", ""), "spruce_log"), new Note("puente", -1, 2, 1, "EAST", List.of("Al otro lado", "del arroyo no", "nos sigue.", "Eso creíamos."), "spruce_log"), new Note("letrina", 2, 2, 0, "EAST", List.of("No salgas", "de noche", "al retrete.", "Usa el orinal."), "spruce_planks"), new Note("espantapajaros2", 0, 2, 1, "SOUTH", List.of("Papá los puso", "para los", "cuervos.", "No eran ellos."), "hay_block"), new Note("espantapajaros4", 0, 2, 1, "SOUTH", List.of("Este no lo", "puso nadie.", "", ""), "hay_block"));
        HOUSE_SIGN = new Note("casa", 0, 3, 6, "SOUTH", List.of("", "GRANJA", "ROLDÁN", ""), "spruce_planks");
        PHRASES = List.of("EL MAÍZ SUSURRA", "NO ENTRES EN EL MAÍZ", "PAPÁ NO VOLVIÓ", "ESTÁ EN EL CÍRCULO", "LOS ESPANTAPÁJAROS MIRAN", "EL MOLINO GIRA SOLO", "MAMÁ ME LLAMA DEL MAÍZ", "NO TIENE CARA", "LAS GALLINAS CALLARON", "NINGUNA CALABAZA SONRÍE", "EL CAMINO CAMBIA", "ME HA VISTO");
    }
}
