package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** 1.17: dónde se pone el falso para cada susto. El jugador, en (0,5, 64, 0,5) mirando al sur (yaw 0 = +z). */
class StageTest {
    private static List<double[]> floor(int radius) {
        List<double[]> out = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                out.add(new double[]{x + 0.5, 64, z + 0.5});
            }
        }
        return out;
    }

    private static double angle(double[] c, double yaw) {
        double to = Math.toDegrees(Math.atan2(-(c[0] - 0.5), c[2] - 0.5));
        return Math.abs(DeathShot.shortest(yaw, to));
    }

    @Test
    void farMeansFarAndNotInTheMiddleOfTheScreen() {
        List<double[]> p = Stage.pick(floor(30), 0.5, 64, 0.5, 0, Stage.FAR, new Random(1));
        assertFalse(p.isEmpty());
        for (double[] c : p) {
            double d = Math.hypot(c[0] - 0.5, c[2] - 0.5);
            assertTrue(d >= 9 && d <= 18, "" + d);
            assertTrue(angle(c, 0) >= 8 && angle(c, 0) <= 40, "" + angle(c, 0));
        }
        assertTrue(p.stream().anyMatch(c -> c[0] > 0.5) && p.stream().anyMatch(c -> c[0] < 0.5), "a los dos lados");
    }

    @Test
    void behindMeansBehindWhereverHeLooks() {
        for (double yaw : new double[]{0, 90, 179, -135}) {
            List<double[]> p = Stage.pick(floor(20), 0.5, 64, 0.5, yaw, Stage.BEHIND, new Random(2));
            assertFalse(p.isEmpty());
            p.forEach(c -> assertTrue(angle(c, yaw) >= 120, "a la espalda"));
        }
    }

    @Test
    void afterTheBlackoutHeIsInFront() {
        for (double[] c : Stage.pick(floor(20), 0.5, 64, 0.5, 90, Stage.BLACKOUT, new Random(2))) {
            assertTrue(angle(c, 90) <= 14);
            assertTrue(Math.hypot(c[0] - 0.5, c[2] - 0.5) <= 7.5);
        }
    }

    /** 1.22: de cerca, a su altura: en un hueco de escalera solo asomaría la cabeza. */
    @Test
    void closeUpHeStandsOnTheSameLevel() {
        List<double[]> steps = new ArrayList<>();
        floor(20).forEach(c -> steps.add(new double[]{c[0], 62, c[2]}));
        assertTrue(Stage.pick(steps, 0.5, 64, 0.5, 90, Stage.BLACKOUT, new Random(2)).isEmpty());
        assertTrue(Stage.pick(steps, 0.5, 64, 0.5, 0, Stage.BEHIND, new Random(2)).isEmpty());
        assertFalse(Stage.pick(steps, 0.5, 64, 0.5, 0, Stage.FAR, new Random(2)).isEmpty(), "de lejos, ladera arriba o abajo, sí");
        assertFalse(Stage.pick(steps, 0.5, 63, 0.5, 90, Stage.BLACKOUT, new Random(2)).isEmpty(), "un escalón no importa");
    }

    /** Encima de una mesa, solo si no hay suelo. */
    @Test
    void closeUpTheFloorComesBeforeATable() {
        List<double[]> room = new ArrayList<>();
        floor(20).forEach(c -> room.add(new double[]{c[0], Math.floor(c[2]) % 3 == 0 ? 64 : 65, c[2]}));
        List<double[]> p = Stage.pick(room, 0.5, 64, 0.5, 90, Stage.BLACKOUT, new Random(4));
        long low = p.stream().filter(c -> c[1] == 64).count();
        assertTrue(low > 0 && low < p.size());
        assertTrue(p.subList(0, (int) low).stream().allMatch(c -> c[1] == 64));
    }

    @Test
    void notOnAnotherFloorAndNotTooMany() {
        List<double[]> two = new ArrayList<>(floor(30));
        floor(30).forEach(c -> two.add(new double[]{c[0], 72, c[2]}));
        List<double[]> p = Stage.pick(two, 0.5, 64, 0.5, 0, Stage.FAR, new Random(1));
        assertTrue(p.stream().allMatch(c -> c[1] == 64));
        assertTrue(p.size() <= Stage.TRIES, "cada una cuesta mirar si se ve");
    }

    @Test
    void heCrossesFromSideToSide() {
        List<double[]> walk = Stage.crossing(floor(30), 0.5, 64, 0.5, 0, new Random(5));
        assertTrue(walk.size() >= 5 && walk.size() <= 9, "" + walk.size());
        for (int i = 1; i < walk.size(); i++) {
            assertEquals(1, Math.hypot(walk.get(i)[0] - walk.get(i - 1)[0], walk.get(i)[2] - walk.get(i - 1)[2]), 0.01);
        }
        double[] a = walk.get(0);
        double[] b = walk.get(walk.size() - 1);
        assertTrue(Math.abs(b[0] - a[0]) > 3.5, "de lado a lado");
        assertEquals(a[2], b[2], 1.5, "sin acercarse");
    }

    @Test
    void heCrossesOnlyOverFloor() {
        List<double[]> corridor = new ArrayList<>();
        for (int z = 0; z < 20; z++) {
            corridor.add(new double[]{0.5, 64, z + 0.5});
        }
        assertTrue(Stage.crossing(corridor, 0.5, 64, 0.5, 0, new Random(1)).isEmpty(), "en un pasillo recto no hay lado");
        for (int x = -6; x <= 6; x++) {
            corridor.add(new double[]{x + 0.5, 64.5, 12.5});
        }
        List<double[]> walk = Stage.crossing(corridor, 0.5, 64, 0.5, 0, new Random(1));
        assertFalse(walk.isEmpty(), "pero sí en el cruce del fondo");
        assertTrue(walk.stream().allMatch(c -> c[2] == 12.5));
    }

    /** 1.22: un grupo de pie, juntos pero sin pisarse, y todos en el mismo suelo. */
    @Test
    void aGroupStandsTogether() {
        List<double[]> cells = new java.util.ArrayList<>();
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                cells.add(new double[]{x + 0.5, z == 8 ? 66 : 64, z + 0.5});
            }
        }
        double[] middle = cells.get(40);
        List<double[]> group = Stage.group(cells, middle, 6, 3.5, 1.35, new java.util.Random(3));
        assertEquals(6, group.size());
        for (double[] a : group) {
            assertTrue(Math.hypot(a[0] - middle[0], a[2] - middle[2]) <= 3.5 && a[1] == 64);
            for (double[] b : group) {
                assertTrue(a == b || Math.hypot(a[0] - b[0], a[2] - b[2]) >= 1.3, "pegados");
            }
        }
        assertEquals(1, Stage.group(List.of(middle), middle, 6, 3.5, 1.35, new java.util.Random(3)).size(), "los que quepan");
    }
}
