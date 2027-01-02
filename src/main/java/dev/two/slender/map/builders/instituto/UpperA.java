package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.FloorPlan;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

/**
 * Las plantas altas del edificio A, cerradas en el mapa suelto: la 2.ª («Las mismas aulas», {@link RoomsA2}), la 3.ª («La ciudad»,
 * {@link RoomsA3}) y una terraza en el tejado, del faro al borde del este. Solo están en la última fase de la noche. Las dos plantas
 * tienen el reparto de la 1.ª.
 */
final class UpperA {
    /** Las siete salas de cada planta; la puerta, en su pared. Los nombres de la 3.ª son los de sus casas. */
    static final List<InstitutoLayout.Room> ROOMS = List.of(
            new InstitutoLayout.Room("A", 2, "biblioteca", 72, 145, 97, 166, "MAPAS", 84, 166),
            new InstitutoLayout.Room("A", 2, "conserje", 72, 172, 84, 192, "CONSERJE", 84, 180),
            new InstitutoLayout.Room("A", 2, "aula", 88, 210, 97, 227, "AULA 2.01", 97, 218),
            new InstitutoLayout.Room("A", 2, "aula", 88, 227, 97, 245, "AULA 2.02", 97, 235),
            new InstitutoLayout.Room("A", 2, "aula", 101, 198, 112, 214, "AULA 2.03", 101, 206),
            new InstitutoLayout.Room("A", 2, "aula", 101, 214, 112, 230, "AULA 2.04", 101, 222),
            new InstitutoLayout.Room("A", 2, "profes", 101, 230, 112, 245, "ORLAS", 101, 233),
            new InstitutoLayout.Room("A", 3, "capilla", 72, 145, 97, 166, "CAPILLA", 84, 166),
            new InstitutoLayout.Room("A", 3, "taberna", 72, 172, 84, 192, "TABERNA", 84, 180),
            new InstitutoLayout.Room("A", 3, "alcoba", 88, 210, 97, 227, "ALCOBA", 97, 218),
            new InstitutoLayout.Room("A", 3, "cocina_casa", 88, 227, 97, 245, "COCINA", 97, 235),
            new InstitutoLayout.Room("A", 3, "escuela", 101, 198, 112, 214, "ESCUELA", 101, 206),
            new InstitutoLayout.Room("A", 3, "telar", 101, 214, 112, 230, "TELAR", 101, 222),
            new InstitutoLayout.Room("A", 3, "septima", 101, 230, 112, 245, "LA SÉPTIMA", 101, 233));
    /** La escalera nueva de la 1.ª a la 2.ª, al fondo del pasillo; la de la planta baja acaba al lado. */
    private static final int NEW_STAIRS_X = 98;
    private static final int OLD_STAIRS_X = 100;
    private static final int STAIRS_Z1 = 238;
    private static final int STAIRS_Z2 = 242;
    /** El pie del tejado: los pies de quien sale a la terraza. */
    private static final int ROOF = 2 + 4 * InstitutoLayout.STOREY;
    private static final int RAIL_TOP = ROOF + 9;
    /** La pared del este; el ala norte, más estrecha, y dónde acaba. */
    private static final int EAST_WALL = 112;
    private static final int NORTH_WING = 108;
    private static final int WING_END = 198;

    private UpperA() {
    }

    /** El A entero, de la planta baja a la terraza. */
    static FloorPlan plan() {
        List<List<String>> floors = new ArrayList<>();
        for (int i = 0; i <= 4; i++) {
            floors.add(new ArrayList<>(InstitutoLayout.rows("maps/instituto/A" + i + ".txt")));
        }
        int[] corner = InstitutoLayout.BUILDINGS.get("A");
        for (int z = STAIRS_Z1; z <= STAIRS_Z2; z++) {
            String row = floors.get(1).get(z - corner[1]);
            int at = NEW_STAIRS_X - corner[0];
            floors.get(1).set(z - corner[1], row.substring(0, at) + '^' + row.substring(at + 1));
        }
        return new FloorPlan(corner[0], corner[1], 0, InstitutoLayout.STOREY, floors);
    }

    /**
     * Lo que el plano no dice: la escalera nueva, donde la 1.ª tiene taquillas; el agua en el último escalón de la planta baja (con
     * barrera, que no se baje a nado), los muebles y la terraza.
     */
    static void finish(Builder b, FloorPlan plan) {
        int floor = 1 + InstitutoLayout.STOREY;
        b.air(NEW_STAIRS_X, floor + 1, STAIRS_Z1, NEW_STAIRS_X, floor + InstitutoLayout.STOREY, STAIRS_Z2);
        b.air(NEW_STAIRS_X, floor + 1, STAIRS_Z2 + 1, NEW_STAIRS_X, floor + InstitutoLayout.STOREY - 1, STAIRS_Z2 + 2);
        for (int step = 0; step < InstitutoLayout.STOREY; step++) {
            b.fill(NEW_STAIRS_X, floor + 1, STAIRS_Z2 - step, NEW_STAIRS_X, floor + 1 + step, STAIRS_Z2 - step, "white_concrete");
            b.stairs(NEW_STAIRS_X, floor + 1 + step, STAIRS_Z2 - step, "polished_andesite_stairs", "north");
        }
        for (int z = STAIRS_Z1; z <= STAIRS_Z2; z++) {
            b.set(OLD_STAIRS_X, floor, z, Material.WATER);
            b.fill(OLD_STAIRS_X, floor + 1, z, OLD_STAIRS_X, floor + InstitutoLayout.STOREY - 1, z, Material.BARRIER);
        }
        RoomsA2.furnish(Interior.upper(2, Campus.sink(b)));
        RoomsA3.furnish(Interior.upper(3, Campus.sink(b)));
        openWindows(b);
        terrace(b, plan);
    }

    /** La ventana por la que entró en el 2.04 y las del telar, por las que suben los hilos desde el agua. Con barrera: nadie salta. */
    private static void openWindows(Builder b) {
        int second = 2 + 2 * InstitutoLayout.STOREY;
        int third = 2 + 3 * InstitutoLayout.STOREY;
        b.fill(EAST_WALL, second + 1, 222, EAST_WALL, second + 2, 224, Material.BARRIER);
        for (int z : new int[]{224, 225, 227, 228}) {
            b.set(EAST_WALL, third + 2, z, Material.BARRIER);
            b.fill(EAST_WALL + 1, InstitutoLayout.GROUND + 1, z, EAST_WALL + 1, third + 2, z, "iron_chain[axis=y]");
        }
    }

    /**
     * La terraza. Donde da a la calle, una barandilla de reja por la que se ve el pueblo; hacia el tejado, un pretil. Encima, barrera,
     * para que nadie acabe fuera.
     */
    private static void terrace(Builder b, FloorPlan plan) {
        for (int z = plan.minZ() - 1; z <= plan.maxZ() + 1; z++) {
            for (int x = plan.minX() - 1; x <= plan.maxX() + 1; x++) {
                if (plan.at(4, x, z) != ' ' || !besideTerrace(plan, x, z)) {
                    continue;
                }
                boolean alongZ = x == EAST_WALL || x == NORTH_WING && z < WING_END;
                if (alongZ || z == WING_END && x >= NORTH_WING) {
                    b.set(x, ROOF, z, alongZ ? InstitutoSections.SHUTTER_Z : "iron_bars[east=true,west=true]");
                } else {
                    b.fill(x, ROOF, z, x, ROOF + 1, z, "light_gray_concrete");
                }
                b.fill(x, ROOF + (alongZ || z == WING_END && x >= NORTH_WING ? 1 : 2), z, x, RAIL_TOP, z, Material.BARRIER);
            }
        }
        int[] beacon = InstitutoLayout.BEACON;
        b.fill(beacon[0], ROOF, beacon[2], beacon[0], beacon[1] - 1, beacon[2], "iron_bars");
        // faroles de la escalera al faro
        for (int[] c : new int[][]{{100, 195}, {103, 198}, {94, 198}, {100, 205}, {94, 205}}) {
            b.set(c[0], ROOF, c[1], "lantern[hanging=false]");
        }
        // el puesto de Xosé: una silla mirando al pueblo, la libreta y su termo
        b.set(109, ROOF, 202, "birch_stairs[facing=west,half=bottom,shape=straight]");
        b.set(109, ROOF, 203, "lectern[facing=west,has_book=true]");
        b.set(110, ROOF, 201, "lantern[hanging=false]");
        b.set(109, ROOF, 201, "flower_pot");
        // la chimenea de la caldera, los aparatos y la antena
        b.fill(106, ROOF, 204, 107, ROOF + 2, 205, "bricks");
        b.fill(106, ROOF + 3, 204, 107, ROOF + 3, 205, "smooth_stone_slab[type=bottom]");
        Campus.sink(b).put(108, ROOF + 1, 204, "pale_oak_wall_sign[facing=east]", List.of("Desde aquí se", "les ve a todos.", "Y ellos, a mí.", "X. Lamas"));
        b.fill(104, ROOF, 196, 105, ROOF, 197, "light_gray_concrete");
        b.fill(104, ROOF + 1, 196, 105, ROOF + 1, 197, "iron_trapdoor[facing=north,half=bottom,open=false]");
        b.fill(93, ROOF, 193, 93, ROOF + 4, 193, "iron_bars");
        b.set(93, ROOF + 5, 193, "lightning_rod[facing=up]");
    }

    private static boolean besideTerrace(FloorPlan plan, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (plan.at(4, x + dx, z + dz) != ' ') {
                    return true;
                }
            }
        }
        return false;
    }
}
