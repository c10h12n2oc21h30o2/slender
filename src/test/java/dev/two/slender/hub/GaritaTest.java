package dev.two.slender.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.map.Blueprint;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Loc;
import dev.two.slender.map.Zone;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** La garita de Xosé: los sitios de la Sala de los Menesteres, con otra pinta. */
class GaritaTest {
    /** Lo que se suma a las medidas de la sala para que quepa en el plano de las pruebas. */
    private static final BlockPos AT = new BlockPos(20, 2, 0);
    private static final Blueprint.World WORLD = build();

    private static Blueprint.World build() {
        Blueprint.World w = new Blueprint.World();
        Garita.build(new Blueprint(w, AT.x(), AT.y(), AT.z(), new Random(1)));
        return w;
    }

    private static String state(int x, int y, int z) {
        return WORLD.state(AT.x() + x, AT.y() + y, AT.z() + z);
    }

    private static boolean free(int x, int y, int z) {
        return BlockShape.of(state(x, y, z)) == BlockShape.EMPTY;
    }

    private static List<BlockPos> cells(Zone z) {
        List<BlockPos> out = new ArrayList<>();
        for (int x = z.min().x(); x <= z.max().x(); x++) {
            for (int y = z.min().y(); y <= z.max().y(); y++) {
                for (int k = z.min().z(); k <= z.max().z(); k++) {
                    out.add(new BlockPos(x, y, k));
                }
            }
        }
        return out;
    }

    /** Las celdas de suelo a las que se llega andando desde donde se aparece. */
    private static List<BlockPos> reached() {
        Loc s = Sala.spawn(new BlockPos(0, 0, 0));
        BlockPos start = new BlockPos((int) Math.floor(s.x()), (int) s.y(), (int) Math.floor(s.z()));
        ArrayDeque<BlockPos> todo = new ArrayDeque<>(List.of(start));
        List<BlockPos> seen = new ArrayList<>(todo);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                BlockPos n = p.offset(d[0], 0, d[1]);
                if (!seen.contains(n) && free(n.x(), 1, n.z()) && free(n.x(), 2, n.z()) && !free(n.x(), 0, n.z())) {
                    seen.add(n);
                    todo.add(n);
                }
            }
        }
        return seen;
    }

    @Test
    void itKeepsToItsBoxAndHasNoHoles() {
        assertEquals(List.of(), WORLD.outside);
        Zone box = Sala.box();
        int blocks = 0;
        for (int x = -20; x <= 40; x++) {
            for (int y = -4; y <= 20; y++) {
                for (int z = 0; z <= 60; z++) {
                    if (!state(x, y, z).equals("minecraft:air")) {
                        blocks++;
                        assertTrue(box.contains(x, Math.max(y, 0), z) && y >= -1, "fuera: " + state(x, y, z) + " en " + x + "," + y + "," + z);
                    }
                }
            }
        }
        assertTrue(blocks > 500, blocks + " bloques");
        for (BlockPos p : cells(box)) {
            boolean shell = Math.abs(p.x()) == box.max().x() || p.y() == 0 || p.y() == box.max().y() || p.z() == box.min().z() || p.z() == box.max().z();
            assertFalse(shell && free(p.x(), p.y(), p.z()), "hueco en " + p);
        }
    }

    /** Círculo, altar, puerta y sitio donde se aparece: libres, y a todos se llega andando. */
    @Test
    void everythingIsWhereTheNightLooksForIt() {
        List<BlockPos> floor = reached();
        for (Zone z : List.of(Sala.readyCircle(), Sala.candleShrine(), Sala.exitDoor())) {
            for (BlockPos p : cells(z)) {
                assertTrue(free(p.x(), p.y(), p.z()), state(p.x(), p.y(), p.z()) + " en " + p);
                assertTrue(floor.contains(new BlockPos(p.x(), 1, p.z())), "no se llega a " + p);
            }
        }
        assertEquals("minecraft:black_concrete", state(0, 1, Sala.box().max().z()));
        for (BlockPos p : Sala.boardSigns()) {
            assertTrue(state(p.x(), p.y(), p.z()).contains("wall_sign[facing=south"), state(p.x(), p.y(), p.z()));
            assertEquals(List.of("", "", "", ""), text(p), "lo escribe la noche");
        }
        BlockPos h = Sala.hatStand();
        assertTrue(state(h.x(), h.y(), h.z()).startsWith("minecraft:lectern"));
        assertTrue(floor.contains(h.offset(-1, 0, 0)), "al atril se llega por delante");
    }

    private static List<String> text(BlockPos p) {
        return WORLD.signs.get(new BlockPos(AT.x() + p.x(), AT.y() + p.y(), AT.z() + p.z()));
    }

    /** «Hay demasiada oscuridad»: aquí se ve bien en todas partes. */
    @Test
    void itIsWellLit() {
        Map<BlockPos, Integer> light = new HashMap<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        for (BlockPos p : cells(Sala.box())) {
            int l = glow(state(p.x(), p.y(), p.z()));
            if (l > 0) {
                light.put(p, l);
                todo.add(p);
            }
        }
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                BlockPos n = p.offset(d[0], d[1], d[2]);
                int l = light.get(p) - 1;
                if (l > light.getOrDefault(n, 0) && free(n.x(), n.y(), n.z())) {
                    light.put(n, l);
                    todo.add(n);
                }
            }
        }
        for (BlockPos p : reached()) {
            assertTrue(light.getOrDefault(p, 0) >= 8, "luz " + light.get(p) + " en " + p);
        }
    }

    private static int glow(String s) {
        if (s.contains("froglight") || s.contains("sea_lantern") || s.contains("minecraft:lantern")) {
            return 15;
        }
        return s.contains("end_rod") ? 14 : 0;
    }

    /** Las cuatro taquillas, con su color y lo que lleva dentro cada una, y nada de la otra noche. */
    @Test
    void whatItsSignsSay() {
        String all = WORLD.signs.values().stream().map(l -> String.join(" ", l).strip()).sorted().collect(Collectors.joining(" | "));
        for (String s : List.of("LA GARITA de Xosé", "SALIDA a la estación", "UNA VELA por un perdido", "ROJA Linterna de Xosé", "AZUL Plano de evacuación",
                "AMARILLA Termo de café", "VERDE Extintor", "PUNTO DE REUNIÓN")) {
            assertTrue(all.contains(s), s + " en: " + all);
        }
        for (String s : List.of("SOMBRERO", "MENESTERES", "Hogwarts", "Filch")) {
            assertFalse(all.toLowerCase().contains(s.toLowerCase()), s);
        }
        WORLD.signs.forEach((p, lines) -> {
            assertEquals(4, lines.size());
            lines.forEach(l -> assertTrue(l.length() <= 15, l));
            String s = WORLD.state(p.x(), p.y(), p.z());
            int[] d = s.contains("facing=south") ? new int[]{0, -1} : s.contains("facing=north") ? new int[]{0, 1} : s.contains("facing=east") ? new int[]{-1, 0} : new int[]{1, 0};
            int behind = BlockShape.of(WORLD.state(p.x() + d[0], p.y(), p.z() + d[1]));
            assertTrue(behind != BlockShape.EMPTY, "cartel en el aire: " + lines);
        });
    }
}
