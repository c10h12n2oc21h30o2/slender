package dev.two.slender.api;

import dev.two.slender.stats.StatsBook;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Las estadísticas de un jugador como las ve otro plugin: un mapa inmutable de nombres estables a números (solo tipos del
 * JDK). Todos los mapas conocidos salen siempre, con su cero: una clave que falta no significa cero. Puro.
 */
public final class ProgressSnapshots {
    public static final int SCHEMA_VERSION = 1;

    private ProgressSnapshots() {
    }

    /** {@code t} a {@code null}: el jugador aún no ha terminado ninguna partida. */
    public static Map<String, Long> of(StatsBook.Totals t, Collection<String> maps) {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("schema_version", (long) SCHEMA_VERSION);
        m.put("profile_exists", t == null ? 0L : 1L);
        m.put("matches_played", t == null ? 0L : t.matchesPlayed);
        m.put("matches_abandoned", t == null ? 0L : t.matchesAbandoned);
        m.put("survivor_matches", t == null ? 0L : t.survivorMatches);
        m.put("escapes", t == null ? 0L : t.escapes);
        m.put("deaths", t == null ? 0L : t.deaths);
        m.put("pages_collected", t == null ? 0L : t.pagesCollected);
        m.put("team_wins", t == null ? 0L : t.teamWins);
        m.put("solo_escapes", t == null ? 0L : t.soloEscapes);
        m.put("full_team_escapes", t == null ? 0L : t.fullTeamEscapes);
        m.put("best_escape_millis", t == null ? 0L : t.bestEscapeMillis);
        m.put("slender_matches", t == null ? 0L : t.slenderMatches);
        m.put("slender_wins", t == null ? 0L : t.slenderWins);
        m.put("slender_kills", t == null ? 0L : t.slenderKills);
        m.put("coop_matches", t == null ? 0L : t.coopMatches);
        m.put("asim_matches", t == null ? 0L : t.asimMatches);
        m.put("playtime_millis", t == null ? 0L : t.playtimeMillis);
        m.put("night_phases_won", t == null ? 0L : t.nightPhasesWon);
        m.put("nights_completed", t == null ? 0L : t.nightsCompleted);
        long distinct = 0;
        for (String map : maps) {
            if (!map.matches("[a-z0-9_]{1,40}")) {
                continue;
            }
            long n = t == null ? 0L : t.mapEscapes.getOrDefault(map, 0L);
            m.put("map_escapes_" + map, n);
            if (n > 0) {
                distinct++;
            }
        }
        m.put("maps_escaped", distinct);
        if (m.values().stream().anyMatch(n -> n < 0)) {
            throw new IllegalStateException("Estadísticas negativas");
        }
        return Map.copyOf(m);
    }
}
