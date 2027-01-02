package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.JoinRules;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.MapValidator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class GameManager {
    private final Plugin plugin;
    private final SlenderConfig cfg;
    private final Msg msg;
    private final Voices voices;
    private final Items items;
    private final HubAccess hub;
    private final Map<String, ArenaMap> maps;
    private final Supplier<World> world;
    private final Map<String, Game> games = new HashMap<>();
    private final Map<UUID, Game> byPlayer = new HashMap<>();
    /** Integración: quien mira cada partida (el diario); null = nadie. */
    private GameObserver observer;

    public GameManager(Plugin plugin, SlenderConfig cfg, Msg msg, Voices voices, Items items, HubAccess hub, Map<String, ArenaMap> maps, Supplier<World> world) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.msg = msg;
        this.voices = voices;
        this.items = items;
        this.hub = hub;
        this.maps = maps;
        this.world = world;
    }

    public void observer(GameObserver o) {
        this.observer = o;
        for (Game g : this.games.values()) {
            g.observer(o);
        }
    }

    public Optional<Game> gameOf(UUID id) {
        return Optional.ofNullable(this.byPlayer.get(id));
    }

    public Optional<Game> game(String id) {
        return Optional.ofNullable(this.games.get(id));
    }

    public String modeName(String id) {
        return this.msg.raw("asim".equals(id) ? "mode-asim" : "mode-coop");
    }

    public void join(Player to, String id, String usual) {
        UUID id2 = to.getUniqueId();
        Game game = this.byPlayer.get(id2);
        if (game == null || !game.map().id().equals(id) && game.acceptingPlayers()) {
            ArenaMap map = this.maps.get(id);
            World world = this.world.get();
            if (map != null && world != null) {
                if (this.underConstruction(id)) {
                    this.msg.send(to, "map-building", "map", map.displayName());
                } else if (!MapValidator.playable(map, this.cfg.pages)) {
                    this.msg.send(to, "map-incomplete", "map", map.displayName(), "id", id);
                } else {
                    Game gameFor = this.gameFor(id, map, world);
                    String asked = gameFor.size() != 0 && gameFor.mode() != null ? gameFor.mode().id() : null;
                    String resolveMode = JoinRules.resolveMode(asked, usual);
                    switch (JoinRules.check(asked, usual, gameFor.acceptingPlayers(), gameFor.size(), this.cfg.maxPlayers(resolveMode))) {
                        case RUNNING:
                            this.msg.send(to, "game-running", "map", map.displayName());
                            return;
                        case FULL:
                            this.msg.send(to, "game-full", "map", map.displayName());
                            return;
                        case OK_MODE_FORCED:
                            this.msg.send(to, "mode-forced", "mode", this.modeName(resolveMode));
                        case OK:
                        default:
                            if (game != null) {
                                game.leave(id2, LeaveReason.COMMAND);
                            }

                            this.byPlayer.put(id2, gameFor);
                            gameFor.join(to, Mode.of(resolveMode));
                            this.msg.send(to, "joined", "map", map.displayName(), "mode", this.modeName(resolveMode));
                    }
                }
            } else {
                this.msg.send(to, "map-not-built", "map", id);
            }
        } else {
            this.msg.send(to, "already-in-game");
        }
    }

    private boolean underConstruction(String id) {
        return this.plugin instanceof dev.two.slender.SlenderPlugin sp && sp.builds().isBuilding(id);
    }

    private Game gameFor(String id, ArenaMap map, World world) {
        return this.games.computeIfAbsent(id, k -> {
            // una fase de la noche habla con los textos de su historia
            Msg texts = dev.two.slender.night.NightStory.ofSection(id).map(s -> this.msg.under(s.texts())).orElse(this.msg);
            Game g = new Game(this.plugin, this.cfg, texts, this.voices, this.items, this.hub, map, world, this.byPlayer::remove);
            // Terrenos: la corriente del lago (1.10.1)
            if (this.plugin instanceof dev.two.slender.SlenderPlugin sp) {
                dev.two.slender.map.MapBuilder built = sp.builds().builder(id).orElse(null);
                if (built instanceof dev.two.slender.map.builders.hogwarts.HogwartsBuilder hb) {
                    hb.lake().ifPresent(g::lake);
                }
                g.flooded(built instanceof dev.two.slender.map.PhaseMap phase && phase.flooded());
            }
            g.observer(this.observer);
            return g;
        });
    }

    /**
     * Arranca una fase de LA NOCHE ENTERA en ese mapa con esos jugadores (COOP, sin cuenta atrás). Devuelve la clave del
     * motivo si no puede: "map-not-built" o "busy" (hay una partida suelta en ese mapa, o lo están construyendo).
     */
    public Optional<String> startPhase(String mapId, List<Player> players, PhaseHooks hooks) {
        ArenaMap map = this.maps.get(mapId);
        World w = this.world.get();
        if (map == null || w == null) {
            return Optional.of("map-not-built");
        }
        if (this.underConstruction(mapId)) {
            return Optional.of("busy");
        }
        Game g = this.gameFor(mapId, map, w);
        if (!g.acceptingPlayers() || g.size() != 0) {
            return Optional.of("busy");
        }
        g.hooks(hooks);
        for (Player p : players) {
            Game other = this.byPlayer.get(p.getUniqueId());
            if (other != null) {
                other.leave(p.getUniqueId(), LeaveReason.COMMAND);
            }
            this.byPlayer.put(p.getUniqueId(), g);
            g.join(p, Mode.COOP);
        }
        if (g.acceptingPlayers()) {
            g.forceStart();
        }
        return Optional.empty();
    }

    public void leave(Player to) {
        Game game = this.byPlayer.get(to.getUniqueId());
        if (game == null) {
            this.msg.send(to, "not-in-game");
        } else {
            game.leave(to.getUniqueId(), LeaveReason.COMMAND);
            this.msg.send(to, "left");
        }
    }

    public void quit(Player p) {
        Game game = this.byPlayer.get(p.getUniqueId());
        if (game != null) {
            game.leave(p.getUniqueId(), LeaveReason.QUIT);
        }

    }

    public void worldChanged(Player p) {
        Game game = this.byPlayer.get(p.getUniqueId());
        if (game != null) {
            game.leave(p.getUniqueId(), LeaveReason.WORLD_CHANGE);
        }

    }

    public void stop(String id) {
        Game game = this.games.get(id);
        if (game != null) {
            game.stop();
        }

    }

    public void drop(String id) {
        Game game = this.games.remove(id);
        if (game != null) {
            game.stop();
        }

    }

    public void shutdown() {
        for (Game game : new ArrayList<>(this.games.values())) {
            game.stop();
        }

        this.games.clear();
        this.byPlayer.clear();
    }
}
