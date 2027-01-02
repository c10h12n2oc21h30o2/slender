package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.MapBuilder;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.SoftCache;
import dev.two.slender.map.SpotRules;
import dev.two.slender.map.Zone;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Las cinco fases de la Noche del instituto, como dato. Todo en coordenadas del plano: el suelo de la calle es y = 1 y los pies
 * de quien está en la planta n, y = 2 + 5n.
 */
public final class InstitutoSections {
    /** Las puertas de la calle que no son la salida ni están tapadas. */
    enum Door { A_PATIO, A_AVENIDA, B_OESTE, B_SUR, C_OESTE, C_ESTE, P_NORTE, P_ESTE }

    /**
     * @param bounds  x1, z1, x2, z2 de la zona de juego
     * @param low     por debajo de esta altura se vuelve al inicio
     * @param water   cuántos bloques de agua hay fuera; 0, charcos
     * @param open    puertas de la calle que se quedan abiertas
     * @param spawns  x, y, z de los pies y hacia dónde se mira
     * @param pages   dónde cuelga cada página (delante de su pared)
     * @param gate    los bloques que desaparecen al tener las páginas
     */
    record Section(String id, String name, String icon, int phase, int[] bounds, int low, int water, Set<Door> open, int[][] spawns, List<PageSpot> pages,
                   int[][] batteries, BlockPos altar, List<BlockPos> gate, String gateBlock, Zone exit) {
    }

    private static final String SHUTTER_X = "minecraft:iron_bars[east=true,north=false,south=false,waterlogged=false,west=true]";
    static final String SHUTTER_Z = "minecraft:iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]";

    static final List<Section> DATA = List.of(
            new Section("ins_patio", "El patio", "OAK_LEAVES", 1, new int[]{21, 126, 268, 274}, InstitutoLayout.LOWEST, 0, Set.of(Door.P_NORTE, Door.P_ESTE),
                    new int[][]{{26, 2, 143, -90}, {28, 2, 144, -90}, {26, 2, 146, -90}, {28, 2, 147, -90}, {26, 2, 149, -90}, {28, 2, 150, -90}, {24, 2, 145, -90}, {24, 2, 148, -90}},
                    List.of(page(32, 3, 146, "WEST", "Parada de autobús"), page(49, 3, 194, "WEST", "Tablón de la verja"),
                            page(117, 3, 192, "SOUTH", "Puerta tapiada del A"), page(111, 3, 256, "WEST", "Tablón del sur"), page(142, 3, 199, "SOUTH", "Canasta"),
                            page(150, 3, 131, "SOUTH", "Tablón del norte"), page(160, 3, 226, "EAST", "Pista cubierta"),
                            page(192, 3, 250, "WEST", "Pista cubierta, al fondo"), page(204, 3, 195, "WEST", "Muro del B"), page(246, 3, 170, "WEST", "Tablón del este"),
                            page(202, 3, 251, "NORTH", "Pabellón, bajo el marcador"), page(212, 3, 259, "WEST", "Vestuario 1"), page(219, 3, 253, "SOUTH", "Vestuario 2")),
                    new int[][]{{34, 2, 153}, {62, 2, 200}, {120, 2, 202}, {110, 2, 252}, {133, 2, 262}, {176, 2, 240}, {205, 2, 240}, {221, 2, 258}, {250, 2, 200}, {154, 2, 134}, {163, 2, 171}, {110, 2, 128}}, new BlockPos(142, 2, 228), box(182, 2, 184, 183, 4, 184), SHUTTER_X, zone(182, 2, 181, 183, 4, 182)),
            new Section("ins_b", "Edificio B", "LIME_TERRACOTTA", 2, new int[]{171, 133, 229, 206}, 0, 1, Set.of(),
                    new int[][]{{180, 2, 180, 180}, {182, 2, 180, 180}, {184, 2, 180, 180}, {186, 2, 180, 180}, {181, 2, 182, 180}, {183, 2, 182, 180}, {185, 2, 182, 180}, {187, 2, 182, 180}},
                    List.of(page(217, 3, 165, "NORTH", "Comedor"), page(210, 8, 148, "EAST", "Aula de música"), page(222, 3, 190, "NORTH", "Aula B.01"),
                            page(221, 3, 204, "NORTH", "Aula B.02"), page(176, 3, 159, "SOUTH", "Aula B.03"), page(221, 3, 176, "NORTH", "Cocina"),
                            page(183, 3, 171, "SOUTH", "Pasillo del patio"), page(212, 3, 181, "WEST", "Vestíbulo"), page(208, 3, 151, "WEST", "Pasillo del comedor"),
                            page(174, 3, 182, "NORTH", "Pasillo de los aseos"), page(222, 8, 151, "SOUTH", "Aula de plástica"), page(227, 8, 181, "WEST", "Aula B.11"),
                            page(224, 8, 204, "NORTH", "Aula B.12")),
                    new int[][]{{225, 7, 139}, {225, 7, 202}, {220, 2, 170}, {195, 2, 149}, {211, 2, 191}, {173, 2, 160}, {214, 7, 157}, {212, 2, 138}, {225, 7, 182}, {201, 2, 168}}, new BlockPos(196, 2, 164), box(209, 2, 140, 209, 4, 141), SHUTTER_Z, zone(202, 2, 140, 203, 4, 141)),
            new Section("ins_a", "Edificio A", "LIGHT_BLUE_TERRACOTTA", 3, new int[]{69, 138, 132, 245}, 0, 2, Set.of(),
                    new int[][]{{114, 2, 190, 180}, {116, 2, 190, 180}, {118, 2, 190, 180}, {114, 2, 188, 180}, {116, 2, 188, 180}, {118, 2, 188, 180}, {115, 2, 186, 180}, {117, 2, 186, 180}},
                    List.of(page(81, 3, 198, "NORTH", "Conserjería"), page(86, 3, 152, "WEST", "Sala de profesores"), page(78, 3, 171, "SOUTH", "Dirección"),
                            page(119, 3, 156, "WEST", "Aula 0.03"), page(102, 3, 182, "EAST", "Aula 0.05"), page(124, 3, 171, "SOUTH", "Cafetería"),
                            page(90, 3, 210, "NORTH", "Vestíbulo"), page(107, 3, 213, "NORTH", "Aula 0.08"), page(106, 3, 228, "NORTH", "Aula 0.09"),
                            page(86, 8, 165, "NORTH", "Biblioteca"), page(83, 8, 183, "WEST", "Laboratorio"), page(96, 8, 211, "SOUTH", "Aula 1.01"),
                            page(105, 8, 229, "NORTH", "Aula 1.04")),
                    new int[][]{{77, 2, 139}, {93, 2, 243}, {75, 7, 178}, {126, 2, 146}, {83, 2, 209}, {111, 7, 220}, {97, 2, 162}, {95, 7, 193}, {81, 7, 156}, {129, 2, 168}}, new BlockPos(94, 2, 201), box(76, 2, 205, 76, 4, 206), SHUTTER_Z, zone(69, 2, 205, 70, 4, 206)),
            new Section("ins_c", "Edificio C", "ORANGE_TERRACOTTA", 4, new int[]{74, 21, 149, 117}, 0, 3, Set.of(),
                    new int[][]{{76, 2, 91, -90}, {76, 2, 92, -90}, {78, 2, 91, -90}, {78, 2, 92, -90}, {80, 2, 91, -90}, {80, 2, 92, -90}, {82, 2, 91, -90}, {82, 2, 92, -90}},
                    List.of(page(120, 3, 91, "NORTH", "Salón de actos"), page(115, 3, 107, "WEST", "Taller 2"), page(79, 8, 44, "NORTH", "Aula de informática"),
                            page(83, 3, 31, "WEST", "Aula C.01"), page(81, 3, 68, "NORTH", "Aula C.03"), page(83, 3, 82, "SOUTH", "Pasillo de secretaría"),
                            page(96, 3, 91, "NORTH", "Departamentos"), page(86, 3, 97, "SOUTH", "Taller 1"), page(131, 3, 104, "WEST", "Taller 3"),
                            page(83, 8, 60, "WEST", "Aula C.11"), page(89, 8, 31, "EAST", "Aula C.12"), page(102, 8, 91, "NORTH", "Aula C.14"),
                            page(127, 8, 91, "NORTH", "Aula C.15"), page(113, 8, 97, "SOUTH", "Aula C.17")),
                    new int[][]{{93, 7, 23}, {138, 2, 98}, {109, 7, 116}, {78, 7, 57}, {113, 7, 82}, {82, 7, 113}, {95, 2, 45}, {105, 2, 98}, {77, 2, 30}, {126, 2, 115}}, new BlockPos(96, 2, 94), box(141, 2, 94, 141, 4, 95), SHUTTER_Z, zone(148, 2, 94, 149, 4, 95)),
            new Section("ins_arriba", "Arriba", "BELL", 5, new int[]{72, 138, 112, 245}, 6, 4, Set.of(Door.A_PATIO, Door.A_AVENIDA),
                    new int[][]{{99, 7, 231, 0}, {98, 7, 232, 0}, {100, 7, 232, 0}, {99, 7, 233, 0}, {98, 7, 233, 0}, {100, 7, 234, 0}, {99, 7, 235, 0}, {100, 7, 236, 0}},
                    List.of(page(86, 13, 165, "NORTH", "Sala de mapas"), page(83, 13, 182, "WEST", "Cuarto del conserje"), page(85, 13, 173, "EAST", "Rellano de la 2.ª"),
                            page(92, 13, 209, "NORTH", "Punto de reunión"), page(94, 13, 226, "NORTH", "Aula 2.01"), page(96, 13, 237, "WEST", "Aula 2.02"),
                            page(106, 13, 199, "SOUTH", "Aula 2.03"), page(106, 13, 215, "SOUTH", "Aula 2.04"), page(106, 13, 231, "SOUTH", "Orlas"),
                            page(86, 18, 165, "NORTH", "Capilla"), page(83, 18, 182, "WEST", "Taberna"), page(85, 18, 174, "EAST", "Plaza del pozo"),
                            page(93, 18, 226, "NORTH", "Alcoba"), page(96, 18, 237, "WEST", "Cocina"), page(106, 18, 199, "SOUTH", "Escuela"),
                            page(106, 18, 215, "SOUTH", "Telar"), page(106, 18, 231, "SOUTH", "La séptima")),
                    new int[][]{{76, 17, 148}, {95, 17, 190}, {109, 17, 222}, {76, 12, 174}, {91, 17, 241}, {96, 12, 157}, {90, 12, 214}, {109, 12, 204}, {89, 17, 169}, {76, 17, 187}}, new BlockPos(92, 12, 180), box(101, 17, 196, 101, 18, 197), SHUTTER_Z, zone(95, 22, 199, 99, 24, 203)));

    public static final List<String> IDS = DATA.stream().map(Section::id).toList();
    private static final SoftCache<Map<String, int[]>> FLOORS = new SoftCache<>(() -> FloorTable.resource("maps/instituto/suelo.gz"));

    private InstitutoSections() {
    }

    /** ¿Es un mapa al que se entra suelto? Estas fases, solo jugando su noche. */
    public static boolean playedAlone(String id) {
        return !IDS.contains(id);
    }

    /** Las cinco fases, en orden; registra también dónde puede aparecer Slender en cada una. */
    public static List<MapBuilder> all() {
        Map<String, int[]> floors = FLOORS.get();
        List<MapBuilder> out = new ArrayList<>();
        for (Section s : DATA) {
            InstitutoSection b = new InstitutoSection(s, floors.getOrDefault(s.id(), new int[0]));
            SpotRules.register(s.id(), b::slenderCanStand);
            out.add(b);
        }
        return List.copyOf(out);
    }

    private static List<BlockPos> box(int x1, int y1, int z1, int x2, int y2, int z2) {
        List<BlockPos> out = new ArrayList<>();
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    out.add(new BlockPos(x, y, z));
                }
            }
        }
        return List.copyOf(out);
    }

    private static PageSpot page(int x, int y, int z, String facing, String label) {
        return new PageSpot(new BlockPos(x, y, z), facing, label);
    }

    private static Zone zone(int x1, int y1, int z1, int x2, int y2, int z2) {
        return Zone.of(new BlockPos(x1, y1, z1), new BlockPos(x2, y2, z2));
    }
}
