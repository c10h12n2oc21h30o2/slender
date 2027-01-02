package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Builder;
import dev.two.slender.map.Zone;
import dev.two.slender.map.schem.Schematic;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Material;

/** Lo que cierra cada fase: sacos en las puertas, los pasos cubiertos, la valla de la calle y el agua de fuera. */
final class InstitutoSeals {
    /** El hueco de cada puerta de la calle: x1, z1, x2, z2. Todas miden tres de alto. */
    static final Map<InstitutoSections.Door, int[]> DOORS = Map.of(
            InstitutoSections.Door.A_PATIO, new int[]{116, 191, 117, 191}, InstitutoSections.Door.A_AVENIDA, new int[]{76, 205, 76, 206},
            InstitutoSections.Door.B_OESTE, new int[]{209, 140, 209, 141}, InstitutoSections.Door.B_SUR, new int[]{182, 184, 183, 184},
            InstitutoSections.Door.C_OESTE, new int[]{74, 91, 74, 92}, InstitutoSections.Door.C_ESTE, new int[]{141, 94, 141, 95},
            InstitutoSections.Door.P_NORTE, new int[]{199, 216, 200, 216}, InstitutoSections.Door.P_ESTE, new int[]{229, 229, 229, 230});
    private static final int GROUND = InstitutoLayout.GROUND;
    private static final int BARRIER_TOP = 17;
    /** La valla de la calle en la fase del patio, y las rejas del recinto por donde no se pasa. */
    private static final int STREET_X = 20;
    private static final int NORTH_Z = 125;
    private static final int SOUTH_Z = 275;

    /** Los tablones del patio: x, z de delante y hacia dónde miran (ver {@link Interior.Side}). */
    static final int[][] BOARDS = {{49, 194, 2}, {111, 256, 2}, {150, 131, 1}, {246, 170, 2}};
    /** Farolas de más en el patio: las del mapa suelto solo están en la entrada, y el resto era un descampado a oscuras. */
    static final int[][] LAMPS = {{96, 131}, {126, 131}, {159, 130}, {200, 129}, {240, 131}, {250, 160}, {242, 192}, {254, 222}, {240, 250}, {208, 271}, {175, 266},
            {146, 268}, {118, 262}, {88, 250}, {138, 206}, {138, 246}, {148, 170}, {148, 148}};
    /** Los faroles que alguien dejó en el suelo, junto a las demás páginas de fuera. */
    static final int[][] LANTERNS = {{32, 148}, {119, 192}, {143, 199}, {160, 227}, {192, 251}, {204, 196}};

    private InstitutoSeals() {
    }

    static void close(Builder b, InstitutoSections.Section s, Schematic school) {
        InstitutoPlaces.gate(b);
        for (InstitutoSections.Door door : InstitutoSections.Door.values()) {
            if (!s.open().contains(door)) {
                sandbags(b, DOORS.get(door));
            }
        }
        switch (s.phase()) {
            case 1 -> yard(b, school);
            case 2 -> {
                courtyard(b);
                passage(b, 202, 140, 208, 141, 201, 200);
            }
            case 3 -> passage(b, 69, 205, 75, 206, 68, 67);
            case 4 -> {
                b.air(142, GROUND + 1, 94, 142, GROUND + 3, 94);
                passage(b, 142, 94, 149, 95, 150, 151);
            }
            default -> {
                upstairs(b);
                SunkenVillage.build(b);
            }
        }
        if (s.water() > 0) {
            b.flood(Zone.of(new BlockPos(0, GROUND + 1, 0), new BlockPos(s.phase() == 5 ? InstitutoLayout.FENCE_X2 : school.width() - 1, GROUND + s.water(), school.length() - 1)),
                    List.of(new BlockPos(12, GROUND + 1, 200)));
        }
        if (s.phase() == 5) {
            SunkenVillage.plants(b);
        }
    }

    /** Sacos hasta la cintura y tablones encima. */
    private static void sandbags(Builder b, int[] d) {
        b.fill(d[0], GROUND + 1, d[1], d[2], GROUND + 2, d[3], "packed_mud");
        b.fill(d[0], GROUND + 3, d[1], d[2], GROUND + 3, d[3], "dark_oak_planks");
    }

    /**
     * Un pasillo cubierto de la puerta a ninguna parte: suelo seco, cristales por los que se ve hasta dónde llega el agua y, al fondo,
     * una puerta. Va a lo largo de x.
     *
     * @param end   la x de la pared del fondo
     * @param stop  la de detrás: la puerta del fondo no es maciza
     */
    private static void passage(Builder b, int x1, int z1, int x2, int z2, int end, int stop) {
        int from = Math.min(x1, end);
        int to = Math.max(x2, end);
        b.fill(x1, GROUND, z1, x2, GROUND, z2, "smooth_stone");
        b.fill(from, GROUND + 4, z1 - 1, to, GROUND + 4, z2 + 1, "light_gray_concrete");
        for (int z : new int[]{z1 - 1, z2 + 1}) {
            b.fill(from, GROUND + 1, z, to, GROUND + 1, z, "light_gray_concrete");
            b.fill(from, GROUND + 2, z, to, GROUND + 3, z, "glass");
        }
        b.air(x1, GROUND + 1, z1, x2, GROUND + 3, z2);
        b.fill(end, GROUND + 1, z1, end, GROUND + 3, z2, "light_gray_concrete");
        b.fill(stop, GROUND + 1, z1, stop, GROUND + 2, z2, "light_gray_concrete");
        boolean west = end < x1;
        for (int z = z1; z <= z2; z++) {
            String door = "iron_door[facing=" + (west ? "east" : "west") + ",hinge=" + (z == z1 == west ? "right" : "left") + ",open=false,powered=false,half=";
            b.set(end, GROUND + 1, z, door + "lower]");
            b.set(end, GROUND + 2, z, door + "upper]");
        }
        for (int x : new int[]{x1 + 1, x2 - 1}) {
            b.set(x, GROUND + 3, z1, "lantern[hanging=true]");
        }
    }

    /** El patio interior del B no tenía puerta: se le abren dos, una enfrente de la otra. */
    private static void courtyard(Builder b) {
        for (int z : new int[]{158, 170}) {
            b.air(198, GROUND + 1, z, 200, GROUND + 3, z);
        }
        b.set(199, GROUND + 1, 171, Material.AIR);
    }

    /** La mitad sur del recinto y la acera de la parada: lo demás queda al otro lado de la reja. */
    private static void yard(Builder b, Schematic school) {
        for (int z = NORTH_Z; z <= SOUTH_Z; z++) {
            b.fill(STREET_X, GROUND + 1, z, STREET_X, GROUND + 2, z, "spruce_fence[north=true,south=true]");
            b.fill(STREET_X, GROUND + 3, z, STREET_X, BARRIER_TOP, z, Material.BARRIER);
        }
        for (int x = STREET_X + 1; x <= InstitutoSections.DATA.get(0).bounds()[2] + 1; x++) {
            for (int z : new int[]{NORTH_Z, SOUTH_Z}) {
                if (school.isAir(x, GROUND + 1, z)) {
                    b.fill(x, GROUND + 1, z, x, GROUND + 2, z, "spruce_fence[east=true,west=true]");
                    b.set(x, GROUND + 3, z, Material.BARRIER);
                }
                b.fill(x, GROUND + 4, z, x, BARRIER_TOP, z, Material.BARRIER);
            }
        }
        for (int z = NORTH_Z + 1; z < SOUTH_Z; z++) {
            int x = school.isAir(268, GROUND + 1, z) ? 269 : 268;
            b.fill(x, GROUND + 4, z, x, BARRIER_TOP, z, Material.BARRIER);
        }
        // detrás de la persiana del B, un portal sin más salida
        b.fill(181, GROUND + 1, 180, 184, GROUND + 3, 180, "white_concrete");
        b.fill(181, GROUND + 1, 180, 181, GROUND + 3, 183, "white_concrete");
        b.fill(184, GROUND + 1, 180, 184, GROUND + 3, 183, "white_concrete");
        puddles(b, school);
        for (int[] c : LAMPS) {
            InstitutoPlaces.lamp(b, c[0], c[1]);
        }
        for (int[] c : BOARDS) {
            board(b, c[0], c[1], Interior.Side.values()[c[2]]);
        }
        for (int[] c : LANTERNS) {
            b.set(c[0], GROUND + 1, c[1], "lantern[hanging=false]");
        }
    }

    /** Un tablón de anuncios con tejadillo y farol: fuera casi no hay paredes, y sin luz no se ve la página. (x, z), delante. */
    private static void board(Builder b, int x, int z, Interior.Side face) {
        int bx = x - face.dx;
        int bz = z - face.dz;
        int sx = Math.abs(face.dz);
        int sz = Math.abs(face.dx);
        b.fill(x - sx, GROUND + 1, z - sz, x + sx, GROUND + 3, z + sz, Material.AIR);
        b.fill(bx - sx, GROUND + 1, bz - sz, bx + sx, GROUND + 3, bz + sz, "spruce_planks");
        b.fill(Math.min(x, bx) - sx, GROUND + 4, Math.min(z, bz) - sz, Math.max(x, bx) + sx, GROUND + 4, Math.max(z, bz) + sz, "dark_oak_slab[type=bottom]");
        b.set(x + sx, GROUND + 3, z + sz, "lantern[hanging=true]");
    }

    /** Charcos en la hierba, lejos de por donde se anda: se pisan, no se cae nadie en ellos. */
    private static void puddles(Builder b, Schematic school) {
        Random r = new Random(1958);
        for (int n = 0; n < 60; n++) {
            int cx = 40 + r.nextInt(226);
            int cz = 128 + r.nextInt(144);
            double wide = 1.6 + r.nextDouble() * 2.2;
            double deep = 1.6 + r.nextDouble() * 1.6;
            for (int x = (int) (cx - wide); x <= cx + wide; x++) {
                for (int z = (int) (cz - deep); z <= cz + deep; z++) {
                    if (Math.hypot((x - cx) / wide, (z - cz) / deep) <= 1 && grass(school, x, z)) {
                        b.set(x, GROUND, z, "mud_brick_slab[type=bottom,waterlogged=true]");
                        b.set(x, GROUND + 1, z, Material.AIR);
                    }
                }
            }
        }
    }

    /** Hierba con hierba alrededor y nada encima que se quede en el aire. */
    private static boolean grass(Schematic school, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                String above = school.state(x + dx, GROUND + 1, z + dz);
                if (!school.state(x + dx, GROUND, z + dz).contains("grass_block") || !school.isAir(x + dx, GROUND + 1, z + dz) && !above.contains("short_grass")) {
                    return false;
                }
            }
        }
        return true;
    }

    /** El rellano de la 1.ª: de la planta de abajo solo queda la escalera, y las demás puertas están tapadas por dentro. */
    private static void upstairs(Builder b) {
        int feet = 2 + InstitutoLayout.STOREY;
        b.fill(98, feet, 230, 100, feet + 3, 230, "dark_oak_planks");
        for (InstitutoLayout.Room r : InstitutoLayout.ROOMS) {
            if (r.building().equals("A") && r.floor() == 1 && r.sign() != null && r.doorZ() > 230) {
                b.fill(r.doorX(), feet, r.doorZ(), r.doorX(), feet + 1, r.doorZ(), "dark_oak_planks");
            }
        }
        UpperA.finish(b, UpperA.plan());
    }
}
