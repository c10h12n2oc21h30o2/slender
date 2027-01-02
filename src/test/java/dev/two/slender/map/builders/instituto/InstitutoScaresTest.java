package dev.two.slender.map.builders.instituto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.logic.Panes;
import dev.two.slender.logic.Village;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.MapBuilder;
import dev.two.slender.map.PhaseMap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Los sustos propios de la noche del instituto, sobre las obras de verdad: que haya dónde darlos. */
class InstitutoScaresTest {
    private static final Works.Work C = Works.of(InstitutoSections.DATA.get(3));
    private static final Works.Work LAST = Works.of(InstitutoSections.DATA.get(4));

    private static char kind(Works.Work w, int x, int y, int z) {
        String s = w.world.state(x, y, z);
        return Panes.kind(s.substring(s.indexOf(':') + 1).replaceAll("\\[.*", ""), BlockShape.hi(w.shape(x, y, z)) == 0);
    }

    /** Desde buena parte de la planta baja del C se tiene a la vista, o cerca, una ventana con agua detrás. */
    @Test
    void theBuildingCHasWindowsToTheWater() {
        int floor = 0;
        int with = 0;
        for (double[] c : C.floor()) {
            if (c[1] > 3 || ((int) Math.floor(c[0]) + (int) Math.floor(c[2])) % 3 != 0) {
                continue;
            }
            floor++;
            if (!Panes.around((x, y, z) -> kind(C, x, y, z), c[0], c[1], c[2], Panes.LEAST, Panes.MOST).isEmpty()) {
                with++;
            }
        }
        assertTrue(floor > 200, "solo se han mirado " + floor);
        assertTrue(with > floor * 0.35, with + " de " + floor);
    }

    /** Lo que se enciende en la última fase, en coordenadas del mundo, es lo que hay construido. */
    @Test
    void theVillageAndTheTable() {
        List<MapBuilder> all = InstitutoSections.all();
        PhaseMap last = (PhaseMap) all.get(4);
        assertEquals(SunkenVillage.HOUSES.size(), last.houses().size());
        List<String> bad = new ArrayList<>();
        last.houses().forEach(h -> {
            assertEquals(SunkenVillage.lamps(0).size() + SunkenVillage.skylights(0).size() + 1, h.size(), "ventanas, claraboyas y chimenea");
            h.forEach(p -> {
                if (Village.on(state(p)).equals(state(p))) {
                    bad.add(p + " no se enciende: " + state(p));
                }
            });
        });
        assertEquals(List.of(), bad);
        assertTrue(state(last.bell()).startsWith("minecraft:bell["), state(last.bell()));
        assertEquals(8, last.plates().size(), "uno por jugador como mucho");
        last.plates().forEach(p -> assertTrue(state(p).startsWith("minecraft:heavy_weighted_pressure_plate"), p + " es " + state(p)));
        for (int i = 0; i < 4; i++) {
            PhaseMap m = (PhaseMap) all.get(i);
            assertTrue(m.houses().isEmpty() && m.bell() == null && m.plates().isEmpty(), m.id());
        }
    }

    /** Con agua fuera, de ella no se saca nada: la cabeza que caiga vuelve al caldero. En el patio solo hay charcos. */
    @Test
    void theWaterOutside() {
        assertEquals(List.of(false, true, true, true, true), InstitutoSections.all().stream().map(m -> ((PhaseMap) m).flooded()).toList());
    }

    private static String state(BlockPos world) {
        BlockPos o = new BlockPos(4000 + InstitutoLayout.SHIFT_X, 64 + InstitutoLayout.SHIFT_Y, 12000 + InstitutoLayout.SHIFT_Z);
        return LAST.world.state(world.x() - o.x(), world.y() - o.y(), world.z() - o.z());
    }
}
