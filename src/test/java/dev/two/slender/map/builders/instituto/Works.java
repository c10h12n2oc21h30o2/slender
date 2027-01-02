package dev.two.slender.map.builders.instituto;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.logic.WayOut;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.Blueprint;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Zone;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Las cinco fases del instituto, construidas una vez para todas las pruebas. */
final class Works {
    private static final Map<String, Work> DONE = new ConcurrentHashMap<>();
    private static Blueprint.World loose;

    private Works() {
    }

    static Work of(InstitutoSections.Section s) {
        return DONE.computeIfAbsent(s.id(), k -> new Work(s));
    }

    /** El mapa suelto, para comparar. */
    static synchronized Blueprint.World loose() {
        if (loose == null) {
            loose = new Blueprint.World();
            new InstitutoBuilder().build(new Blueprint(loose, -InstitutoLayout.SHIFT_X, -InstitutoLayout.SHIFT_Y, -InstitutoLayout.SHIFT_Z, Blueprint.random("instituto")), "slender",
                    Blueprint.seed("instituto"));
        }
        return loose;
    }

    static List<Work> all() {
        return InstitutoSections.DATA.stream().map(Works::of).toList();
    }

    /** Una fase construida, en coordenadas del plano. */
    static final class Work {
        final InstitutoSections.Section s;
        final Blueprint.World world = new Blueprint.World();
        final ArenaMap map;
        private final List<Integer> shapes = new ArrayList<>();
        private WayOut shut;
        private WayOut open;

        private Work(InstitutoSections.Section s) {
            this.s = s;
            this.map = new InstitutoSection(s, new int[0]).build(new Blueprint(this.world, -InstitutoLayout.SHIFT_X, -InstitutoLayout.SHIFT_Y, -InstitutoLayout.SHIFT_Z,
                    Blueprint.random(s.id())), "slender", Blueprint.seed(s.id()));
            this.world.palette().forEach(p -> this.shapes.add(BlockShape.of(p)));
        }

        int shape(int x, int y, int z) {
            return this.shapes.get(this.world.id(x, y, z));
        }

        boolean wet(int x, int y, int z) {
            return BlockShape.wet(this.shape(x, y, z));
        }

        /** Por donde se anda, hasta muy lejos de la zona: lo que el juego mira, pero sin que los límites paren a nadie. */
        private WayOut way(boolean gateOpen, Zone to) {
            Set<BlockPos> gate = gateOpen ? new HashSet<>(this.s.gate()) : Set.of();
            Zone wide = new Zone(new BlockPos(0, Blueprint.World.LOW, 0), new BlockPos(419, 42, 459));
            return WayOut.compute((x, y, z) -> gate.contains(new BlockPos(x, y, z)) ? BlockShape.EMPTY : this.shape(x, y, z), this.spawns(), wide, to, (x, z) -> true);
        }

        /** Con la puerta cerrada: de dónde se vuelve al inicio. */
        WayOut shut() {
            if (this.shut == null) {
                this.shut = this.way(false, new Zone(this.spawns().get(0), this.spawns().get(0)));
            }
            return this.shut;
        }

        /** Con la puerta abierta: de dónde se llega a la salida. */
        WayOut open() {
            if (this.open == null) {
                this.open = this.way(true, this.s.exit());
            }
            return this.open;
        }

        List<BlockPos> spawns() {
            return java.util.Arrays.stream(this.s.spawns()).map(p -> new BlockPos(p[0], p[1], p[2])).toList();
        }

        /** Todos los sitios de pie a los que se llega con la puerta cerrada y desde los que se vuelve: {x, y, z} de los pies. */
        List<double[]> floor() {
            return this.shut().around(210, 0, 230, 400);
        }

        boolean reached(BlockPos p) {
            return this.shut().place(p.x() + 0.5, p.y(), p.z() + 0.5) == WayOut.Place.OUT;
        }
    }
}
