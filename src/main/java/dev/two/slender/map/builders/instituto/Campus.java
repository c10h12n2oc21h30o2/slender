package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.map.gen.PlanPainter;
import dev.two.slender.map.schem.Schematic;
import dev.two.slender.map.schem.SchematicReader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.DyeColor;

/** El instituto de siempre, sin lo propio de cada partida: lo comparten el mapa suelto y las cinco fases de su noche. */
final class Campus {
    private Campus() {
    }

    /** Los planos del mapa suelto, en el orden en que se pintan. */
    static Map<String, FloorPlan> plans() {
        Map<String, FloorPlan> out = new LinkedHashMap<>();
        for (String building : List.of("A", "B", "C", "P")) {
            out.put(building, InstitutoLayout.plan(building));
        }
        return out;
    }

    /** Edificios, interiores, rejas, faro, farolas y lo de la calle. El orden cuenta: los muros salen de los mismos dados. */
    static Schematic paint(Builder b, Map<String, FloorPlan> plans) {
        Schematic school = SchematicReader.resource(InstitutoLayout.SCHEMATIC);
        b.paste(school, 0, 0, 0);
        plans.forEach((building, plan) -> {
            PlanPainter.paintInside(b, plan, 1, new InstitutoStyle(b, building));
            for (FloorPlan.Cell cell : plan.cells('L')) {
                if (InstitutoLayout.light(building, cell) == InstitutoLayout.Light.DEAD) {
                    b.set(cell.x(), 1 + plan.lampDy(cell.floor()), cell.z(), "redstone_lamp[lit=false]");
                }
            }
        });
        Interior.Sink sink = sink(b);
        RoomsA0.furnish(new Interior("A", 0, sink));
        RoomsA1.furnish(new Interior("A", 1, sink));
        RoomsB0.furnish(new Interior("B", 0, sink));
        RoomsB1.furnish(new Interior("B", 1, sink));
        RoomsC0.furnish(new Interior("C", 0, sink));
        RoomsC1.furnish(new Interior("C", 1, sink));
        RoomsP0.furnish(new Interior("P", 0, sink));
        InstitutoPlaces.outside(b, InstitutoLayout.streetLamps(school));
        return school;
    }

    /** Los muebles de una planta, puestos de verdad. */
    static Interior.Sink sink(Builder b) {
        return (x, y, z, state, lines) -> {
            if (lines == null) {
                b.set(x, y, z, state);
            } else {
                b.sign(x, y, z, state, state.startsWith("dark_oak") ? DyeColor.LIGHT_GRAY : DyeColor.BLACK, lines);
            }
        };
    }
}
