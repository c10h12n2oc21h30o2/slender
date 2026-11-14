package dev.two.slender.api;

import static org.junit.jupiter.api.Assertions.*;

import dev.two.slender.stats.MatchRecord;
import dev.two.slender.stats.PlayerResult;
import dev.two.slender.stats.StatsBook;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ApiMapsTest {
    static final UUID A = UUID.fromString("a0000000-0000-4000-8000-000000000001");

    @Test
    void missingProfileIsExplicitZerosForEveryKnownMap() {
        Map<String, Long> m = ProgressSnapshots.of(null, List.of("bosque", "hw_torres"));
        assertEquals(1L, m.get("schema_version"));
        assertEquals(0L, m.get("profile_exists"));
        assertEquals(0L, m.get("escapes"));
        assertEquals(0L, m.get("map_escapes_bosque"));
        assertEquals(0L, m.get("map_escapes_hw_torres"));
        assertEquals(0L, m.get("maps_escaped"));
        assertThrows(UnsupportedOperationException.class, () -> m.put("escapes", 99L));
    }

    @Test
    void snapshotCarriesTotalsUnderStableNames() {
        StatsBook b = new StatsBook();
        b.apply(new MatchRecord(1, "m", "classic", "bosque", "coop", 10, 20, 2400, "SURVIVORS", false, false, 1, 8, 8, 0,
                List.of(new PlayerResult(A, "Ana", PlayerResult.SURVIVOR, PlayerResult.ESCAPED, 8, 2400, 2400))));
        Map<String, Long> m = ProgressSnapshots.of(b.of(A), List.of("bosque", "maizal"));
        assertEquals(1L, m.get("profile_exists"));
        assertEquals(1L, m.get("matches_played"));
        assertEquals(8L, m.get("pages_collected"));
        assertEquals(120_000L, m.get("best_escape_millis"));
        assertEquals(1L, m.get("solo_escapes"));
        assertEquals(1L, m.get("map_escapes_bosque"));
        assertEquals(0L, m.get("map_escapes_maizal"));
        assertEquals(1L, m.get("maps_escaped"));
    }

    @Test
    void matchMapUsesOnlyJdkTypes() {
        MatchRecord r = new MatchRecord(4, "m-4", "classic", "bosque", "asim", 10, 20, 100, "SLENDER", false, true, 2, 8, 3, 0,
                List.of(new PlayerResult(A, "Ana", PlayerResult.SURVIVOR, PlayerResult.DEAD, 3, 60, -1)));
        Map<String, Object> m = MatchMaps.of(r, "diario-1");
        assertEquals("Slender", m.get("game"));
        assertEquals("diario-1", m.get("journal"));
        assertEquals(4L, m.get("seq"));
        assertEquals("m-4", m.get("match_id"));
        assertEquals(5_000L, m.get("duration_ms"));
        assertEquals(Boolean.TRUE, m.get("forced_start"));
        assertEquals(Boolean.FALSE, m.get("aborted"));
        assertEquals(1L, m.get("expected_players"));
        for (Object v : m.values()) {
            assertTrue(v instanceof String || v instanceof Long || v instanceof Boolean || v instanceof List, v.getClass().getName());
        }
        List<?> players = (List<?>) m.get("participants");
        Map<?, ?> p = (Map<?, ?>) players.get(0);
        assertEquals(A.toString(), p.get("uuid"));
        assertEquals(3_000L, p.get("playtime_ms"));
        assertEquals(-1L, p.get("escape_ms"));
        for (Object v : p.values()) {
            assertTrue(v instanceof String || v instanceof Long, v.getClass().getName());
        }
    }
}
