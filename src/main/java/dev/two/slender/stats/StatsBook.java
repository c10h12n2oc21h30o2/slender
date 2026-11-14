package dev.two.slender.stats;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Las estadísticas de cada jugador, calculadas plegando el diario: no se guardan aparte, así que nunca pueden decir algo
 * distinto de lo que dice el diario. Las partidas anuladas no cuentan. Un tick son 50 ms. Puro.
 */
public final class StatsBook {
    private static final long MS_PER_TICK = 50L;

    /** Lo acumulado de un jugador. */
    public static final class Totals {
        public long matchesPlayed;
        public long matchesAbandoned;
        public long survivorMatches;
        public long escapes;
        public long deaths;
        public long pagesCollected;
        public long teamWins;
        public long soloEscapes;
        public long fullTeamEscapes;
        /** 0 = aún no ha escapado nunca. */
        public long bestEscapeMillis;
        public long slenderMatches;
        public long slenderWins;
        public long slenderKills;
        public long coopMatches;
        public long asimMatches;
        public long playtimeMillis;
        public long nightPhasesWon;
        public long nightsCompleted;
        public final Map<String, Long> mapEscapes = new TreeMap<>();
    }

    private final Map<UUID, Totals> byPlayer = new HashMap<>();

    /** Lo de {@code id}, o {@code null} si no ha terminado ninguna partida. */
    public Totals of(UUID id) {
        return this.byPlayer.get(id);
    }

    public int players() {
        return this.byPlayer.size();
    }

    public void apply(MatchRecord r) {
        if (r.aborted()) {
            return;
        }
        if (MatchRecord.NIGHT_WON.equals(r.kind())) {
            for (PlayerResult p : r.players()) {
                totals(p).nightsCompleted++;
            }
            return;
        }
        long survivors = r.players().stream().filter(PlayerResult::survivor).count();
        long escaped = r.players().stream().filter(p -> p.survivor() && p.escaped()).count();
        long dead = r.players().stream().filter(p -> p.survivor() && PlayerResult.DEAD.equals(p.result())).count();
        for (PlayerResult p : r.players()) {
            Totals t = totals(p);
            if (p.left()) {
                t.matchesAbandoned++;
                continue;
            }
            t.matchesPlayed++;
            t.playtimeMillis += p.aliveTicks() * MS_PER_TICK;
            if ("asim".equals(r.mode())) {
                t.asimMatches++;
            } else {
                t.coopMatches++;
            }
            if (!p.survivor()) {
                t.slenderMatches++;
                t.slenderKills += dead;
                if ("SLENDER".equals(r.winner())) {
                    t.slenderWins++;
                }
                continue;
            }
            t.survivorMatches++;
            t.pagesCollected += p.pages();
            if (r.survivorsWon()) {
                t.teamWins++;
                if (MatchRecord.NIGHT_PHASE.equals(r.kind())) {
                    t.nightPhasesWon++;
                }
            }
            if (PlayerResult.DEAD.equals(p.result())) {
                t.deaths++;
            }
            if (p.escaped()) {
                t.escapes++;
                t.mapEscapes.merge(r.map(), 1L, Long::sum);
                long ms = Math.max(0, p.escapeTicks()) * MS_PER_TICK;
                if (ms > 0 && (t.bestEscapeMillis == 0 || ms < t.bestEscapeMillis)) {
                    t.bestEscapeMillis = ms;
                }
                if (survivors == 1) {
                    t.soloEscapes++;
                } else if (escaped == survivors) {
                    t.fullTeamEscapes++;
                }
            }
        }
    }

    private Totals totals(PlayerResult p) {
        return this.byPlayer.computeIfAbsent(p.id(), k -> new Totals());
    }
}
