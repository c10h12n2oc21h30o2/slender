package dev.two.slender.map.builders.instituto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.gen.FloorPlan;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Las plantas altas del A: la 2.ª, la 3.ª y la terraza del tejado. */
class UpperATest {
    private static final FloorPlan PLAN = UpperA.plan();

    @Test
    void theStairsGoFromTheFirstFloorToTheRoof() {
        assertEquals(List.of(), PLAN.problems());
        assertEquals(4, PLAN.highest());
        assertEquals(List.of(0, 1, 2, 3), PLAN.stairs().stream().map(FloorPlan.Stair::floor).sorted().toList());
    }

    /** Las plantas de abajo son las del mapa suelto, menos los cinco peldaños nuevos. */
    @Test
    void theFloorsBelowAreTheUsualOnes() {
        FloorPlan usual = InstitutoLayout.plan("A");
        int changed = 0;
        for (int z = PLAN.minZ(); z <= PLAN.maxZ(); z++) {
            for (int x = PLAN.minX(); x <= PLAN.maxX(); x++) {
                assertEquals(usual.at(0, x, z), PLAN.at(0, x, z));
                changed += usual.at(1, x, z) == PLAN.at(1, x, z) ? 0 : 1;
            }
        }
        assertEquals(5, changed);
    }

    @Test
    void sevenRoomsAFloorAllWithADoorAndLight() {
        List<String> bad = new ArrayList<>();
        for (int floor = 2; floor <= 3; floor++) {
            int f = floor;
            List<InstitutoLayout.Room> rooms = UpperA.ROOMS.stream().filter(r -> r.floor() == f).toList();
            assertEquals(7, rooms.size());
            for (InstitutoLayout.Room r : rooms) {
                if (PLAN.at(floor, r.doorX(), r.doorZ()) != 'd') {
                    bad.add(r + " sin puerta");
                }
                long lit = PLAN.cells('L').stream().filter(c -> c.floor() == f && r.contains(c.x(), c.z()) && InstitutoLayout.light("A", c) == InstitutoLayout.Light.STEADY).count();
                int size = (r.x2() - r.x1() - 1) * (r.z2() - r.z1() - 1);
                // la séptima va a oscuras: la alumbra la linterna de la mesa
                if (r.sign().equals("LA SÉPTIMA") ? lit > 0 : lit < Math.max(1, size / 150)) {
                    bad.add(r.kind() + " " + floor + " " + r.x1() + "," + r.z1() + " con " + lit + " lámparas fijas para " + size);
                }
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Dentro de los muros de verdad: cada casilla del plano nuevo cae en la planta que ya había por fuera. */
    @Test
    void thePlanFitsInsideTheOuterWalls() {
        var school = dev.two.slender.map.schem.SchematicReader.resource(InstitutoLayout.SCHEMATIC);
        Set<String> bad = new HashSet<>();
        int cells = 0;
        for (int floor = 2; floor <= 3; floor++) {
            for (int z = PLAN.minZ(); z <= PLAN.maxZ(); z++) {
                for (int x = PLAN.minX(); x <= PLAN.maxX(); x++) {
                    char c = PLAN.at(floor, x, z);
                    int y = 1 + floor * InstitutoLayout.STOREY;
                    if (c == ' ') {
                        continue;
                    }
                    cells++;
                    if (school.isAir(x, y, z)) {
                        bad.add("fuera: " + floor + " " + x + "," + z);
                    }
                    if (c == '%' == school.isAir(x, y + 1, z)) {
                        bad.add("muro: " + floor + " " + x + "," + z + " " + c);
                    }
                }
            }
        }
        assertEquals(Set.of(), bad);
        assertTrue(cells > 4400, "casillas " + cells);
    }

    /** La terraza llega al borde del este, y por encima de la barandilla se ve: nadie pasa, pero nada tapa. */
    @Test
    void theTerraceLooksOutOverTheCourt() {
        Works.Work w = Works.of(InstitutoSections.DATA.get(4));
        for (int z = 199; z <= 205; z++) {
            assertEquals('.', PLAN.at(4, 111, z), "terraza en z " + z);
            assertEquals("minecraft:iron_bars[east=false,north=true,south=true,waterlogged=false,west=false]", w.world.state(112, 22, z));
            for (int y = 23; y <= 30; y++) {
                assertEquals("minecraft:barrier", w.world.state(112, y, z));
            }
        }
    }
}
