package dev.two.slender.stats;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Una partida terminada, tal como queda en el diario. {@code seq} es su puesto en el diario (0 = aún sin apuntar) y
 * {@code matchId}, un UUID creado al empezar: no cambia nunca y es lo que usa TwoEconomy para no pagar dos veces. Puro.
 *
 * @param kind        {@link #CLASSIC}, {@link #NIGHT_PHASE} (una fase de LA NOCHE ENTERA) o {@link #NIGHT_WON}
 * @param aborted     no llegó a su final (la pararon, se fueron todos, recarga): no cuenta para nada
 * @param forcedStart la arrancó un admin con /slender start
 */
public record MatchRecord(long seq, String matchId, String kind, String map, String mode, long startedAtMs, long endedAtMs,
        long durationTicks, String winner, boolean aborted, boolean forcedStart, int startPlayers, int totalPages,
        int pagesCollected, int nightPhase, List<PlayerResult> players) {
    public static final String CLASSIC = "classic";
    public static final String NIGHT_PHASE = "night_phase";
    public static final String NIGHT_WON = "night_won";
    private static final Set<String> KINDS = Set.of(CLASSIC, NIGHT_PHASE, NIGHT_WON);
    private static final Set<String> WINNERS = Set.of("SURVIVORS", "SLENDER", "NOBODY");
    private static final Set<String> MODES = Set.of("coop", "asim");

    public MatchRecord {
        Objects.requireNonNull(matchId, "matchId");
        Objects.requireNonNull(map, "map");
        players = List.copyOf(players);
        if (!KINDS.contains(kind) || !WINNERS.contains(winner) || !MODES.contains(mode)) {
            throw new IllegalArgumentException("Partida no válida: " + kind + "/" + winner + "/" + mode);
        }
        if (seq < 0 || matchId.isBlank() || map.isBlank() || startedAtMs <= 0 || endedAtMs < startedAtMs || durationTicks < 0
                || startPlayers < 0 || totalPages < 0 || pagesCollected < 0 || nightPhase < 0) {
            throw new IllegalArgumentException("Datos de partida no válidos: " + matchId);
        }
    }

    public MatchRecord withSeq(long newSeq) {
        return new MatchRecord(newSeq, this.matchId, this.kind, this.map, this.mode, this.startedAtMs, this.endedAtMs,
                this.durationTicks, this.winner, this.aborted, this.forcedStart, this.startPlayers, this.totalPages,
                this.pagesCollected, this.nightPhase, this.players);
    }

    public boolean survivorsWon() {
        return "SURVIVORS".equals(this.winner);
    }
}
