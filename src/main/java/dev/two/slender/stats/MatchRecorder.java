package dev.two.slender.stats;

import dev.two.slender.game.Game;
import dev.two.slender.game.GameObserver;
import dev.two.slender.game.LeaveReason;
import dev.two.slender.game.Participant;
import dev.two.slender.game.Role;
import dev.two.slender.game.SurvivorState;
import dev.two.slender.night.NightStory;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Player;

/**
 * Apunta cada partida en el diario: abre un {@link MatchTracker} al empezar (con un id nuevo), le va diciendo lo que pasa
 * y, al acabar, escribe el {@link MatchRecord}. Nada de lo que falle aquí toca la partida.
 */
public final class MatchRecorder implements GameObserver {
    private final MatchJournal journal;
    private final Logger log;
    private final BooleanSupplier enabled;
    private final Consumer<MatchRecord> onCommitted;
    /** Alguien acaba de cruzar la salida (para su efecto de escape); puede ser null. */
    private final Consumer<UUID> onEscaped;
    private final Map<Game, MatchTracker> open = new IdentityHashMap<>();

    public MatchRecorder(MatchJournal journal, Logger log, BooleanSupplier enabled, Consumer<MatchRecord> onCommitted,
            Consumer<UUID> onEscaped) {
        this.journal = journal;
        this.log = log;
        this.enabled = enabled;
        this.onCommitted = onCommitted;
        this.onEscaped = onEscaped;
    }

    @Override
    public void onStart(Game g) {
        guard("empezar", () -> {
            this.open.remove(g);
            if (!this.enabled.getAsBoolean() || !this.journal.ready() || g.mode() == null) {
                return;
            }
            boolean night = g.hooks() != null;
            MatchTracker t = new MatchTracker(UUID.randomUUID().toString(),
                    night ? MatchRecord.NIGHT_PHASE : MatchRecord.CLASSIC, g.map().id(), g.mode().id(),
                    System.currentTimeMillis(), g.tick(), g.adminForced(),
                    night ? NightStory.phaseOf(g.map().id()) : 0);
            for (Participant p : g.roster()) {
                if (p.role == Role.SLENDER) {
                    t.add(p.id, p.name, PlayerResult.SLENDER);
                } else if (p.state != null && p.state.alive) {
                    t.add(p.id, p.name, PlayerResult.SURVIVOR); // los perdidos de la noche (espectadores) no juegan
                }
            }
            this.open.put(g, t);
        });
    }

    @Override
    public void onEscape(Game g, UUID id) {
        guard("escape", () -> {
            MatchTracker t = this.open.get(g);
            if (t != null) {
                t.escaped(id, g.tick());
            }
            if (this.onEscaped != null) {
                this.onEscaped.accept(id);
            }
        });
    }

    @Override
    public void onDeath(Game g, UUID id) {
        guard("muerte", () -> {
            MatchTracker t = this.open.get(g);
            if (t != null) {
                t.died(id, g.tick());
            }
        });
    }

    @Override
    public void onLeave(Game g, Participant p, LeaveReason why) {
        guard("salida", () -> {
            MatchTracker t = this.open.get(g);
            if (t != null) {
                t.left(p.id, g.tick(), p.state == null ? 0 : p.state.pages);
            }
        });
    }

    @Override
    public void onEnd(Game g, Game.Winner winner, boolean stopped) {
        guard("final", () -> close(g, winner.name(), stopped));
    }

    @Override
    public void onReset(Game g) {
        // Sigue abierta: nadie llegó al final (se fueron todos). Queda apuntada como anulada.
        guard("limpieza", () -> close(g, Game.Winner.NOBODY.name(), true));
    }

    private void close(Game g, String winner, boolean aborted) {
        MatchTracker t = this.open.remove(g);
        if (t == null) {
            return;
        }
        this.journal.append(t.finish(g.tick(), System.currentTimeMillis(), winner, aborted, g.totalPages(),
                g.pagesCollected(), id -> {
                    SurvivorState s = g.stateOf(id);
                    return s == null ? null : new MatchTracker.Final(s.pages, s.alive, s.escaped);
                }), this.onCommitted);
    }

    /** Una noche superada (ganada su última fase): una línea aparte para los que estaban al acabar. */
    public void nightWon(List<Player> online, NightStory story) {
        guard("noche", () -> {
            if (!this.enabled.getAsBoolean() || !this.journal.ready() || online.isEmpty()) {
                return;
            }
            long now = System.currentTimeMillis();
            List<PlayerResult> players = new ArrayList<>();
            for (Player p : online) {
                players.add(new PlayerResult(p.getUniqueId(), p.getName(), PlayerResult.SURVIVOR, PlayerResult.ALIVE, 0, 0, -1));
            }
            this.journal.append(new MatchRecord(0, UUID.randomUUID().toString(), MatchRecord.NIGHT_WON, story.id(), "coop",
                    now, now, 0, "SURVIVORS", false, false, players.size(), 0, 0, story.phases(), players), this.onCommitted);
        });
    }

    private void guard(String what, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            this.log.log(Level.WARNING, "Diario de partidas (" + what + "): " + e, e);
        }
    }
}
