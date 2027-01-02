package dev.two.slender.map.builders.instituto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.logic.WayOut;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.Zone;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.map.gen.Place;
import dev.two.slender.map.schem.Schematic;
import dev.two.slender.map.schem.SchematicReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** Los interiores nuevos del instituto (1.22), sin servidor: que se pueda jugar en ellos y que cada sala sea la suya. */
class InteriorTest {
    /**
     * Un edificio ya rehecho: sus plantas de abajo arriba, por dónde se entra y las páginas que guarda.
     *
     * @param first la primera de sus plantas: las altas del A van aparte, que solo están en la noche
     */
    private record Building(String name, String place, int first, FloorPlan plan, List<FloorPlan.Stair> stairs, List<Consumer<Interior>> floors, BlockPos street, int pages) {
        Building(String name, String place, List<Consumer<Interior>> floors, BlockPos street, int pages) {
            this(name, place, 0, InstitutoLayout.plan(name), InstitutoLayout.plan(name).stairs(), floors, street, pages);
        }

        boolean upper() {
            return this.first > 0;
        }

        int last() {
            return this.first + this.floors.size() - 1;
        }

        /** Las plantas, una detrás de otra como en InstitutoBuilder. */
        List<Interior> furnish(Map<BlockPos, String> world) {
            return this.furnish(world, new HashMap<>());
        }

        /** @param written lo que dice cada cartel */
        List<Interior> furnish(Map<BlockPos, String> world, Map<BlockPos, List<String>> written) {
            List<Interior> out = new ArrayList<>();
            for (Consumer<Interior> rooms : this.floors) {
                Interior.Sink sink = (x, y, z, state, lines) -> {
                    world.put(new BlockPos(x, y, z), state);
                    if (lines == null) {
                        written.remove(new BlockPos(x, y, z));
                    } else {
                        written.put(new BlockPos(x, y, z), lines);
                    }
                };
                Interior in = this.upper() ? Interior.upper(this.first + out.size(), sink) : new Interior(this.name, out.size(), sink);
                rooms.accept(in);
                out.add(in);
            }
            return out;
        }

        List<InstitutoLayout.Room> rooms() {
            if (this.upper()) {
                return UpperA.ROOMS;
            }
            List<InstitutoLayout.Room> out = new ArrayList<>(InstitutoLayout.ROOMS.stream().filter(r -> r.building().equals(this.name)).toList());
            if (this.name.equals("P")) {
                out.add(new InstitutoLayout.Room("P", 0, "pista", 196, 216, 229, 252, null, 0, 0));
            }
            return out;
        }

        /** El edificio sin muebles, con su escalera, como lo deja PlanPainter. */
        boolean open(int x, int y, int z) {
            int floor = Math.floorDiv(y - 1, InstitutoLayout.STOREY);
            int h = Math.floorMod(y - 1, InstitutoLayout.STOREY);
            if (floor < this.first || floor > this.last()) {
                return false;
            }
            for (FloorPlan.Stair stair : this.stairs) {
                if (stair.floor() == floor && stair.contains(x, z)) {
                    return h > 1 + stair.index(x, z);
                }
            }
            char c = this.plan.at(floor, x, z);
            if (c == 'o') {
                return true;
            }
            return h > 0 && (c == '.' || c == 'L' && h < 4 || (c == 'd' || c == 'D' || c == 'E') && h <= 2);
        }

        boolean blocked(Map<BlockPos, String> world, int x, int y, int z) {
            String s = world.get(new BlockPos(x, y, z));
            return s == null ? !this.open(x, y, z) : solid(s);
        }

        /** Las páginas de sus plantas, delante de su pared y a la altura del mundo. */
        List<PageSpot> hung() {
            if (this.upper()) {
                return InstitutoSections.DATA.get(4).pages();
            }
            return InstitutoLayout.PAGES.stream().filter(p -> p.place().equals(this.place)).map(p -> {
                Interior.Side face = Interior.Side.valueOf(p.facing());
                Place at = InstitutoLayout.place(p.place());
                return new PageSpot(new BlockPos(at.x() + p.dx() + face.dx, 1 + p.dy(), at.z() + p.dz() + face.dz), p.facing(), p.label());
            }).toList();
        }

        /** El edificio con sus muebles, tal como lo mira el juego al calcular los caminos: arriba se llega por la escalera. */
        WayOut way(Map<BlockPos, String> world) {
            WayOut.Cells cells = (x, y, z) -> {
                String s = world.get(new BlockPos(x, y, z));
                return s != null ? BlockShape.of(s) : this.open(x, y, z) ? BlockShape.EMPTY : BlockShape.of("stone");
            };
            Zone all = new Zone(new BlockPos(this.plan.minX() - 2, -6, this.plan.minZ() - 2), new BlockPos(this.plan.maxX() + 2, 24, this.plan.maxZ() + 2));
            return WayOut.compute(cells, List.of(this.street), all, new Zone(this.street, this.street.offset(1, 2, 0)), (x, z) -> true);
        }
    }

    private static final List<Building> DONE = List.of(
            new Building("A", "a", List.of(RoomsA0::furnish, RoomsA1::furnish), new BlockPos(116, 2, 190), 6),
            new Building("B", "b", List.of(RoomsB0::furnish, RoomsB1::furnish), new BlockPos(182, 2, 184), 2),
            new Building("C", "c", List.of(RoomsC0::furnish, RoomsC1::furnish), new BlockPos(74, 2, 91), 3),
            new Building("P", "poli", List.of(RoomsP0::furnish), new BlockPos(199, 2, 216), 1),
            new Building("A", "a", 2, UpperA.plan(), UpperA.plan().stairs(), List.of(RoomsA2::furnish, RoomsA3::furnish), new BlockPos(99, 12, 237), 17));
    private static final Building HALL = DONE.get(3);
    private static final Building UPPER = DONE.get(4);

    /** Los pies de quien está de pie en esa planta. */
    private static int feet(int floor) {
        return 2 + floor * InstitutoLayout.STOREY;
    }

    private static String name(InstitutoLayout.Room r) {
        return r.building() + r.floor() + " " + (r.sign() == null ? r.kind() : r.sign()) + " " + r.x1() + "," + r.z1();
    }

    @Test
    void everyDoorPageAndBatteryCanBeReachedOnFoot() {
        List<String> bad = new ArrayList<>();
        for (Building b : DONE) {
            Map<BlockPos, String> world = new HashMap<>();
            List<Interior> floors = b.furnish(world);
            WayOut way = b.way(world);
            for (InstitutoLayout.Room r : b.rooms()) {
                int free = 0;
                int out = 0;
                int y = feet(r.floor());
                for (int x = r.x1() + 1; x < r.x2(); x++) {
                    for (int z = r.z1() + 1; z < r.z2(); z++) {
                        if (b.plan().at(r.floor(), x, z) != '.' || b.blocked(world, x, y, z)) {
                            continue;
                        }
                        free++;
                        out += way.place(x + 0.5, y, z + 0.5) == WayOut.Place.OUT ? 1 : 0;
                    }
                }
                if (out < 40 && out < free * 0.9 || out < free * 0.75) {
                    bad.add(name(r) + ": se llega a " + out + " de " + free);
                }
            }
            for (int floor = 0; floor < floors.size(); floor++) {
                for (int[] c : floors.get(floor).wanted()) {
                    if (way.place(c[0] + 0.5, feet(b.first() + floor), c[1] + 0.5) != WayOut.Place.OUT) {
                        bad.add("no se llega a " + c[0] + "," + c[1] + " en la planta " + (b.first() + floor) + " del " + b.name());
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Él mide tres bloques: en cada sala tiene que haber sitio de sobra donde aparecer. */
    @Test
    void heFitsStandingInEveryRoom() {
        List<String> bad = new ArrayList<>();
        for (Building b : DONE) {
            Map<BlockPos, String> world = new HashMap<>();
            b.furnish(world);
            for (InstitutoLayout.Room r : b.rooms()) {
                int y = feet(r.floor());
                int cells = 0;
                int fit = 0;
                for (int x = r.x1() + 1; x < r.x2(); x++) {
                    for (int z = r.z1() + 1; z < r.z2(); z++) {
                        cells++;
                        fit += b.blocked(world, x, y, z) || b.blocked(world, x, y + 1, z) || b.blocked(world, x, y + 2, z) ? 0 : 1;
                    }
                }
                if (fit < cells * 0.25) {
                    bad.add(name(r) + ": cabe en " + fit + " de " + cells);
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    @Test
    void nothingIsPutOutsideTheRoomsNorOnItsReservedCells() {
        for (Building b : DONE) {
            for (Interior in : b.furnish(new HashMap<>())) {
                assertEquals(List.of(), in.lost());
            }
        }
    }

    /** Desde cinco pasos por delante, a la altura de los ojos, no hay nada entre quien busca y la página. */
    @Test
    void pagesAreSeenFromTheMiddleOfTheRoom() {
        List<String> bad = new ArrayList<>();
        for (Building b : DONE) {
            Map<BlockPos, String> world = new HashMap<>();
            b.furnish(world);
            for (PageSpot p : b.hung()) {
                Interior.Side face = Interior.Side.valueOf(p.facing());
                assertEquals(3, Math.floorMod(p.pos().y(), InstitutoLayout.STOREY), p.label() + ": a la altura de los ojos");
                for (int k = 0; k < 5; k++) {
                    BlockPos cell = p.pos().offset(face.dx * k, 0, face.dz * k);
                    if (b.blocked(world, cell.x(), cell.y(), cell.z())) {
                        bad.add(p.label() + ": estorba " + world.get(cell) + " a " + (k + 1));
                    }
                }
            }
            assertEquals(b.pages(), b.hung().size());
        }
        assertEquals(List.of(), bad);
    }

    @Test
    void noTwoRoomsAreAlike() {
        Map<Set<String>, String> seen = new HashMap<>();
        List<String> bad = new ArrayList<>();
        for (Building b : DONE) {
            Map<BlockPos, String> world = new HashMap<>();
            b.furnish(world);
            for (InstitutoLayout.Room r : b.rooms()) {
                Set<String> kinds = new TreeSet<>();
                world.forEach((p, s) -> {
                    if (r.contains(p.x(), p.z()) && p.y() >= feet(r.floor()) - 1 && p.y() <= feet(r.floor()) + 2) {
                        kinds.add(s.replaceAll("\\[.*", ""));
                    }
                });
                if (kinds.size() < 7) {
                    bad.add(name(r) + " tiene poco: " + kinds);
                }
                String other = seen.put(kinds, name(r));
                if (other != null) {
                    bad.add(name(r) + " es igual que " + other);
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Un marco que no sea una página confunde a quien las busca, y los Display no se ven en Bedrock. */
    @Test
    void onlyPlainBlocks() {
        for (Building b : DONE) {
            Map<BlockPos, String> world = new HashMap<>();
            b.furnish(world);
            assertTrue(world.size() > 3500 * b.floors().size(), "bloques: " + world.size());
            assertFalse(world.values().stream().anyMatch(s -> s.contains("frame") || s.contains("barrier")));
            Set<String> doors = new HashSet<>();
            world.forEach((p, s) -> {
                if (s.contains("half=lower") && !world.getOrDefault(p.offset(0, 1, 0), "").equals(s.replace("half=lower", "half=upper"))) {
                    doors.add("media puerta en " + p);
                }
            });
            assertEquals(Set.of(), doors);
        }
    }

    /** En una línea caben unas 17 letras, y en un cartel colgante, 10; lo que sobra no se ve. */
    @Test
    void whatIsWrittenFitsOnItsSign() {
        List<String> bad = new ArrayList<>();
        for (Building b : DONE) {
            Map<BlockPos, String> world = new HashMap<>();
            Map<BlockPos, List<String>> written = new HashMap<>();
            b.furnish(world, written);
            written.forEach((p, lines) -> {
                int most = world.get(p).contains("hanging_sign") ? 10 : 17;
                if (lines.size() > 4 || lines.stream().anyMatch(l -> l.length() > most) || lines.stream().allMatch(String::isBlank)) {
                    bad.add(b.name() + " " + p + ": " + lines);
                }
            });
        }
        assertEquals(List.of(), bad);
    }

    /** Todo cartel de pared tiene detrás una pared o un mueble que lo sujete. */
    @Test
    void noSignHangsFromThinAir() {
        List<String> bad = new ArrayList<>();
        for (Building b : DONE) {
            Map<BlockPos, String> world = new HashMap<>();
            Map<BlockPos, List<String>> written = new HashMap<>();
            b.furnish(world, written);
            written.forEach((p, lines) -> {
                String s = world.get(p);
                if (s.contains("_wall_sign")) {
                    Interior.Side back = Interior.Side.valueOf(s.replaceAll(".*facing=([a-z]+).*", "$1").toUpperCase(java.util.Locale.ROOT)).back();
                    if (!b.blocked(world, p.x() + back.dx, p.y(), p.z() + back.dz)) {
                        bad.add(b.name() + " " + p + ": " + lines);
                    }
                }
            });
        }
        assertEquals(List.of(), bad);
    }

    /** En el bosque del C.17 un cartel dice cuántos árboles hay: quien los cuente tiene que encontrar esos, y uno que no lo es. */
    @Test
    void theForestHasAsManyTreesAsItSays() {
        Map<BlockPos, String> world = new HashMap<>();
        Map<BlockPos, List<String>> written = new HashMap<>();
        DONE.get(2).furnish(world, written);
        long trees = world.entrySet().stream().filter(e -> e.getKey().x() > 105 && e.getKey().z() > 96 && e.getKey().y() == feet(1)
                && e.getValue().startsWith("pale_oak_log")).count();
        assertTrue(trees >= 18, "árboles: " + trees);
        assertTrue(written.values().stream().anyMatch(l -> l.contains("Hoy hay " + trees)), "árboles: " + trees);
    }

    private static Map<BlockPos, String> hall() {
        Map<BlockPos, String> world = new HashMap<>();
        HALL.furnish(world);
        return world;
    }

    /** BlockShape da el aire por un bloque de altura cero. */
    private static boolean solid(String state) {
        int shape = BlockShape.of(state);
        return BlockShape.blocks(shape) && BlockShape.hi(shape) > 0;
    }

    private static boolean wet(String state) {
        return state != null && BlockShape.wet(BlockShape.of(state));
    }

    /** Por debajo del suelo de la calle no hay nada: el agua de la pista tiene que estar metida en algo. */
    @Test
    void theWaterUnderTheCourtStaysIn() {
        Map<BlockPos, String> world = hall();
        List<String> bad = new ArrayList<>();
        int deepest = 1;
        for (Map.Entry<BlockPos, String> e : world.entrySet()) {
            BlockPos p = e.getKey();
            if (!wet(e.getValue()) || p.y() > 1) {
                continue;
            }
            deepest = Math.min(deepest, p.y());
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                BlockPos next = p.offset(d[0], d[1], d[2]);
                String s = world.get(next);
                boolean ground = s == null && (next.y() == 0 || next.y() == 1);
                if (!ground && !wet(s) && (s == null || !solid(s))) {
                    bad.add(p + " se sale por " + next + ": " + s);
                }
            }
        }
        assertEquals(List.of(), bad);
        assertTrue(deepest <= -3, "honda: " + deepest);
        assertTrue(world.keySet().stream().allMatch(p -> p.y() >= InstitutoLayout.LOWEST), "no se sale del mapa por abajo");
    }

    /** Al abrir la bóveda por dentro, la cubierta que se ve desde fuera sigue entera. */
    @Test
    void theRoofOfTheHallStaysClosed() {
        Schematic school = SchematicReader.resource("maps/instituto.schem");
        Map<BlockPos, String> world = hall();
        List<String> bad = new ArrayList<>();
        int highest = 0;
        for (Map.Entry<BlockPos, String> e : world.entrySet()) {
            BlockPos p = e.getKey();
            if (p.y() < 6 || solid(e.getValue())) {
                continue;
            }
            highest = Math.max(highest, p.y());
            for (int[] d : new int[][]{{0, 1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}}) {
                BlockPos next = p.offset(d[0], d[1], d[2]);
                String s = world.get(next);
                if (s == null && !solid(school.state(next.x(), next.y(), next.z()))) {
                    bad.add("se ve el cielo desde " + p + " por " + next);
                }
            }
        }
        assertEquals(List.of(), bad);
        assertTrue(highest >= 9, "alta: " + highest);
    }

    /** Bajo la pista hay siete casas: seis con luz y la tuya, a oscuras. Y en la grada, uno más de los que caben. */
    @Test
    void whatTheSignsOfTheHallCountIsThere() {
        Map<BlockPos, String> world = new HashMap<>();
        Map<BlockPos, List<String>> written = new HashMap<>();
        HALL.furnish(world, written);
        Map<String, Integer> windows = new HashMap<>();
        world.forEach((p, s) -> {
            if (p.y() < 0 && (s.startsWith("redstone_lamp") || s.startsWith("black_concrete"))) {
                windows.merge(s, 1, Integer::sum);
            }
        });
        assertEquals(6 * windows.getOrDefault("black_concrete", -1), windows.get("redstone_lamp[lit=true]"), "ventanas: " + windows);
        assertTrue(written.values().stream().anyMatch(l -> l.contains("Seis casas con")));
        List<String> heads = world.values().stream().filter(s -> s.startsWith("wither_skeleton_skull")).toList();
        assertEquals(25, heads.size());
        assertEquals(24, heads.stream().filter(s -> s.contains("rotation=4]")).count(), "todos miran al agua menos uno");
        assertTrue(written.values().stream().anyMatch(l -> l.contains("Aforo: 24")));
    }

    /** El agua ya subió hasta aquí: barro hasta la altura de la cabeza y, de ahí para arriba, limpio. */
    @Test
    void theMudLineIsAtHeadHeight() {
        Map<BlockPos, String> world = new HashMap<>();
        UPPER.furnish(world);
        List<String> bad = new ArrayList<>();
        for (FloorPlan.Cell c : UPPER.plan().cells('#')) {
            if (c.floor() == 2) {
                for (int h = 1; h <= 4; h++) {
                    String s = world.getOrDefault(new BlockPos(c.x(), 11 + h, c.z()), "nada");
                    if (h <= 2 != (s.contains("mud") || s.contains("brown")) || s.equals("nada")) {
                        bad.add(c.x() + "," + c.z() + " a " + h + ": " + s);
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Las dos plantas altas prometen números: quien los cuente tiene que encontrarlos. */
    @Test
    void whatTheUpperFloorsCountIsThere() {
        Map<BlockPos, String> world = new HashMap<>();
        Map<BlockPos, List<String>> written = new HashMap<>();
        UPPER.furnish(world, written);
        assertEquals(30, in(world, "CONSERJE", "_wall_banner"), "uniformes");
        assertTrue(written.values().stream().anyMatch(l -> l.contains("Treinta uniformes")));
        assertEquals(12, written.entrySet().stream().filter(e -> room("AULA 2.01").contains(e.getKey().x(), e.getKey().z()) && e.getValue().contains("Xosé Lamas")).count(), "exámenes");
        assertEquals(6, in(world, "CAPILLA", "red_candle[candles=1,lit=true]"), "velas encendidas");
        assertEquals(1, in(world, "CAPILLA", "red_candle[candles=1,lit=false]"), "la tuya");
        assertEquals(8, RoomsA3.SEATS.size());
        for (int[] c : RoomsA3.SEATS) {
            assertEquals("heavy_weighted_pressure_plate", world.get(new BlockPos(c[0], feet(3) + 1, c[1])), "plato en " + c[0] + "," + c[1]);
        }
        // en el 2.02, todas las sillas miran a la ventana
        List<String> chairs = world.entrySet().stream().filter(e -> room("AULA 2.02").contains(e.getKey().x(), e.getKey().z()) && e.getKey().y() == feet(2)
                && e.getValue().startsWith("birch_stairs")).map(Map.Entry::getValue).toList();
        assertTrue(chairs.size() >= 18 && chairs.stream().allMatch(s -> s.contains("facing=east")), "sillas: " + chairs);
    }

    /** Cinco orlas de diez. En cuatro falta la misma cara; en la quinta, que aún no se ha hecho, es la única que está. */
    @Test
    void theSameFaceIsMissingFromEveryClass() {
        Map<BlockPos, String> world = new HashMap<>();
        UPPER.furnish(world);
        List<Integer> faces = new ArrayList<>();
        for (RoomsA2.Orla o : RoomsA2.ORLAS) {
            int seen = 0;
            for (int i = 0; i < 10; i++) {
                seen += world.getOrDefault(o.face(i), "").startsWith("skeleton_wall_skull") ? 1 : 0;
            }
            faces.add(seen);
            assertEquals(seen == 1, world.getOrDefault(o.face(RoomsA2.MISSING), "").startsWith("skeleton_wall_skull"), "la cara que falta en " + o);
        }
        assertEquals(List.of(9, 9, 9, 9, 1), faces);
        assertEquals(37, in(world, "ORLAS", "skeleton_wall_skull"));
    }

    private static InstitutoLayout.Room room(String sign) {
        return UpperA.ROOMS.stream().filter(r -> r.sign().equals(sign)).findFirst().orElseThrow();
    }

    /** Cuántos bloques así hay en esa sala de las plantas altas. */
    private static long in(Map<BlockPos, String> world, String sign, String what) {
        InstitutoLayout.Room r = room(sign);
        return world.entrySet().stream().filter(e -> r.contains(e.getKey().x(), e.getKey().z()) && Math.floorDiv(e.getKey().y() - 1, InstitutoLayout.STOREY) == r.floor()
                && e.getValue().contains(what)).count();
    }

    @Test
    void theSameSchoolEveryTime() {
        for (Building b : DONE) {
            Map<BlockPos, String> one = new HashMap<>();
            Map<BlockPos, String> two = new HashMap<>();
            b.furnish(one);
            b.furnish(two);
            assertEquals(one, two);
        }
    }

    @Test
    void theRemadePlanKeepsOnlyTheStructure() {
        for (Building b : DONE) {
            FloorPlan plan = b.plan();
            Set<Character> left = new TreeSet<>();
            for (int z = plan.minZ(); z <= plan.maxZ(); z++) {
                for (int x = plan.minX(); x <= plan.maxX(); x++) {
                    for (int floor = b.first(); floor <= Math.max(1, b.last()); floor++) {
                        left.add(plan.at(floor, x, z));
                    }
                }
            }
            left.removeAll(List.of(' ', '%', '#', '.', 'd', 'D', 'E', 'L', '^', '<', 'o'));
            assertEquals(Set.of(), left, "edificio " + b.name());
        }
    }

    /** Antes todas parpadeaban solas: ni se apagaban cuando venía él ni había apagón. */
    @Test
    void halfTheLampsBurnSteadily() {
        Map<InstitutoLayout.Light, Integer> count = new HashMap<>();
        int all = 0;
        for (String b : InstitutoLayout.BUILDINGS.keySet()) {
            for (FloorPlan.Cell c : InstitutoLayout.plan(b).cells('L')) {
                count.merge(InstitutoLayout.light(b, c), 1, Integer::sum);
                all++;
            }
        }
        assertEquals(0.5, count.get(InstitutoLayout.Light.STEADY) / (double) all, 0.1);
        assertEquals(0.25, count.get(InstitutoLayout.Light.FLICKER) / (double) all, 0.08);
        assertEquals(0.25, count.get(InstitutoLayout.Light.DEAD) / (double) all, 0.08);
    }
}
