package dev.two.slender.map.builders.instituto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.logic.WayOut;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Blueprint;
import dev.two.slender.map.Loc;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.PhaseMap;
import dev.two.slender.map.Zone;
import dev.two.slender.map.builders.hogwarts.HogwartsMaps;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.night.NightStory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** Las cinco fases de la Noche del instituto, miradas sobre la obra de verdad. */
class InstitutoSectionsTest {
    private static final int STOREY = InstitutoLayout.STOREY;

    private static boolean solid(Works.Work w, int x, int y, int z) {
        int s = w.shape(x, y, z);
        return BlockShape.blocks(s) && BlockShape.lo(s) == 0 && BlockShape.hi(s) == 16;
    }

    private static boolean air(Works.Work w, int x, int y, int z) {
        return w.world.state(x, y, z).equals("minecraft:air");
    }

    private static int floorOf(int y) {
        return Math.floorDiv(y - 1, STOREY);
    }

    private static String room(int x, int y, int z) {
        for (List<InstitutoLayout.Room> rooms : List.of(InstitutoLayout.ROOMS, UpperA.ROOMS)) {
            for (InstitutoLayout.Room r : rooms) {
                if (r.floor() == floorOf(y) && r.contains(x, z)) {
                    return r.building() + r.floor() + " " + r.x1() + "," + r.z1();
                }
            }
        }
        return null;
    }

    @Test
    void theyAreThePhasesOfTheStoryInItsOrder() {
        assertEquals(NightStory.INSTITUTO.sections(), InstitutoSections.DATA.stream().map(InstitutoSections.Section::id).toList());
        assertEquals(NightStory.INSTITUTO.sections(), InstitutoSections.all().stream().map(m -> m.id()).toList());
        for (InstitutoSections.Section s : InstitutoSections.DATA) {
            assertEquals(NightStory.phaseOf(s.id()), s.phase());
            assertTrue(s.pages().size() >= (s.phase() == 5 ? 14 : 12), s.id() + ": páginas " + s.pages().size());
            assertTrue(s.batteries().length >= 10, s.id() + ": pilas " + s.batteries().length);
            assertEquals(8, s.spawns().length);
        }
    }

    /** Cada copia en su sitio: ni se pisan entre ellas ni con Hogwarts, y limpian todo lo que construyen. */
    @Test
    void noCopyTouchesAnother() {
        List<Zone> boxes = new ArrayList<>();
        List<String> names = new ArrayList<>();
        java.util.stream.Stream.concat(InstitutoSections.all().stream(), HogwartsMaps.all().stream()).forEach(m -> {
            BlockPos o = m.origin(99);
            Zone c = m.clearBox();
            boxes.add(new Zone(o.offset(c.min().x(), c.min().y(), c.min().z()), o.offset(c.max().x(), c.max().y(), c.max().z())));
            names.add(m.id());
        });
        for (int i = 0; i < boxes.size(); i++) {
            for (int j = 0; j < i; j++) {
                Zone a = boxes.get(i);
                Zone b = boxes.get(j);
                assertTrue(a.max().x() + 200 < b.min().x() || b.max().x() + 200 < a.min().x() || a.max().z() + 200 < b.min().z() || b.max().z() + 200 < a.min().z(),
                        names.get(i) + " y " + names.get(j));
            }
        }
        List<String> bad = new ArrayList<>();
        for (Works.Work w : Works.all()) {
            assertEquals(List.of(), w.world.outside, w.s.id());
            Zone c = new InstitutoSection(w.s, new int[0]).clearBox();
            for (int x = 0; x < Blueprint.World.W; x++) {
                for (int z = 0; z < Blueprint.World.L; z++) {
                    for (int y = Blueprint.World.LOW; y < Blueprint.World.LOW + Blueprint.World.H; y++) {
                        if (!c.contains(x + InstitutoLayout.SHIFT_X, y + InstitutoLayout.SHIFT_Y, z + InstitutoLayout.SHIFT_Z) && !air(w, x, y, z)) {
                            bad.add(w.s.id() + " " + x + "," + y + "," + z);
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Con la puerta cerrada se llega andando a todo; a la salida, solo con la puerta abierta. */
    @Test
    void everythingIsReachedOnFoot() {
        List<String> bad = new ArrayList<>();
        for (Works.Work w : Works.all()) {
            InstitutoSections.Section s = w.s;
            for (BlockPos p : w.spawns()) {
                if (!w.reached(p) || !air(w, p.x(), p.y() + 1, p.z()) || !solid(w, p.x(), p.y() - 1, p.z())) {
                    bad.add(s.id() + ": inicio " + p);
                }
                if (w.open().place(p.x() + 0.5, p.y(), p.z() + 0.5) != WayOut.Place.OUT) {
                    bad.add(s.id() + ": desde el inicio " + p + " no se sale");
                }
            }
            for (PageSpot p : s.pages()) {
                int feet = p.pos().y() - 1;
                if (!w.reached(new BlockPos(p.pos().x(), feet, p.pos().z()))) {
                    bad.add(s.id() + ": página " + p.label());
                }
            }
            for (int[] c : s.batteries()) {
                if (!w.reached(new BlockPos(c[0], c[1], c[2])) || !air(w, c[0], c[1], c[2]) || !air(w, c[0], c[1] + 1, c[2]) || !solid(w, c[0], c[1] - 1, c[2])) {
                    bad.add(s.id() + ": pila " + c[0] + "," + c[1] + "," + c[2] + " en " + w.world.state(c[0], c[1], c[2]));
                }
            }
            BlockPos a = s.altar();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = a.offset(dx, 0, dz);
                    if (!w.reached(p) || !solid(w, p.x(), p.y() - 1, p.z()) || !air(w, p.x(), p.y(), p.z()) || !air(w, p.x(), p.y() + 1, p.z())) {
                        bad.add(s.id() + ": caldero " + p + " " + w.world.state(p.x(), p.y(), p.z()));
                    }
                }
            }
            Zone e = s.exit();
            for (int x = e.min().x(); x <= e.max().x(); x++) {
                for (int z = e.min().z(); z <= e.max().z(); z++) {
                    if (w.shut().place(x + 0.5, e.min().y(), z + 0.5) != WayOut.Place.UNKNOWN) {
                        bad.add(s.id() + ": se sale con la puerta cerrada por " + x + "," + z);
                    }
                }
            }
            s.gate().forEach(g -> assertEquals(s.gateBlock(), w.world.state(g.x(), g.y(), g.z()), s.id() + ": puerta " + g));
        }
        assertEquals(List.of(), bad);
    }

    /** Nadie sale andando ni saltando de la zona, tampoco con la puerta abierta. */
    @Test
    void nobodyLeavesTheZone() {
        List<String> bad = new ArrayList<>();
        for (Works.Work w : Works.all()) {
            int[] b = w.s.bounds();
            List<double[]> all = new ArrayList<>(w.floor());
            all.addAll(w.open().around(210, 0, 230, 400));
            for (double[] c : all) {
                if (c[0] < b[0] || c[0] > b[2] + 1 || c[2] < b[1] || c[2] > b[3] + 1 || c[1] < w.s.low()) {
                    bad.add(w.s.id() + " " + c[0] + "," + c[1] + "," + c[2]);
                }
            }
        }
        assertEquals(List.of(), bad.stream().limit(20).toList());
    }

    /** Lo primero que se ve no es una pared: cuatro pasos libres delante de cada inicio. */
    @Test
    void nobodyStartsFacingAWall() {
        List<String> bad = new ArrayList<>();
        for (Works.Work w : Works.all()) {
            for (int[] c : w.s.spawns()) {
                int dx = c[3] == -90 ? 1 : c[3] == 90 ? -1 : 0;
                int dz = c[3] == 0 ? 1 : c[3] == 180 ? -1 : 0;
                assertEquals(1, Math.abs(dx) + Math.abs(dz), w.s.id() + ": hacia dónde mira " + c[3]);
                for (int k = 1; k <= 4; k++) {
                    if (solid(w, c[0] + dx * k, c[1] + 1, c[2] + dz * k) && !w.world.state(c[0] + dx * k, c[1] + 1, c[2] + dz * k).equals("minecraft:barrier")) {
                        bad.add(w.s.id() + " " + c[0] + "," + c[2] + " a " + k + " pasos de " + w.world.state(c[0] + dx * k, c[1] + 1, c[2] + dz * k));
                        break;
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Como en los interiores: a la altura de los ojos, en una pared entera, y con cinco pasos libres delante. */
    @Test
    void everyPageHangsInPlainSight() {
        List<String> bad = new ArrayList<>();
        for (Works.Work w : Works.all()) {
            Map<String, Integer> rooms = new HashMap<>();
            List<PageSpot> pages = w.s.pages();
            for (PageSpot p : pages) {
                String name = w.s.id() + " " + p.label() + ": ";
                Interior.Side face = Interior.Side.valueOf(p.facing());
                int x = p.pos().x();
                int y = p.pos().y();
                int z = p.pos().z();
                if (Math.floorMod(y - 3, STOREY) != 0) {
                    bad.add(name + "no está a la altura de los ojos");
                }
                if (!solid(w, x - face.dx, y, z - face.dz)) {
                    bad.add(name + "cuelga de " + w.world.state(x - face.dx, y, z - face.dz));
                }
                for (int k = 0; k <= 5; k++) {
                    int s = w.shape(x + face.dx * k, y, z + face.dz * k);
                    if (BlockShape.blocks(s) && BlockShape.hi(s) > 8) {
                        bad.add(name + "a " + k + " pasos estorba " + w.world.state(x + face.dx * k, y, z + face.dz * k));
                    }
                }
                for (int k = -1; k <= 1; k++) {
                    for (int dy = 0; dy <= 1; dy++) {
                        if (w.world.signs.containsKey(new BlockPos(x + Math.abs(face.dz) * k, y + dy, z + Math.abs(face.dx) * k))) {
                            bad.add(name + "junto a un cartel");
                        }
                    }
                }
                for (PageSpot o : pages) {
                    if (o != p && floorOf(o.pos().y()) == floorOf(y) && Math.hypot(o.pos().x() - x, o.pos().z() - z) < 8) {
                        bad.add(name + "pegada a " + o.label());
                    }
                }
                String room = room(x, y, z);
                if (room != null && rooms.merge(room, 1, Integer::sum) > 2) {
                    bad.add(name + "tercera página en " + room);
                }
            }
            assertEquals(pages.size(), pages.stream().map(PageSpot::label).distinct().count(), w.s.id() + ": dos páginas con el mismo nombre");
        }
        assertEquals(List.of(), bad);
    }

    /** Two: «hay demasiada oscuridad». Ninguna página cuelga a más de siete bloques de una luz que no parpadee ni esté fundida. */
    @Test
    void noPageIsInTheDark() {
        List<String> bad = new ArrayList<>();
        for (Works.Work w : Works.all()) {
            List<BlockPos> flicker = w.map.ambience().lights().stream().map(l -> l.pos()).toList();
            for (PageSpot p : w.s.pages()) {
                double near = 99;
                for (int dx = -7; dx <= 7; dx++) {
                    for (int dz = -7; dz <= 7; dz++) {
                        for (int dy = -2; dy <= 4; dy++) {
                            String s = w.world.state(p.pos().x() + dx, p.pos().y() + dy, p.pos().z() + dz);
                            if ((s.contains("lit=true") || s.contains("lantern") || s.contains("light[level")) && !flicker.contains(p.pos().offset(dx, dy, dz))
                                    && sees(w, p.pos(), p.pos().offset(dx, dy, dz))) {
                                near = Math.min(near, Math.sqrt(dx * dx + dy * dy + dz * dz));
                            }
                        }
                    }
                }
                if (near > 7) {
                    bad.add(w.s.id() + " " + p.label());
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    private static boolean sees(Works.Work w, BlockPos from, BlockPos to) {
        int steps = 4 * (Math.abs(to.x() - from.x()) + Math.abs(to.y() - from.y()) + Math.abs(to.z() - from.z()));
        for (int i = 1; i < steps; i++) {
            double k = (double) i / steps;
            BlockPos c = new BlockPos((int) Math.round(from.x() + (to.x() - from.x()) * k), (int) Math.round(from.y() + (to.y() - from.y()) * k),
                    (int) Math.round(from.z() + (to.z() - from.z()) * k));
            if (!c.equals(to) && !c.equals(from) && solid(w, c.x(), c.y(), c.z())) {
                return false;
            }
        }
        return true;
    }

    /** El agua de fuera está a su altura y no entra: dentro solo hay la que ya había en los interiores. */
    @Test
    void theWaterStaysOutside() {
        Blueprint.World loose = Works.loose();
        List<String> bad = new ArrayList<>();
        for (Works.Work w : Works.all()) {
            int water = w.s.water();
            for (String building : List.of("A", "B", "C", "P")) {
                FloorPlan plan = InstitutoLayout.plan(building);
                if (w.s.phase() == 5 && building.equals("A")) {
                    continue;
                }
                for (int z = plan.minZ(); z <= plan.maxZ(); z++) {
                    for (int x = plan.minX(); x <= plan.maxX(); x++) {
                        if (" %E".indexOf(plan.at(0, x, z)) >= 0) {
                            continue;
                        }
                        for (int y = 1; y < 1 + STOREY; y++) {
                            if (w.wet(x, y, z) && !BlockShape.wet(BlockShape.of(loose.state(x, y, z)))) {
                                bad.add(w.s.id() + ": agua en " + building + " " + x + "," + y + "," + z);
                            }
                        }
                    }
                }
            }
            // en medio del patio, donde no hay nada: agua hasta su altura y aire encima
            for (int y = 2; y <= 7; y++) {
                assertEquals(y < 2 + water, w.wet(147, y, 212), w.s.id() + " a la altura " + y);
            }
            for (double[] c : w.floor()) {
                int y = (int) Math.floor(c[1]);
                boolean before = w.s.phase() == 1 || BlockShape.wet(BlockShape.of(loose.state((int) c[0], y, (int) c[2])));
                if (w.wet((int) c[0], y, (int) c[2]) && !before) {
                    bad.add(w.s.id() + ": se pisa agua en " + c[0] + "," + c[1] + "," + c[2]);
                }
            }
        }
        assertEquals(List.of(), bad.stream().limit(20).toList());
    }

    /** En la última, abajo está todo inundado y el agua asoma por la escalera, con una barrera que no deja bajar. */
    @Test
    void theLastStepIsUnderWater() {
        Works.Work w = Works.of(InstitutoSections.DATA.get(4));
        assertTrue(w.wet(100, 3, 236), "el pasillo de la planta baja");
        for (int z = 238; z <= 242; z++) {
            assertEquals("minecraft:water", w.world.state(100, 6, z));
            assertEquals("minecraft:barrier", w.world.state(100, 7, z));
        }
    }

    /** Charcos en el patio: los justos, a ras de suelo y ninguno pegado a una página, una pila o el caldero. */
    @Test
    void theYardHasPuddlesAwayFromEverything() {
        Works.Work w = Works.of(InstitutoSections.DATA.get(0));
        Map<Integer, Integer> wet = new TreeMap<>();
        List<String> bad = new ArrayList<>();
        List<BlockPos> things = new ArrayList<>(w.spawns());
        w.s.pages().forEach(p -> things.add(p.pos()));
        for (int[] c : w.s.batteries()) {
            things.add(new BlockPos(c[0], c[1], c[2]));
        }
        things.add(w.s.altar());
        for (int x = 21; x <= 268; x++) {
            for (int z = 126; z <= 274; z++) {
                if (w.world.state(x, 1, z).contains("mud_brick_slab")) {
                    wet.merge(1, 1, Integer::sum);
                    for (BlockPos t : things) {
                        if (Math.hypot(t.x() - x, t.z() - z) < 2) {
                            bad.add(x + "," + z + " junto a " + t);
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
        assertTrue(wet.get(1) > 250 && wet.get(1) < 1500, "charcos: " + wet);
    }

    /** Farolas, tablones y faroles nuevos del patio: en suelo libre, sin atravesar un árbol ni una canasta. */
    @Test
    void whatIsAddedToTheYardStandsInTheOpen() {
        Blueprint.World loose = Works.loose();
        List<String> bad = new ArrayList<>();
        for (int[][] all : List.of(InstitutoSeals.LAMPS, InstitutoSeals.BOARDS, InstitutoSeals.LANTERNS)) {
            int around = all == InstitutoSeals.LANTERNS ? 0 : 1;
            int top = all == InstitutoSeals.LAMPS ? 8 : all == InstitutoSeals.BOARDS ? 5 : 2;
            for (int[] c : all) {
                for (int x = c[0] - around; x <= c[0] + around; x++) {
                    for (int z = c[1] - around; z <= c[1] + around; z++) {
                        int ground = BlockShape.of(loose.state(x, 1, z));
                        if (BlockShape.hi(ground) != 16) {
                            bad.add(x + "," + z + " sin suelo: " + loose.state(x, 1, z));
                        }
                        for (int y = 2; y <= top; y++) {
                            String s = loose.state(x, y, z);
                            if (!s.equals("minecraft:air") && !s.contains("short_grass")) {
                                bad.add(c[0] + "," + c[1] + " choca con " + s + " en " + x + "," + y + "," + z);
                            }
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Lo que se guarda en el servidor: todo en su copia, y la altura por debajo de la que se vuelve al inicio. */
    @Test
    void theArenaIsWhereItsCopyIs() {
        for (Works.Work w : Works.all()) {
            PhaseMap m = new InstitutoSection(w.s, new int[0]);
            assertEquals(new BlockPos(1000 * (w.s.phase() - 1), 64, 12000), m.origin(7));
            ArenaMap map = w.map;
            assertEquals(w.s.low(), map.fallY(), w.s.id());
            assertEquals(w.s.pages().size(), map.pageSpots().size());
            assertEquals(w.s.batteries().length, map.batterySpots().size());
            assertTrue(map.hasExit());
            for (Loc l : map.spawns()) {
                assertTrue(map.inBounds(l.x(), l.z()), w.s.id());
            }
            BlockPos altar = m.altarWorld();
            BlockPos o = m.origin(0);
            assertEquals(w.s.altar(), altar.offset(-o.x() - InstitutoLayout.SHIFT_X, -o.y() - InstitutoLayout.SHIFT_Y, -o.z() - InstitutoLayout.SHIFT_Z));
        }
    }
}
