package dev.two.slender.map.builders.instituto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.BlockPos;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** El suelo apuntado de cada fase es el que de verdad se pisa. Si cambia el mapa, aquí sale el fichero nuevo. */
class InstitutoFloorTest {
    /** Las casillas de suelo de una obra: en seco y a la altura de una planta (encima de un mueble no va un baúl, ni aparece él). */
    static int[] cells(Works.Work w) {
        return w.floor().stream().filter(c -> c[1] - Math.floor(c[1]) <= 0.5 && Math.floorMod((int) Math.floor(c[1]) - 2, InstitutoLayout.STOREY) == 0)
                .filter(c -> !w.wet((int) c[0], (int) Math.floor(c[1]), (int) c[2]))
                .mapToInt(c -> FloorTable.index((int) c[0], (int) Math.floor(c[1]), (int) c[2])).sorted().distinct().toArray();
    }

    static Map<String, int[]> floors() {
        Map<String, int[]> out = new LinkedHashMap<>();
        Works.all().forEach(w -> out.put(w.s.id(), cells(w)));
        return out;
    }

    @Test
    void theFloorInTheJarIsTheOneThatIsWalked() throws IOException {
        Map<String, int[]> real = floors();
        Map<String, int[]> jar;
        try {
            jar = FloorTable.resource("maps/instituto/suelo.gz");
        } catch (RuntimeException e) {
            jar = Map.of();
        }
        boolean same = jar.keySet().equals(real.keySet());
        for (String id : real.keySet()) {
            same &= Arrays.equals(real.get(id), jar.get(id));
        }
        if (!same) {
            Path good = Path.of("build/suelo.gz");
            Files.createDirectories(good.getParent());
            try (OutputStream out = Files.newOutputStream(good)) {
                FloorTable.write(out, real);
            }
        }
        assertTrue(same, "el suelo ha cambiado: el bueno está en build/suelo.gz; va en src/main/resources/maps/instituto");
    }

    @Test
    void whatIsWrittenIsReadBack() throws IOException {
        Map<String, int[]> floors = new LinkedHashMap<>();
        floors.put("uno", new int[]{0, 1, 127, 128, 300, 100000, FloorTable.index(399, 42, 449)});
        floors.put("dos", new int[0]);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        FloorTable.write(out, floors);
        Map<String, int[]> back = FloorTable.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(floors.keySet(), back.keySet());
        floors.forEach((id, cells) -> assertArrayEquals(cells, back.get(id)));
        int i = FloorTable.index(182, 7, 184);
        assertEquals(new BlockPos(182, 7, 184), new BlockPos(FloorTable.x(i), FloorTable.y(i), FloorTable.z(i)));
        assertEquals(-1, FloorTable.index(-1, 2, 5));
        assertEquals(-1, FloorTable.index(400, 2, 5));
    }

    /** Él, solo en suelo de la fase: ni al otro lado de la puerta ni en los edificios cerrados. */
    @Test
    void heOnlyStandsWhereThePlayersGo() {
        for (Works.Work w : Works.all()) {
            InstitutoSection b = new InstitutoSection(w.s, cells(w));
            BlockPos zero = b.origin(0).offset(InstitutoLayout.SHIFT_X, InstitutoLayout.SHIFT_Y, InstitutoLayout.SHIFT_Z);
            BlockPos at = w.spawns().get(0);
            assertTrue(b.slenderCanStand(zero.x() + at.x(), zero.y() + at.y(), zero.z() + at.z()), w.s.id());
            assertFalse(b.slenderCanStand(zero.x() + 12, zero.y() + 2, zero.z() + 200), w.s.id() + ": en la calle, al otro lado de la valla");
            BlockPos out = w.s.exit().min();
            assertFalse(b.slenderCanStand(zero.x() + out.x(), zero.y() + out.y(), zero.z() + out.z()), w.s.id() + ": en la salida");
            assertTrue(b.floorCount() > 2000, w.s.id() + ": " + b.floorCount());
            for (int i = 0; i < b.floorCount(); i += 97) {
                BlockPos c = b.floorWorld(i);
                assertTrue(b.slenderCanStand(c.x(), c.y(), c.z()));
            }
        }
    }
}
