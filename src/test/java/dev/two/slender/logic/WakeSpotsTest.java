package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.WayOut.Cell;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 1.21: dónde se despierta sin cabeza. */
class WakeSpotsTest {
    private static Cell cell(double x, double toExit) {
        return new Cell(x, 1, 0, 20, toExit);
    }

    private static Optional<Cell> pick(List<Cell> cells, boolean escape, Set<Double> wet, Set<Double> seen, int seed) {
        return WakeSpots.pick(cells, escape, c -> !wet.contains(c.x()), c -> seen.contains(c.x()), new Random(seed));
    }

    @Test
    void whereYouCannotSeeTheHeadIfPossible() {
        List<Cell> cells = List.of(cell(1, 50), cell(2, 50), cell(3, 50), cell(4, 50));
        Set<Double> picked = new HashSet<>();
        for (int seed = 0; seed < 60; seed++) {
            picked.add(pick(cells, false, Set.of(), Set.of(1.0, 3.0), seed).orElseThrow().x());
        }
        assertEquals(Set.of(2.0, 4.0), picked, "nunca donde se ve, y no siempre en el mismo");
        assertTrue(pick(cells, false, Set.of(), Set.of(1.0, 2.0, 3.0, 4.0), 1).isPresent(), "si se ve desde todos, vale uno cualquiera");
    }

    /** Despertar junto a la salida sería un premio. */
    @Test
    void escapingAsFarFromTheExitAsPossible() {
        List<Cell> cells = List.of(cell(1, 12), cell(2, 40), cell(3, 38), cell(4, 5));
        assertEquals(2, pick(cells, true, Set.of(), Set.of(2.0), 3).orElseThrow().x(), "aunque se vea");
        assertEquals(3, pick(cells, true, Set.of(2.0), Set.of(), 3).orElseThrow().x(), "o el siguiente en el que quepa");
    }

    @Test
    void itKeepsLookingUntilOneFits() {
        List<Cell> cells = new ArrayList<>();
        Set<Double> wet = new HashSet<>();
        for (double x = 0; x < 300; x++) {
            cells.add(cell(x, x));
            wet.add(x);
        }
        assertTrue(pick(cells, false, wet, Set.of(), 1).isEmpty(), "todo agua: en ninguno");
        wet.remove(177.0);
        assertEquals(177, pick(cells, false, wet, Set.of(), 1).orElseThrow().x());
        assertTrue(pick(List.of(), false, Set.of(), Set.of(), 1).isEmpty());
    }
}
