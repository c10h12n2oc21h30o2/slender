package dev.two.slender.api;

import dev.two.slender.stats.MatchRecord;
import dev.two.slender.stats.PlayerResult;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Una partida del diario como la ve otro plugin: mapas y listas inmutables con String, Long y Boolean (nada de clases de
 * Slender, para que nadie tenga que enlazarlas). Los tiempos van en milisegundos (un tick, 50 ms). Puro.
 */
public final class MatchMaps {
    public static final int SCHEMA_VERSION = 1;
    public static final String GAME = "Slender";

    private MatchMaps() {
    }

    public static Map<String, Object> of(MatchRecord r, String journalId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("schema_version", (long) SCHEMA_VERSION);
        m.put("game", GAME);
        m.put("journal", journalId);
        m.put("seq", r.seq());
        m.put("match_id", r.matchId());
        m.put("kind", r.kind());
        m.put("map", r.map());
        m.put("mode", r.mode());
        m.put("started_at_ms", r.startedAtMs());
        m.put("ended_at_ms", r.endedAtMs());
        m.put("duration_ms", r.durationTicks() * 50L);
        m.put("winner", r.winner());
        m.put("aborted", r.aborted());
        m.put("forced_start", r.forcedStart());
        m.put("expected_players", (long) r.players().size());
        m.put("start_players", (long) r.startPlayers());
        m.put("total_pages", (long) r.totalPages());
        m.put("pages_collected", (long) r.pagesCollected());
        m.put("night_phase", (long) r.nightPhase());
        List<Map<String, Object>> players = new ArrayList<>();
        for (PlayerResult p : r.players()) {
            Map<String, Object> j = new LinkedHashMap<>();
            j.put("uuid", p.id().toString());
            j.put("name", p.name());
            j.put("role", p.role());
            j.put("result", p.result());
            j.put("pages", (long) p.pages());
            j.put("playtime_ms", p.aliveTicks() * 50L);
            j.put("escape_ms", p.escapeTicks() < 0 ? -1L : p.escapeTicks() * 50L);
            players.add(Map.copyOf(j));
        }
        m.put("participants", List.copyOf(players));
        return Map.copyOf(m);
    }
}
