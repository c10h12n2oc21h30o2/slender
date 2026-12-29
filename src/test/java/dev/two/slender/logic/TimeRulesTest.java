package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class TimeRulesTest {
    private final TreeMap<Integer, Double> table = new TreeMap<>(Map.of(1, 1.5, 2, 1.25, 3, 1.1, 4, 1.0));

    /** 1.15: cuantos menos, más tiempo («a partir de N jugadores»). */
    @Test
    void fewPlayersGetMoreTime() {
        assertEquals(1800, TimeRules.scaled(1200, 1, table));
        assertEquals(1500, TimeRules.scaled(1200, 2, table));
        assertEquals(1320, TimeRules.scaled(1200, 3, table));
        assertEquals(1200, TimeRules.scaled(1200, 4, table));
        assertEquals(1200, TimeRules.scaled(1200, 9, table));
        assertEquals(1800, TimeRules.scaled(1200, 0, table), "sin supervivientes contados, como uno solo");
    }

    @Test
    void emptyTableLeavesTheTimeAlone() {
        assertEquals(1200, TimeRules.scaled(1200, 1, new TreeMap<>()));
    }

    /** La huida se alarga si la salida queda lejos; el paso supuesto ya cuenta que los pasillos dan rodeos. */
    @Test
    void escapeGrowsWithTheDistance() {
        assertEquals(90, EscapeTime.seconds(90, 100.0));
        assertEquals(112, EscapeTime.seconds(90, 200.0));
    }
}
