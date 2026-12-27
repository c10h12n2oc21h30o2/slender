package dev.two.slender.stats;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StatsBookTest {
    static final UUID A = UUID.fromString("a0000000-0000-4000-8000-000000000001");
    static final UUID B = UUID.fromString("b0000000-0000-4000-8000-000000000002");
    static final UUID S = UUID.fromString("c0000000-0000-4000-8000-000000000003");

    static PlayerResult surv(UUID id, String result, int pages, long alive) {
        return new PlayerResult(id, "p", PlayerResult.SURVIVOR, result, pages, alive,
                PlayerResult.ESCAPED.equals(result) ? alive : -1);
    }

    static MatchRecord match(String kind, String map, String mode, String winner, boolean aborted, PlayerResult... ps) {
        return new MatchRecord(1, UUID.randomUUID().toString(), kind, map, mode, 1000, 2000, 6000, winner, aborted, false,
                ps.length, 8, 8, 0, List.of(ps));
    }

    @Test
    void escapeCountsMapBestTimeAndTeamWin() {
        StatsBook b = new StatsBook();
        b.apply(match("classic", "bosque", "coop", "SURVIVORS", false, surv(A, PlayerResult.ESCAPED, 5, 6000),
                surv(B, PlayerResult.DEAD, 3, 2000)));
        StatsBook.Totals a = b.of(A);
        assertEquals(1, a.matchesPlayed);
        assertEquals(1, a.escapes);
        assertEquals(5, a.pagesCollected);
        assertEquals(1, a.teamWins);
        assertEquals(300_000, a.bestEscapeMillis);
        assertEquals(300_000, a.playtimeMillis);
        assertEquals(1L, a.mapEscapes.get("bosque"));
        assertEquals(0, a.soloEscapes, "no iba solo");
        assertEquals(0, a.fullTeamEscapes, "el otro murió");
        StatsBook.Totals dead = b.of(B);
        assertEquals(1, dead.deaths);
        assertEquals(1, dead.teamWins, "su equipo ganó aunque él cayera");
        assertEquals(0, dead.escapes);
    }

    @Test
    void bestEscapeOnlyImproves() {
        StatsBook b = new StatsBook();
        b.apply(match("classic", "bosque", "coop", "SURVIVORS", false, surv(A, PlayerResult.ESCAPED, 8, 9000)));
        b.apply(match("classic", "maizal", "coop", "SURVIVORS", false, surv(A, PlayerResult.ESCAPED, 8, 4000)));
        b.apply(match("classic", "maizal", "coop", "SURVIVORS", false, surv(A, PlayerResult.ESCAPED, 8, 7000)));
        assertEquals(200_000, b.of(A).bestEscapeMillis);
        assertEquals(3, b.of(A).soloEscapes);
        assertEquals(2L, b.of(A).mapEscapes.get("maizal"));
    }

    @Test
    void fullTeamEscapeNeedsEveryoneOut() {
        StatsBook b = new StatsBook();
        b.apply(match("classic", "instituto", "coop", "SURVIVORS", false, surv(A, PlayerResult.ESCAPED, 4, 5000),
                surv(B, PlayerResult.ESCAPED, 4, 5500)));
        assertEquals(1, b.of(A).fullTeamEscapes);
        assertEquals(1, b.of(B).fullTeamEscapes);
    }

    @Test
    void abortedMatchCountsForNothing() {
        StatsBook b = new StatsBook();
        b.apply(match("classic", "bosque", "coop", "NOBODY", true, surv(A, PlayerResult.ESCAPED, 8, 100)));
        assertNull(b.of(A));
    }

    @Test
    void leavingEarlyIsAbandonNotPlayed() {
        StatsBook b = new StatsBook();
        b.apply(match("classic", "bosque", "coop", "SURVIVORS", false, surv(A, PlayerResult.LEFT, 6, 3000),
                surv(B, PlayerResult.ESCAPED, 2, 6000)));
        assertEquals(1, b.of(A).matchesAbandoned);
        assertEquals(0, b.of(A).matchesPlayed);
        assertEquals(0, b.of(A).pagesCollected, "lo de una partida abandonada no suma");
        assertEquals(0, b.of(A).teamWins);
    }

    @Test
    void slenderPlayerGetsKillsAndWin() {
        StatsBook b = new StatsBook();
        b.apply(match("classic", "sanatorio", "asim", "SLENDER", false,
                new PlayerResult(S, "s", PlayerResult.SLENDER, PlayerResult.HUNTER, 0, 6000, -1),
                surv(A, PlayerResult.DEAD, 1, 1000), surv(B, PlayerResult.DEAD, 0, 2000)));
        StatsBook.Totals s = b.of(S);
        assertEquals(1, s.slenderMatches);
        assertEquals(1, s.slenderWins);
        assertEquals(2, s.slenderKills);
        assertEquals(1, s.asimMatches);
        assertEquals(0, s.survivorMatches);
        assertEquals(0, b.of(A).teamWins);
    }

    @Test
    void nightPhaseAndNightWonAreSeparate() {
        StatsBook b = new StatsBook();
        b.apply(match("night_phase", "hw_terrenos", "coop", "SURVIVORS", false, surv(A, PlayerResult.ESCAPED, 3, 4000)));
        b.apply(match("night_phase", "hw_comedor", "coop", "NOBODY", false, surv(A, PlayerResult.DEAD, 1, 4000)));
        b.apply(match("night_won", "hogwarts", "coop", "SURVIVORS", false, surv(A, PlayerResult.ALIVE, 0, 0)));
        assertEquals(1, b.of(A).nightPhasesWon);
        assertEquals(1, b.of(A).nightsCompleted);
        assertEquals(2, b.of(A).matchesPlayed, "la línea de noche completada no es una partida");
    }
}
