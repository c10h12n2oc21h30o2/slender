package dev.two.slender.stats;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Lo que se va apuntando de una partida mientras se juega, para cerrar su {@link MatchRecord} al acabar: quién empezó y
 * de qué, cuándo escapó o murió cada uno y quién se fue antes del final. Puro.
 */
public final class MatchTracker {
    /** El estado de un superviviente al acabar la partida. */
    public record Final(int pages, boolean alive, boolean escaped) {
    }

    private static final class Entry {
        final String name;
        final String role;
        boolean left;
        int pagesAtLeave;
        long leaveTick = -1;
        long escapeTick = -1;
        long deathTick = -1;

        Entry(String name, String role) {
            this.name = name;
            this.role = role;
        }
    }

    private final String matchId;
    private final String kind;
    private final String map;
    private final String mode;
    private final long startedAtMs;
    private final long startTick;
    private final boolean forced;
    private final int nightPhase;
    private final Map<UUID, Entry> roster = new LinkedHashMap<>();

    public MatchTracker(String matchId, String kind, String map, String mode, long startedAtMs, long startTick,
            boolean forced, int nightPhase) {
        this.matchId = matchId;
        this.kind = kind;
        this.map = map;
        this.mode = mode;
        this.startedAtMs = startedAtMs;
        this.startTick = startTick;
        this.forced = forced;
        this.nightPhase = nightPhase;
    }

    public String matchId() {
        return this.matchId;
    }

    public void add(UUID id, String name, String role) {
        this.roster.putIfAbsent(id, new Entry(name, role));
    }

    public void escaped(UUID id, long tick) {
        Entry e = this.roster.get(id);
        if (e != null && !e.left) {
            e.escapeTick = tick;
        }
    }

    /** Vale la última muerte: si el caldero lo devolvió y vuelve a caer, cuenta la segunda. */
    public void died(UUID id, long tick) {
        Entry e = this.roster.get(id);
        if (e != null && !e.left) {
            e.deathTick = tick;
        }
    }

    public void left(UUID id, long tick, int pages) {
        Entry e = this.roster.get(id);
        if (e != null && !e.left) {
            e.left = true;
            e.leaveTick = tick;
            e.pagesAtLeave = Math.max(0, pages);
        }
    }

    /** Cierra la partida. {@code finals} da el estado de cada superviviente que sigue en ella ({@code null} = ya no está). */
    public MatchRecord finish(long endTick, long endedAtMs, String winner, boolean aborted, int totalPages,
            int pagesCollected, Function<UUID, Final> finals) {
        List<PlayerResult> out = new ArrayList<>();
        for (Map.Entry<UUID, Entry> en : this.roster.entrySet()) {
            UUID id = en.getKey();
            Entry e = en.getValue();
            if (PlayerResult.SLENDER.equals(e.role)) {
                out.add(new PlayerResult(id, e.name, e.role, e.left ? PlayerResult.LEFT : PlayerResult.HUNTER, 0,
                        span(e.left ? e.leaveTick : endTick), -1));
                continue;
            }
            Final f = e.left ? null : finals.apply(id);
            if (e.left || f == null) {
                out.add(new PlayerResult(id, e.name, e.role, PlayerResult.LEFT, e.pagesAtLeave,
                        span(e.left ? e.leaveTick : endTick), -1));
            } else if (f.escaped()) {
                long at = span(e.escapeTick >= 0 ? e.escapeTick : endTick);
                out.add(new PlayerResult(id, e.name, e.role, PlayerResult.ESCAPED, f.pages(), at, at));
            } else if (!f.alive()) {
                out.add(new PlayerResult(id, e.name, e.role, PlayerResult.DEAD, f.pages(),
                        span(e.deathTick >= 0 ? e.deathTick : endTick), -1));
            } else {
                out.add(new PlayerResult(id, e.name, e.role, PlayerResult.ALIVE, f.pages(), span(endTick), -1));
            }
        }
        return new MatchRecord(0, this.matchId, this.kind, this.map, this.mode, this.startedAtMs,
                Math.max(this.startedAtMs, endedAtMs), span(endTick), winner, aborted, this.forced, this.roster.size(),
                Math.max(0, totalPages), Math.max(0, pagesCollected), this.nightPhase, out);
    }

    private long span(long tick) {
        return Math.max(0, tick - this.startTick);
    }
}
