package dev.two.slender.stats;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MatchTrackerTest {
    static final UUID A = UUID.fromString("a0000000-0000-4000-8000-000000000001");
    static final UUID B = UUID.fromString("b0000000-0000-4000-8000-000000000002");
    static final UUID C = UUID.fromString("c0000000-0000-4000-8000-000000000003");
    static final UUID S = UUID.fromString("d0000000-0000-4000-8000-000000000004");

    private static PlayerResult of(MatchRecord r, UUID id) {
        return r.players().stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void buildsResultsFromWhatHappened() {
        MatchTracker t = new MatchTracker("m-1", MatchRecord.CLASSIC, "bosque", "asim", 50_000, 100, false, 0);
        t.add(A, "Ana", PlayerResult.SURVIVOR);
        t.add(B, "Beto", PlayerResult.SURVIVOR);
        t.add(C, "Caro", PlayerResult.SURVIVOR);
        t.add(S, "Saúl", PlayerResult.SLENDER);
        t.died(B, 700);
        t.left(C, 900, 2);
        t.escaped(A, 1300);
        var finals = Map.of(A, new MatchTracker.Final(5, true, true), B, new MatchTracker.Final(1, false, false));
        MatchRecord r = t.finish(1500, 120_000, "SURVIVORS", false, 8, 8, finals::get);
        assertEquals(4, r.startPlayers());
        assertEquals(1400, r.durationTicks());
        assertEquals(PlayerResult.ESCAPED, of(r, A).result());
        assertEquals(1200, of(r, A).escapeTicks());
        assertEquals(5, of(r, A).pages());
        assertEquals(PlayerResult.DEAD, of(r, B).result());
        assertEquals(600, of(r, B).aliveTicks());
        assertEquals(PlayerResult.LEFT, of(r, C).result());
        assertEquals(2, of(r, C).pages());
        assertEquals(800, of(r, C).aliveTicks());
        assertEquals(PlayerResult.HUNTER, of(r, S).result());
        assertEquals(1400, of(r, S).aliveTicks());
    }

    @Test
    void revivedThenAliveAtEndIsNotDead() {
        MatchTracker t = new MatchTracker("m-2", MatchRecord.NIGHT_PHASE, "hw_patio", "coop", 1, 0, false, 5);
        t.add(A, "Ana", PlayerResult.SURVIVOR);
        t.died(A, 100); // el caldero lo devuelve después
        MatchRecord r = t.finish(900, 2, "NOBODY", false, 6, 2, id -> new MatchTracker.Final(2, true, false));
        assertEquals(PlayerResult.ALIVE, of(r, A).result());
        assertEquals(900, of(r, A).aliveTicks());
        assertEquals(5, r.nightPhase());
    }

    @Test
    void whoIsGoneAtTheEndCountsAsLeftAndEventsAfterLeavingAreIgnored() {
        MatchTracker t = new MatchTracker("m-3", MatchRecord.CLASSIC, "maizal", "coop", 1, 0, true, 0);
        t.add(A, "Ana", PlayerResult.SURVIVOR);
        t.add(B, "Beto", PlayerResult.SURVIVOR);
        t.left(A, 50, 1);
        t.escaped(A, 60);
        MatchRecord r = t.finish(200, 5, "NOBODY", true, 8, 1, id -> null);
        assertEquals(PlayerResult.LEFT, of(r, A).result());
        assertEquals(-1, of(r, A).escapeTicks());
        assertEquals(PlayerResult.LEFT, of(r, B).result(), "sin estado al acabar: ya no estaba");
        assertTrue(r.aborted());
        assertTrue(r.forcedStart());
    }
}
