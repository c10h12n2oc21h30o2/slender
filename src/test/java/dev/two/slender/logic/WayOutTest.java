package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Zone;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.16: el camino andando hasta la salida. */
class WayOutTest {
    /**
     * Plano visto desde arriba (x hacia la derecha, z hacia abajo): '.' suelo a ras, un dígito es la altura del
     * suelo, '#' una pared y 'w' un foso de agua de 3 de hondo. A ras se pisa en y = 1.
     */
    private static WayOut scene(WayOut.Columns allowed, int sx, int sz, int ex, int ez, String... rows) {
        int stone = BlockShape.of("minecraft:stone");
        int water = BlockShape.of("minecraft:water[level=0]");
        WayOut.Cells cells = (x, y, z) -> {
            if (z < 0 || z >= rows.length || x < 0 || x >= rows[z].length()) {
                return BlockShape.EMPTY;
            }
            char c = rows[z].charAt(x);
            if (c == '#') {
                return y <= 4 ? stone : BlockShape.EMPTY;
            }
            if (c == 'w') {
                return y <= -3 ? stone : y <= 0 ? water : BlockShape.EMPTY;
            }
            return y <= (c == '.' ? 0 : c - '0') ? stone : BlockShape.EMPTY;
        };
        int sh = height(rows, sx, sz);
        int eh = height(rows, ex, ez);
        return WayOut.compute(cells, List.of(new BlockPos(sx, sh + 1, sz)),
                new Zone(new BlockPos(0, -10, 0), new BlockPos(rows[0].length() - 1, 20, rows.length - 1)),
                new Zone(new BlockPos(ex, eh + 1, ez), new BlockPos(ex, eh + 2, ez)), allowed);
    }

    private static int height(String[] rows, int x, int z) {
        char c = rows[z].charAt(x);
        return Character.isDigit(c) ? c - '0' : 0;
    }

    private static WayOut scene(int sx, int sz, int ex, int ez, String... rows) {
        return scene((x, z) -> true, sx, sz, ex, ez, rows);
    }

    /** 1.17: dónde puede asomar el falso Slender: solo sitios andables desde los que se llega a la salida. */
    @Test
    void thePlacesAroundAreThoseConnectedToTheExit() {
        WayOut way = scene(0, 0, 5, 0,
                "..#...",
                "..#.2.",
                "......");
        java.util.List<double[]> near = way.around(0.5, 1, 0.5, 2.3);
        assertEquals(java.util.Set.of("0.5 1.0 0.5", "1.5 1.0 0.5", "0.5 1.0 1.5", "1.5 1.0 1.5", "0.5 1.0 2.5", "1.5 1.0 2.5"),
                near.stream().map(c -> c[0] + " " + c[1] + " " + c[2]).collect(java.util.stream.Collectors.toSet()));
        assertTrue(way.around(0.5, 1, 0.5, 30).size() > near.size());
        assertTrue(way.around(200, 1, 200, 10).isEmpty());
        assertEquals(5, scene(0, 0, 4, 0, "55555..").around(4, 6, 0.5, 30).size(), "del foso no se sale: ahí no");
    }

    /** 1.19: dónde mirar si hay lámparas y puertas: donde se puede andar con salida, y al lado. */
    @Test
    void theSectionsPeopleWalkThrough() {
        java.util.Set<BlockPos> near = scene(0, 0, 4, 0, ".....").sections();
        assertTrue(near.contains(new BlockPos(0, 0, 0)) && near.contains(new BlockPos(1, 1, 1)) && near.contains(new BlockPos(-1, -1, -1)));
        assertEquals(27, near.size(), "la suya y las 26 de alrededor");
        java.util.Set<BlockPos> far = scene((x, z) -> true, 0, 0, 4, 0, "55555" + ".".repeat(60)).sections();
        assertTrue(far.stream().allMatch(s -> s.x() <= 1), "abajo, de donde no se sale, no hace falta: " + far);
    }

    /** 1.19: de dónde hay que sacar a quien se cae. Cuenta lo que pisa, no lo que tiene al lado. */
    @Test
    void aPitIsATrapEvenIfTheLedgeIsClose() {
        WayOut deep = scene(0, 0, 4, 0, "55555..");
        assertEquals(WayOut.Place.OUT, deep.place(0.5, 6, 0.5));
        assertEquals(WayOut.Place.TRAPPED, deep.place(5.5, 1, 0.5));
        assertEquals(WayOut.Place.OUT, deep.place(5.2, 6, 0.5), "asomado al borde sigue arriba");
        assertEquals(WayOut.Place.UNKNOWN, deep.place(5.9, 4, 0.5), "cayendo no se sabe");
        assertEquals(WayOut.Place.UNKNOWN, deep.place(300, 6, 300));
        WayOut shallow = scene(0, 0, 2, 0, "22200");
        assertEquals(WayOut.Place.TRAPPED, shallow.place(3.5, 1, 0.5), "dos bloques tampoco se suben");
        assertEquals(WayOut.Place.TRAPPED, shallow.place(3.05, 1, 0.5), "ni pegado a la pared");
        assertEquals(WayOut.Place.OUT, scene(0, 0, 2, 0, "11100").place(3.5, 1, 0.5), "uno sí");
    }

    @Test
    void waterYouCannotClimbOutOfIsATrap() {
        WayOut lake = scene(0, 0, 2, 0, "555www");
        assertEquals(WayOut.Place.TRAPPED, lake.place(4.5, 0.4, 0.5), "flotando");
        assertEquals(WayOut.Place.TRAPPED, lake.place(4.5, -2, 0.5), "en el fondo");
        assertEquals(WayOut.Place.OUT, scene(0, 0, 6, 0, "..www..").place(3.5, 0.4, 0.5), "de este foso se sale");
    }

    @Test
    void theDistanceIsTheWalkNotTheStraightLine() {
        WayOut.Way way = scene(0, 0, 5, 0,
                "..#...",
                "..#...",
                "..#...",
                "......").from(0.5, 1, 0.5).orElseThrow();
        assertTrue(way.distance() > 8 && way.distance() < 12, "rodea la pared (en recta son 5): " + way.distance());
        assertTrue(way.z() > 0.5, "apunta hacia el hueco, no a través de la pared: " + way);
    }

    @Test
    void openGroundIsCrossedDiagonally() {
        String row = "..........";
        WayOut.Way way = scene(0, 0, 9, 9, row, row, row, row, row, row, row, row, row, row)
                .from(0.5, 1, 0.5).orElseThrow();
        assertEquals(12.7, way.distance(), 1.0);
    }

    @Test
    void aLongCorridorPointsFarAhead() {
        WayOut.Way way = scene(0, 0, 15, 0, "................").from(0.5, 1, 0.5).orElseThrow();
        assertTrue(way.x() >= 6.5, "apunta lejos: " + way);
        assertEquals(15, way.distance(), 0.01);
    }

    @Test
    void youCanDropDownButNotClimbAWall() {
        assertTrue(scene(0, 0, 5, 0, "444...").from(0.5, 5, 0.5).isPresent(), "desde la meseta se salta abajo");
        assertTrue(scene(5, 0, 0, 0, "444...").from(5.5, 1, 0.5).isEmpty(), "desde abajo no se sube 4 bloques");
    }

    @Test
    void oneBlockStepsAreClimbedByJumpingButNotTwo() {
        assertTrue(scene(0, 0, 4, 0, "01234").from(0.5, 1, 0.5).isPresent());
        assertTrue(scene(0, 0, 2, 0, "022").from(0.5, 1, 0.5).isEmpty());
    }

    @Test
    void waterCanBeSwumAcrossAndOutOf() {
        WayOut way = scene(0, 0, 6, 0, "..www..");
        assertTrue(way.from(0.5, 1, 0.5).isPresent(), "se cruza nadando");
        assertTrue(way.from(3.5, -2, 0.5).isPresent(), "desde el fondo del foso se sale");
        WayOut.Way across = way.from(0.5, 1, 0.5).orElseThrow();
        assertTrue(across.effort() > across.distance() + 2, "nadando se tarda más: " + across);
    }

    @Test
    void theArrowTakesTheStairsInsteadOfJumpingOffACliff() {
        // meseta de 5: tirándose son 9 bloques; bajando por la escalera de la fila de abajo, unos 12
        WayOut.Way way = scene(0, 0, 9, 0,
                "555.......",
                "5.........",
                "54321.....").from(0.5, 6, 0.5).orElseThrow();
        assertTrue(way.z() > 0.5, "apunta a la escalera: " + way);
        assertTrue(way.distance() > 10, "la distancia es la de la escalera: " + way);
    }

    @Test
    void columnsOutsideTheZoneAreNotUsed() {
        assertTrue(scene((x, z) -> !(x == 2 && z == 2), 0, 0, 4, 0, "..#..", "..#..", ".....")
                .from(0.5, 1, 0.5).isEmpty());
    }

    @Test
    void jumpingOrHuggingAWallStillFindsTheWay() {
        WayOut way = scene(0, 0, 4, 0, ".....");
        assertTrue(way.from(0.5, 2.2, 0.5).isPresent(), "en pleno salto");
        assertTrue(way.from(2.5, 1, 1.2).isPresent(), "con los pies casi en la columna de al lado");
        assertEquals(0, way.from(4.5, 1, 0.5).orElseThrow().distance(), 0.01);
    }

    @Test
    void noWayMeansNoHint() {
        assertTrue(scene(0, 0, 2, 0, ".#.").from(0.5, 1, 0.5).isEmpty());
    }

    /** 1.21: lo que se anda hasta un sitio cualquiera, no hasta la salida. */
    @Test
    void theWalkToAPlaceGoesAroundWalls() {
        WayOut.Approach head = scene(0, 0, 5, 0,
                "..#...",
                "..#...",
                "..#...",
                "......").to(3.4, 1, 0.4, 40).orElseThrow();
        assertArrayEquals(new double[]{3.5, 1, 0.5}, head.place(), 1e-9);
        WayOut.Way way = head.from(0.5, 1, 0.5).orElseThrow();
        assertEquals(8.4, way.distance(), 0.1, "rodea la pared; en recta son 3");
        assertTrue(way.z() > 0.5, "apunta al hueco: " + way);
        assertEquals(0, head.from(3.5, 1, 0.5).orElseThrow().distance(), 1e-6);
    }

    /** 1.22: de varios sitios, el que queda más cerca andando, aunque en línea recta haya otro al lado. */
    @Test
    void theNearestOfSeveralIsByWalking() {
        WayOut map = scene(0, 0, 5, 0,
                "..#...",
                "..#...",
                "..#...",
                "......");
        WayOut.Approach pages = map.toAny(List.of(new double[]{3.5, 1, 0.5}, new double[]{0.5, 1, 3.5}), 40).orElseThrow();
        assertEquals(3, pages.from(0.5, 1, 0.5).orElseThrow().distance(), 0.1, "la otra está a 3 en recta, pero hay una pared");
        assertArrayEquals(new double[]{0.5, 1, 3.5}, pages.place(0.5, 1, 0.5).orElseThrow(), 1e-9);
        assertArrayEquals(new double[]{3.5, 1, 0.5}, pages.place(4.5, 1, 0.5).orElseThrow(), 1e-9);
    }

    @Test
    void placesNobodyStandsAtAreLeftOut() {
        WayOut map = scene(0, 0, 5, 0, "......");
        assertEquals(3, map.toAny(List.of(new double[]{0.5, 40, 0.5}, new double[]{3.5, 1, 0.5}), 40).orElseThrow()
                .from(0.5, 1, 0.5).orElseThrow().distance(), 1e-6);
        assertTrue(map.toAny(List.of(new double[]{0.5, 40, 0.5}), 40).isEmpty());
        assertTrue(map.toAny(List.of(), 40).isEmpty());
    }

    /** Se baja lo que se baja andando; ni saltos al vacío ni paredes. */
    @Test
    void aPlaceDownALongFallIsNotReached() {
        WayOut low = scene(0, 0, 4, 0, "333..");
        assertTrue(low.to(4.5, 1, 0.5, 40).orElseThrow().from(0.5, 4, 0.5).isPresent(), "tres bloques se bajan");
        assertTrue(low.to(0.5, 4, 0.5, 40).orElseThrow().from(4.5, 1, 0.5).isEmpty(), "pero no se suben");
        assertTrue(scene(0, 0, 4, 0, "555..").to(4.5, 1, 0.5, 40).orElseThrow().from(0.5, 6, 0.5).isEmpty(), "cinco, ni eso");
    }

    @Test
    void theCellsAtThatWalkKnowHowFarTheExitIs() {
        java.util.List<WayOut.Cell> cells = scene(0, 0, 15, 0, "................").to(8.5, 1, 0.5, 40).orElseThrow().cells(4, 6);
        assertEquals(java.util.Set.of("2.5 6 13", "3.5 5 12", "4.5 4 11", "12.5 4 3", "13.5 5 2", "14.5 6 1"),
                cells.stream().map(c -> c.x() + " " + Math.round(c.walk()) + " " + Math.round(c.toExit()))
                        .collect(java.util.stream.Collectors.toSet()));
        double swim = scene(0, 0, 6, 0, "..www..").to(6.5, 1, 0.5, 40).orElseThrow().cells(0, 40).stream()
                .filter(c -> c.x() == 0.5).findFirst().orElseThrow().walk();
        assertTrue(swim > 8, "nadando se tarda más de los 6 bloques que hay: " + swim);
    }

    /** De un foso del que no se sale no se puede partir, aunque la cabeza esté al lado. */
    @Test
    void whereThereIsNoExitIsNotACell() {
        java.util.List<WayOut.Cell> cells = scene(0, 0, 2, 0, "33300").to(4.5, 1, 0.5, 40).orElseThrow().cells(0, 40);
        assertEquals(java.util.Set.of(4.0), cells.stream().map(WayOut.Cell::y).collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void itLooksOnlyAsFarAsAsked() {
        WayOut.Approach near = scene(0, 0, 15, 0, "................").to(8.5, 1, 0.5, 5).orElseThrow();
        assertTrue(near.from(4.5, 1, 0.5).isPresent());
        assertTrue(near.from(0.5, 1, 0.5).isEmpty());
        assertEquals(11, near.cells(0, 100).size());
    }

    @Test
    void thereIsNoWalkToWhereNobodyStands() {
        WayOut way = scene(0, 0, 4, 0, ".....");
        assertTrue(way.to(200, 1, 200, 40).isEmpty());
        assertTrue(way.to(2.5, 9, 0.5, 40).isEmpty(), "en el aire");
        assertTrue(way.to(2.5, 1, 0.5, 40).isPresent());
    }

    /** Anda a trozos hasta que llega, se queda sin camino o pasan 60 pasos: por dónde ha ido, "x,z" de cada parada. */
    private static java.util.List<String> chase(WayOut way, double x, double y, double z, double tx, double ty, double tz, double blocks) {
        WayOut.Hunt hunt = way.hunt();
        java.util.List<String> trail = new java.util.ArrayList<>();
        for (int i = 0; i < 60; i++) {
            java.util.Optional<WayOut.Step> s = hunt.step(x, y, z, tx, ty, tz, blocks, 60);
            if (s.isEmpty()) {
                trail.add("sin camino");
                return trail;
            }
            assertTrue(Math.hypot(s.get().x() - x, s.get().z() - z) <= blocks + 1e-6, "da un paso más largo de la cuenta");
            x = s.get().x();
            y = s.get().y();
            z = s.get().z();
            trail.add((int) Math.floor(x) + "," + (int) Math.floor(z));
            if (Math.hypot(x - tx, z - tz) < 0.8) {
                trail.add("llega");
                return trail;
            }
        }
        return trail;
    }

    /** 1.22: Slender va a por alguien doblando la esquina, sin pisar la pared. */
    @Test
    void heWalksRoundTheCorner() {
        String[] rows = {
                "..#..",
                "..#..",
                "..#..",
                "....."};
        java.util.List<String> trail = chase(scene(0, 0, 4, 3, rows), 0.5, 1, 0.5, 4.5, 1, 0.5, 0.7);
        assertEquals("llega", trail.getLast(), trail.toString());
        assertTrue(trail.stream().noneMatch(c -> c.equals("2,0") || c.equals("2,1") || c.equals("2,2")), "por la pared: " + trail);
        assertTrue(trail.contains("2,3"), trail.toString());
    }

    /** 1.22: sube y baja escalones con los pies en el suelo. */
    @Test
    void heClimbsStepsOnTheWay() {
        WayOut.Hunt hunt = scene(0, 0, 4, 0, ".12..").hunt();
        assertEquals(2.0, hunt.step(0.5, 1, 0.5, 4.5, 1, 0.5, 1, 60).orElseThrow().y(), 1e-9);
        assertEquals(3.0, hunt.step(1.5, 2, 0.5, 4.5, 1, 0.5, 1, 60).orElseThrow().y(), 1e-9);
        assertEquals(1.0, hunt.step(2.5, 3, 0.5, 4.5, 1, 0.5, 1, 60).orElseThrow().y(), 1e-9);
    }

    /** 1.22: no nada, no se tira desde alto y no sigue a quien está demasiado lejos. */
    @Test
    void heDoesNotSwimJumpFromHighNorGoTooFar() {
        assertEquals(java.util.List.of("sin camino"), chase(scene(0, 0, 4, 0, "..ww."), 0.5, 1, 0.5, 4.5, 1, 0.5, 1));
        assertEquals(java.util.List.of("sin camino"), chase(scene(0, 0, 4, 0, "55..."), 0.5, 6, 0.5, 4.5, 1, 0.5, 1));
        WayOut lane = scene(0, 0, 39, 0, ".".repeat(40));
        assertTrue(lane.hunt().step(0.5, 1, 0.5, 39.5, 1, 0.5, 1, 20).isEmpty());
        assertTrue(lane.hunt().step(0.5, 1, 0.5, 39.5, 1, 0.5, 1, 60).isPresent());
    }

    /** 1.22: lo que le queda va bajando, también si el otro se mueve (se reaprovechan las cuentas). */
    @Test
    void theSameHuntFollowsSomeoneWhoMoves() {
        WayOut.Hunt hunt = scene(0, 0, 9, 0, "..........").hunt();
        WayOut.Step one = hunt.step(0.5, 1, 0.5, 5.5, 1, 0.5, 1, 60).orElseThrow();
        assertEquals(4.0, one.left(), 1e-6);
        WayOut.Step two = hunt.step(one.x(), one.y(), one.z(), 8.5, 1, 0.5, 1, 60).orElseThrow();
        assertEquals(6.0, two.left(), 1e-6);
        assertEquals(2.5, two.x(), 1e-6);
        WayOut.Step back = hunt.step(two.x(), two.y(), two.z(), 0.5, 1, 0.5, 1, 60).orElseThrow();
        assertEquals(1.5, back.x(), 1e-6);
        assertEquals(0.0, hunt.step(3.5, 1, 0.5, 3.5, 1, 0.5, 1, 60).orElseThrow().left(), 1e-6, "ya está con él");
    }
}
