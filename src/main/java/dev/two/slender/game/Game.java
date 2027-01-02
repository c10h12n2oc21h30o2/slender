package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.BatteryCount;
import dev.two.slender.logic.ChunkArea;
import dev.two.slender.logic.DirectorMath;
import dev.two.slender.logic.SoloRules;
import dev.two.slender.logic.EscapeLedger;
import dev.two.slender.logic.EscapeTime;
import dev.two.slender.logic.FreshChunks;
import dev.two.slender.logic.WayOut;
import dev.two.slender.logic.Mood;
import dev.two.slender.logic.Tones;
import dev.two.slender.logic.PageSelector;
import dev.two.slender.logic.Rescue;
import dev.two.slender.logic.TimeRules;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapLight;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.SpotRules;
import dev.two.slender.player.SnapshotStore;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.scoreboard.Team.Option;
import org.bukkit.scoreboard.Team.OptionStatus;

public final class Game {
    private final Plugin plugin;
    private final SlenderConfig cfg;
    private final Msg msg;
    private final Items items;
    private final HubAccess hub;
    private final ArenaMap map;
    private final World world;
    private final Consumer<UUID> onRemove;
    private final Map<UUID, Participant> participants = new LinkedHashMap<>();
    private final Random random = new Random();
    /** Frases de las páginas de esta partida, sin repetir (se baraja al empezar). */
    private PhraseDeck phrases;
    private final SightService sight;
    private final Flashlights flashlights;
    private final SurvivorEffects effects;
    private final Voices voices;
    private final Atmosphere atmosphere;
    private final Hud hud = new Hud();
    private final PageManager pages;
    private final BatteryManager batteries;
    private final List<Entity> corpses = new ArrayList<>();
    private final EscapeLedger escapes = new EscapeLedger();
    private final MapAmbience ambience;
    private final SnowScreen snow;
    private final DeathScene deaths;
    /** De qué se ha muerto en esta partida, para la línea del registro. */
    private final Map<String, Integer> causes = new java.util.TreeMap<>();
    private GameState state;
    private Mode mode;
    private BukkitTask loop;
    private long tick;
    private long startTick;
    private long lastPageTick;
    private int countdown;
    private int timeLeft;
    private int escapeLeft;
    private int escapeTotal;
    private int endLeft;
    private int pagesCollected;
    private int totalPages;
    private SlenderBody body;
    private ScareScheduler scares;
    private Director director;
    private SlenderPlayerController slenderCtl;
    private Team team;
    /** LA NOCHE ENTERA: reglas de la fase; null en una partida normal. */
    private PhaseHooks hooks;
    /** Terrenos: zona del lago y orilla; fuera, la corriente devuelve a los jugadores (null en el resto). */
    private dev.two.slender.map.LakeBounds lake;
    private boolean flooded;
    private final LakeCurrent lakeCurrent = new LakeCurrent(4, 6, 3);
    /** Último sitio seguro de cada jugador (1.12): al salirse o caer, de vuelta allí. */
    private final SafeSpots safe = new SafeSpots();
    /** A quien se queda donde no hay salida lo sacan de ahí (1.19), en los mapas cuyo camino se entiende entero. */
    private final Rescue rescue;
    private boolean rescues;
    /** Desde cuántos bloques se le oye andar. */
    private static final double HEARD = 16;
    /** El ambiente del mapa (1.19): la hora, el fondo sonoro, las lámparas y las puertas. */
    private final Sky sky;
    private final SoundBed bed;
    private final MapLamps lamps;
    private final FreshChunks fresh = new FreshChunks();
    private final MapDoors doors;
    /** Pista de la página perdida (1.12); null fuera de partida. */
    private PageWhisper whisper;
    /** Lo que tarda la voz en empezar a leer la página, tras el golpe de cogerla; y él, en hablar después (ticks). */
    private static final long READS = 12;
    private static final long BREATHES = 10;
    /** Distancia al límite de la zona a la que se empieza a ver el muro de niebla. */
    private static final double MIST_RADIUS = 5.0;
    /** Pista de la salida durante la huida (null fuera de ella o si está quitada en el config). */
    private EscapeBeacon beacon;
    /** Cuánto se ha alargado el reloj por ser pocos (1.17): el enfado de Slender se alarga igual. */
    private double clock = 1.0;
    /** El centro de la salida y las alturas de su columna de chispas: una vez por huida, no cada medio segundo. */
    private double[] beaconCenter;
    private List<Double> beaconColumn;
    /** El camino andando a la salida (1.16): se calcula al empezar la noche; null hasta que está. */
    private WayOut wayOut;
    private BukkitTask wayOutTask;
    private int wayOutRun;
    /** Para el Mapa del Merodeador: por dónde se va a las páginas que quedaban cuando se preguntó. */
    private java.util.Optional<WayOut.Approach> wayToPages = java.util.Optional.empty();
    private Set<PageSpot> pagesAsked = Set.of();
    /** Durante stop(): la fase de la noche que acabe ahora no cuenta. */
    private boolean stopping;
    /** Integración (diario y estadísticas): mira la partida sin cambiar sus reglas; null = nadie mira. */
    private GameObserver observer;
    /** La arrancó un admin con /slender start (queda apuntado en el diario). */
    private boolean adminForced;

    public Game(Plugin plugin, SlenderConfig cfg, Msg msg, Voices voices, Items items, HubAccess hub, ArenaMap map, World world, Consumer<UUID> onRemove) {
        this.state = GameState.WAITING;
        this.plugin = plugin;
        this.cfg = cfg;
        this.msg = msg;
        this.items = items;
        this.hub = hub;
        this.map = map;
        this.world = world;
        this.onRemove = onRemove;
        this.sight = new SightService(cfg);
        this.flashlights = new Flashlights(cfg);
        this.voices = voices;
        this.atmosphere = new Atmosphere(voices);
        this.effects = new SurvivorEffects(msg, voices);
        this.pages = new PageManager(plugin, items);
        this.batteries = new BatteryManager(items);
        this.flashlights.reserve(() -> this.scares == null ? this.pages.framePositions() : this.scares.reserved());
        this.ambience = new MapAmbience(plugin, world, map.ambience());
        this.snow = new SnowScreen(plugin, cfg, voices);
        this.rescue = new Rescue(cfg.rescueSeconds);
        this.sky = new Sky(cfg.dusk);
        this.bed = new SoundBed(Mood.of(map.id()), cfg.soundBed);
        this.lamps = new MapLamps(world, map.ambience().lights().stream().map(MapLight::pos).toList());
        this.doors = new MapDoors(world, this.random);
        this.deaths = new DeathScene(plugin, cfg, this.hud, this.snow, voices, this.pages::framePositions);
    }

    public ArenaMap map() {
        return this.map;
    }

    /** Pone las reglas de una fase de la noche (solo antes de empezar). */
    public void hooks(PhaseHooks h) {
        if (this.acceptingPlayers()) {
            this.hooks = h;
        }
    }

    public PhaseHooks hooks() {
        return this.hooks;
    }

    public void observer(GameObserver o) {
        this.observer = o;
    }

    /** Los participantes de ahora mismo (copia). */
    public List<Participant> roster() {
        return List.copyOf(this.participants.values());
    }

    public int pagesCollected() {
        return this.pagesCollected;
    }

    public int totalPages() {
        return this.totalPages;
    }

    public boolean adminForced() {
        return this.adminForced;
    }

    /** Como {@link #forceStart()}, pero deja apuntado que la arrancó un admin. */
    public boolean forceStartByAdmin() {
        this.adminForced = true;
        boolean started = this.forceStart();
        if (!started) {
            this.adminForced = false;
        }
        return started;
    }

    public World world() {
        return this.world;
    }

    public SlenderBody body() {
        return this.body;
    }

    public Director director() {
        return this.director;
    }

    public Flashlights flashlights() {
        return this.flashlights;
    }

    public SightService sight() {
        return this.sight;
    }

    public Msg msg() {
        return this.msg;
    }

    public Voices voices() {
        return this.voices;
    }

    public Random random() {
        return this.random;
    }

    public long tick() {
        return this.tick;
    }

    public ScareScheduler scares() {
        return this.scares;
    }

    public List<UUID> participantIds() {
        return List.copyOf(this.participants.keySet());
    }

    public GameState state() {
        return this.state;
    }

    public Mode mode() {
        return this.mode;
    }

    public int size() {
        return this.participants.size();
    }

    public boolean acceptingPlayers() {
        return this.state == GameState.WAITING || this.state == GameState.COUNTDOWN;
    }

    public boolean running() {
        return this.state == GameState.PLAYING || this.state == GameState.ESCAPE;
    }

    public List<Player> online() {
        ArrayList<Player> out = new ArrayList<>();
        for (UUID id : this.participants.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                out.add(p);
            }
        }

        return out;
    }

    public List<Player> aliveSurvivors() {
        ArrayList<Player> out = new ArrayList<>();
        for (Participant participant : this.participants.values()) {
            if (participant.role == Role.SURVIVOR && participant.state != null && participant.state.active()) {
                Player p = Bukkit.getPlayer(participant.id);
                if (p != null) {
                    out.add(p);
                }
            }
        }

        return out;
    }

    public SurvivorState stateOf(UUID id) {
        Participant participant = this.participants.get(id);
        return participant == null ? null : participant.state;
    }

    public boolean isAliveSurvivor(Player p) {
        Participant participant = this.participants.get(p.getUniqueId());
        return this.running() && participant != null && participant.role == Role.SURVIVOR && participant.state != null && participant.state.active();
    }

    public boolean isSlender(Player p) {
        return this.running() && this.slenderCtl != null && this.slenderCtl.isSlender(p.getUniqueId());
    }

    public void join(Player p, Mode mode) {
        if (this.participants.isEmpty()) {
            this.mode = mode;
        }

        this.participants.put(p.getUniqueId(), new Participant(p.getUniqueId(), p.getName()));
        this.hud.show(p);
        this.teamAdd(p);
        this.broadcast("player-joined", "player", p.getName(), "count", String.valueOf(this.size()), "max", String.valueOf(this.cfg.maxPlayers(this.mode.id())));
        this.ensureLoop();
        this.checkCountdown();
    }

    public void leave(UUID id, LeaveReason why) {
        boolean inMatch = this.state == GameState.PLAYING || this.state == GameState.ESCAPE || this.state == GameState.ENDING;
        Participant participant = this.participants.remove(id);
        if (participant != null && this.observer != null && why != LeaveReason.RESET && this.running()) {
            this.observer.onLeave(this, participant, why);
        }
        if (participant != null && this.hooks != null && why != LeaveReason.RESET && this.running() && participant.state != null && participant.state.in()) {
            Player leaving = Bukkit.getPlayer(id);
            participant.state.alive = false;
            this.hooks.onLeave(this, id, leaving == null ? null : leaving.getLocation());
        }
        if (participant != null) {
            this.deaths.stop(id);
            if (this.scares != null) {
                this.scares.forget(id);
            }
            this.onRemove.accept(id);
            Player p = Bukkit.getPlayer(id);
            List<Player> online = this.online();
            this.flashlights.clear(id, online, this.world);
            if (this.slenderCtl != null && this.slenderCtl.isSlender(id)) {
                this.slenderCtl.cleanup(p, online);
            } else if (this.slenderCtl != null && p != null) {
                this.slenderCtl.revealTo(p);
            }

            if (p != null) {
                this.atmosphere.forget(p);
                this.bed.stop(p);
                this.sky.leave(p);
                this.lamps.restore(p);
                this.fresh.forget(id);
                this.snow.clear(p);
                this.hud.hide(p);
                this.teamRemove(p);
                if (inMatch && (why == LeaveReason.COMMAND || why == LeaveReason.RESET)) {
                    SnapshotStore.resetForGame(p);
                    // en la noche, al acabar la fase los lleva NightManager a la sala (no a la estación)
                    if (!(why == LeaveReason.RESET && this.hooks != null)) {
                        this.hub.backToHub(p);
                    }
                }
            }

            if (why != LeaveReason.RESET) {
                this.broadcast("player-left", "player", participant.name, "count", String.valueOf(this.size()), "max", String.valueOf(this.cfg.maxPlayers(this.mode == null ? "coop" : this.mode.id())));
                if (this.acceptingPlayers()) {
                    this.checkCountdown();
                } else if (this.running()) {
                    if (participant.role == Role.SLENDER) {
                        this.broadcast("slender-left");
                        this.end(Game.Winner.SURVIVORS);
                    } else {
                        this.checkEnd();
                    }
                }

                if (this.participants.isEmpty() && this.state != GameState.ENDING) {
                    this.reset();
                }

            }
        }
    }

    private void ensureLoop() {
        if (this.loop == null) {
            this.loop = Bukkit.getScheduler().runTaskTimer(this.plugin, this::step, 2L, 2L);
        }

    }

    private void step() {
        this.tick += 2L;

        try {
            switch (this.state) {
                case WAITING:
                    if (this.tick % 20L == 0L && this.mode != null) {
                        this.hud.update(this.msg.get("bossbar-waiting", "count", String.valueOf(this.size()), "max", String.valueOf(this.cfg.maxPlayers(this.mode.id()))), 0.0F);
                    }
                    break;
                case COUNTDOWN:
                    if (this.tick % 20L == 0L) {
                        this.countdownSecond();
                    }
                    break;
                case PLAYING:
                case ESCAPE:
                    this.playStep();
                    break;
                case ENDING:
                    if (this.tick % 20L == 0L && (--this.endLeft <= 0 || this.participants.isEmpty())) {
                        this.reset();
                    }
            }
        } catch (RuntimeException e) {
            this.plugin.getLogger().log(Level.SEVERE, "Error en la partida " + this.map.id(), e);
        }

    }

    private void checkCountdown() {
        if (this.mode != null) {
            int size = this.size();
            int minPlayers = this.cfg.minPlayers(this.mode.id());
            int maxPlayers = this.cfg.maxPlayers(this.mode.id());
            if (this.state == GameState.WAITING && size >= minPlayers) {
                this.state = GameState.COUNTDOWN;
                this.countdown = size >= maxPlayers ? this.cfg.fullCountdownSeconds : this.cfg.countdownSeconds;
                this.broadcast("countdown", "seconds", String.valueOf(this.countdown));
            } else if (this.state == GameState.COUNTDOWN) {
                if (size < minPlayers) {
                    this.state = GameState.WAITING;
                    this.broadcast("countdown-cancelled");
                } else if (size >= maxPlayers) {
                    this.countdown = Math.min(this.countdown, this.cfg.fullCountdownSeconds);
                }
            }

        }
    }

    private void countdownSecond() {
        --this.countdown;
        this.hud.update(this.msg.get("bossbar-countdown", "seconds", String.valueOf(Math.max(0, this.countdown))), (float)Math.max(0, this.countdown) / (float)Math.max(1, this.cfg.countdownSeconds));
        if (this.countdown > 0 && this.countdown <= 5) {
            for (Player p : this.online()) {
                Hud.title(p, this.msg.parse("<dark_red>" + this.countdown + "</dark_red>"), 0, 20, 5);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, SoundCategory.MASTER, 1.0F, 0.6F);
            }
        }

        if (this.countdown <= 0) {
            this.start();
        }

    }

    public boolean forceStart() {
        if (this.acceptingPlayers() && !this.participants.isEmpty() && this.mode != null) {
            if (this.mode == Mode.ASIM && this.size() < 2) {
                return false;
            } else {
                this.start();
                return true;
            }
        } else {
            return false;
        }
    }

    private void start() {
        List<Player> online = this.online();
        if (online.isEmpty()) {
            this.reset();
        } else {
            this.state = GameState.PLAYING;
            this.escapes.clear();
            this.beacon = null;
            this.beaconColumn = null;
            this.holdChunks(true);
            this.findWayOut();
            this.startTick = this.tick;
            this.lastPageTick = this.tick;
            this.whisper = new PageWhisper(this.cfg.pageHintSeconds, this.tick);
            this.safe.clear();
            this.causes.clear();
            this.pagesCollected = 0;
            this.phrases = new PhraseDeck(this.map.ambience().phrasesOr(this.cfg.pagePhrases), this.random);
            int wantPages = this.hooks != null ? this.hooks.pages(this.map.pageSpots().size()) : this.cfg.pages;
            this.body = new SlenderBody(this.plugin, this.cfg, this.voices);
            this.scares = new ScareScheduler(this.plugin, this.cfg, this.msg, this.voices, this.sight, this.flashlights, this.pages, this::stateOf, this::freePageSpots,
                    () -> this.body, this::floorAround, Mood.of(this.map.id()), this.lamps, this.doors, () -> this.roster().stream().map(x -> x.name).toList());
            Collections.shuffle(online, this.random);
            Player p = this.mode == Mode.ASIM && online.size() >= 2 ? online.get(0) : null;
            // el tiempo, según los que buscan: cuantos menos, más; los que solo miran no cuentan (1.22)
            int seekers = (int) online.stream().filter(one -> one != p
                    && (this.hooks == null || !this.hooks.startsAsSpectator(one.getUniqueId()))).count();
            this.timeLeft = TimeRules.scaled(this.hooks != null ? this.hooks.timeSeconds(wantPages)
                    : this.cfg.timeLimit(this.mode.id()), seekers, this.cfg.timeByPlayers);
            this.clock = Math.max(0.1, TimeRules.factor(seekers, this.cfg.timeByPlayers));
            int i = 0;
            for (Player p2 : online) {
                Participant participant = this.participants.get(p2.getUniqueId());
                if (p2 == p) {
                    participant.role = Role.SLENDER;
                } else {
                    participant.role = Role.SURVIVOR;
                    participant.state = new SurvivorState(p2.getUniqueId(), this.cfg, this.hooks != null ? this.hooks.staticFactor() : 1.0);
                    p2.teleport(this.toLocation(this.map.spawns().get(i++ % this.map.spawns().size())));
                    p2.getInventory().clear();
                    p2.getInventory().setItem(0, this.items.make("flashlight"));
                    p2.getInventory().setHeldItemSlot(0);
                    this.flashlights.register(p2.getUniqueId());
                    this.darken(p2);
                    this.fog(p2);
                    p2.setLevel(0);
                    Hud.title(p2, this.msg.get(this.mode == Mode.COOP ? "start-coop" : "start-asim-survivor", "pages", String.valueOf(wantPages)), 10, 70, 20);
                    if (this.hooks != null && this.hooks.startsAsSpectator(p2.getUniqueId())) {
                        participant.state.alive = false;
                        this.flashlights.clear(p2.getUniqueId(), online, this.world);
                        p2.getInventory().clear();
                        p2.setGameMode(GameMode.SPECTATOR);
                    }
                }
            }

            this.pages.spawnAll(this.world, PageSelector.choose(this.map.pageSpots(), wantPages, this.random));
            this.totalPages = Math.max(1, this.pages.remaining());
            int wantBatteries = BatteryCount.of(this.cfg.batteriesPerGame, this.map.batterySpots().size(),
                    this.map.max().x() - this.map.min().x() + 1, this.map.max().z() - this.map.min().z() + 1);
            this.batteries.spawn(this.world, PageSelector.choose(this.map.batterySpots(), wantBatteries, this.random));
            if (p == null) {
                this.director = new Director(this.cfg, this.voices, this.sight, this.body, this.map, this::kill,
                        this::rules, () -> this.wayOut, this::passing);
            } else {
                this.slenderCtl = new SlenderPlayerController(this.plugin, this.cfg, this.msg, this.items, this.sight, this.body, this.flashlights, this.scares, this.map, this::kill);
                ArrayList out = new ArrayList<>(online);
                out.remove(p);
                p.getInventory().clear();
                this.slenderCtl.setup(p, this.farthestSpot(), out);
                Hud.title(p, this.msg.get("start-asim-slender"), 10, 70, 20);
            }

            this.loadFace();
            this.world.setTime(18000L);
            this.sky.start(this.online(), this.dusk());
            this.hud.mood(this.cfg.mist.haze(), false);
            if (this.hooks != null) {
                this.hooks.onStart(this);
            }
            if (this.observer != null) {
                this.observer.onStart(this);
            }
        }
    }

    /** Uno escondido bajo el suelo los primeros segundos: así los clientes ya tienen su cara cuando llega el primer susto. */
    private void loadFace() {
        SlenderBody hidden = new SlenderBody(this.plugin, this.cfg, this.voices);
        hidden.prepare(this.toLocation(this.map.spawns().get(0)), true);
        Bukkit.getScheduler().runTaskLater(this.plugin, hidden::remove, 200L);
    }

    private Location farthestSpot() {
        Location at = this.toLocation(this.map.spawns().get(0));
        Location at2 = at;
        double farthest = -1.0;
        for (PageSpot pageSpot : this.map.pageSpots()) {
            Location loc = new Location(this.world, pageSpot.pos().x() + 0.5, (double)pageSpot.pos().y(), pageSpot.pos().z() + 0.5);
            double distance = loc.distance(at);
            if (distance > farthest) {
                Location ground = SlenderBody.ground(loc, 2, 4);
                if (ground != null) {
                    farthest = distance;
                    at2 = ground;
                }
            }
        }

        return at2;
    }

    /** Cada dos ticks con la partida en marcha. */
    private void playStep() {
        List<Player> online = this.online();
        List<Player> alive = this.aliveSurvivors();
        boolean escaping = this.state == GameState.ESCAPE;
        double aggression = this.aggression();
        this.flashlights.tick(alive, online, this.tick, this.random, p -> this.msg.send(p, "battery-dead"));
        if (this.tick % 10 == 0) {
            this.ambience.lights(this.tick, this.random);
        }
        if (this.tick % MapLamps.EVERY_TICKS == 0) {
            this.surroundings(alive, online);
        }
        if (escaping && this.beacon != null) {
            this.beaconStep();
        }
        if (!escaping && this.whisper != null && this.whisper.due(this.tick, this.random)) {
            this.whisperStep();
        }
        boolean here = this.body != null && this.body.alive();
        boolean watched = false;
        for (Player p : alive) {
            SurvivorState st = this.stateOf(p.getUniqueId());
            if (st == null || !st.active()) {
                continue;
            }
            watched |= this.survivorStep(p, st, here, escaping);
            if (!this.running()) {
                return;
            }
        }
        if (here) {
            this.body.animate(watched, this.tick);
        }
        this.scares.tickApparitions(this.tick, this.tension(), this.random);
        if (this.hooks != null) {
            this.hooks.onTick(this);
            if (!this.running()) {
                return;
            }
        }
        Player slender = this.slenderCtl == null || this.slenderCtl.slender() == null ? null : Bukkit.getPlayer(this.slenderCtl.slender());
        if (slender != null) {
            this.slenderCtl.tick(slender, this.aliveSurvivors(), this.pagesCollected, this.tick);
        }
        if (this.tick % 10 == 0) {
            if (this.director != null) {
                boolean dormant = !escaping && (this.hooks == null || this.hooks.dormantAllowed())
                        && DirectorMath.dormant(this.pagesCollected, (this.tick - this.startTick) / 20.0);
                this.director.tick(this.targetableSurvivors(), this::stateOf, this.flashlights::isOn, aggression, dormant, this.tick, this.random);
                if (!this.running()) {
                    return;
                }
            }
            this.actionBars(escaping);
        }
        if (this.tick % 20 == 0) {
            this.secondStep(aggression);
        }
    }

    /** Lo de cada superviviente: aguante, estática, y si está donde no debe. Devuelve si está mirando a Slender. */
    private boolean survivorStep(Player p, SurvivorState st, boolean here, boolean escaping) {
        this.effects.applyStamina(p, st, p.isSprinting(), 0.1);
        double distance = here && this.body.location().getWorld() == p.getWorld() ? this.body.location().distance(p.getLocation()) : 999;
        boolean looking = here && this.sight.staticLook(p, this.body.center(), this.body.head());
        st.stat.update(0.1, looking, distance, this.hooks != null ? this.hooks.staticRate(p.getUniqueId()) : 1.0);
        this.effects.applyStatic(p, st, looking, this.tick, this.random);
        this.snow.tick(p, st, this.tick, this.random);
        this.atmosphere.heartbeat(p, st, distance, this.tick);
        if (st.stat.lethal()) {
            this.kill(p, "static");
            return looking;
        }
        Location at = p.getLocation();
        boolean inExit = this.map.inExit(at.getX(), at.getY(), at.getZ());
        if (escaping && inExit && this.whole(p)) {
            this.escape(p);
        } else if (!inExit && !this.map.inBounds(at.getX(), at.getZ()) || at.getY() < this.map.fallY()) {
            if (this.lake != null) {
                this.toShore(p);
            } else {
                this.backToSafety(p);
            }
        } else {
            if (this.lake != null && LakeCurrent.due(this.tick)) {
                this.lakeStep(p, at);
            }
            if (this.lake != null && this.tick % 10 == 0) {
                this.mistStep(p, at);
            }
            if (Rescue.due(this.tick)) {
                this.footing(p, at);
            }
        }
        return looking;
    }

    private void actionBars(boolean escaping) {
        for (Player p : this.aliveSurvivors()) {
            SurvivorState st = this.stateOf(p.getUniqueId());
            Component line = this.effects.actionBar(st, this.flashlights.battery(p.getUniqueId()), this.flashlights.isOn(p.getUniqueId()),
                    this.tick < st.glitchUntil, this.random);
            Component more = this.hooks == null ? null : this.hooks.status(this);
            if (more == null && escaping && this.cfg.escapeHint) {
                more = this.exitHint(p);
            }
            p.sendActionBar(more == null ? line : line.append(Component.text("   ")).append(more));
        }
    }

    public void lake(dev.two.slender.map.LakeBounds lake) {
        this.lake = lake;
    }

    /** Hay agua alrededor y no se juega en ella: quien acabe dentro vuelve, aunque nadando llegue a alguna parte. */
    public void flooded(boolean flooded) {
        this.flooded = flooded;
    }

    /** La corriente del lago (cada 0,2 s): fuera de la zona avisa y empuja; si insiste, a la orilla. */
    private void lakeStep(Player p, Location at) {
        boolean out = !this.lake.zone().contains(at.getX(), at.getZ());
        double d = out ? this.lake.zone().distanceOutside(at.getX(), at.getZ(), 16) : 0;
        switch (this.lakeCurrent.step(p.getUniqueId(), out, d, LakeCurrent.DT)) {
            case WARN_PUSH -> {
                Hud.title(p, Component.empty(), this.msg.get(p.isInWater() ? "lago-aviso" : "niebla-aviso"), 5, 30, 10);
                this.lakePush(p, at);
            }
            case PUSH -> this.lakePush(p, at);
            case RETURN -> this.toShore(p);
            default -> {
            }
        }
    }

    private void lakePush(Player p, Location at) {
        java.util.Optional<int[]> in = this.lake.zone().nearestInside(at.getX(), at.getZ(), 16);
        if (in.isEmpty()) {
            this.toShore(p);
            return;
        }
        double dx = in.get()[0] + 0.5 - at.getX();
        double dz = in.get()[1] + 0.5 - at.getZ();
        double len = Math.max(0.001, Math.hypot(dx, dz));
        p.setVelocity(new org.bukkit.util.Vector(dx / len * 0.35, p.getVelocity().getY(), dz / len * 0.35));
        p.getWorld().spawnParticle(org.bukkit.Particle.CLOUD, at.clone().add(0, 1, 0), 8, 0.7, 0.5, 0.7, 0.01);
    }

    /** Apunta por dónde va pisando y, si lleva un rato donde no hay salida, lo saca de ahí (1.19). */
    private void footing(Player p, Location at) {
        boolean wet = p.isInWater();
        boolean standing = p.isOnGround() && !wet;
        // en lo anegado (un pupitre de la clase, no) no se queda nadie
        boolean adrift = this.flooded && wet && at.getBlock().getType() == org.bukkit.Material.WATER;
        WayOut.Place place = adrift ? WayOut.Place.TRAPPED : this.rescues && (standing || wet) ? this.wayOut.place(at.getX(), at.getY(), at.getZ()) : WayOut.Place.UNKNOWN;
        if (SafeSpots.due(this.tick)) {
            boolean inside = this.lake == null || this.lake.zone().contains(at.getX(), at.getZ());
            this.safe.record(p.getUniqueId(), at.getX(), at.getY(), at.getZ(), at.getYaw(), at.getPitch(),
                    standing && inside && (!this.rescues || place == WayOut.Place.OUT));
        }
        if (this.rescue.step(p.getUniqueId(), place, Rescue.DT)) {
            this.pullOut(p);
        }
    }

    /** A negro, algo que se lo lleva, y aparece donde estaba antes de caer. */
    private void pullOut(Player p) {
        p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.BLINDNESS, 50, 0, false, false, false));
        p.playSound(p, Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, SoundCategory.HOSTILE, 1.0F, 0.6F);
        int run = this.wayOutRun;
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            if (run == this.wayOutRun && p.isOnline() && this.isAliveSurvivor(p)) {
                this.backToSafety(p);
                Hud.title(p, Component.empty(), this.msg.get("rescate"), 5, 50, 15);
            }
        }, 16L);
    }

    /** Fuera del mapa, al vacío o sin salida: a donde estaba hace unos segundos (si no hay nada apuntado, a un spawn). */
    private void backToSafety(Player p) {
        java.util.Optional<double[]> b = this.safe.back(p.getUniqueId());
        p.setFallDistance(0F);
        if (b.isPresent()) {
            double[] s = b.get();
            p.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
            p.teleport(new Location(this.world, s[0], s[1], s[2], (float) s[3], (float) s[4]));
            this.lakeCurrent.forget(p.getUniqueId());
        } else if (this.lake != null) {
            this.toShore(p);
        } else {
            p.teleport(this.toLocation(this.map.spawns().get(this.random.nextInt(this.map.spawns().size()))));
        }
    }

    /** Muro de niebla (1.12): a ≤ MIST_RADIUS del límite, niebla en las columnas del borde, solo para ese jugador. */
    private void mistStep(Player p, Location at) {
        if (!this.lake.zone().contains(at.getX(), at.getZ())) {
            return;
        }
        for (int[] c : this.lake.zone().edgeNear(at.getX(), at.getZ(), MIST_RADIUS)) {
            p.spawnParticle(org.bukkit.Particle.CLOUD, c[0] + 0.5, at.getY() + 0.3 + this.random.nextDouble() * 2.2, c[1] + 0.5,
                    1, 0.25, 0.4, 0.25, 0.003);
        }
    }

    /** A la orilla más cercana (no a un spawn al azar). */
    private void toShore(Player p) {
        Location at = p.getLocation();
        boolean water = p.isInWater();
        java.util.Optional<dev.two.slender.map.BlockPos> b = this.lake.shore(at.getX(), at.getZ());
        if (b.isEmpty()) {
            p.teleport(this.toLocation(this.map.spawns().get(this.random.nextInt(this.map.spawns().size()))));
            return;
        }
        p.setFallDistance(0F);
        p.teleport(new Location(this.world, b.get().x() + 0.5, b.get().y(), b.get().z() + 0.5, at.getYaw(), at.getPitch()));
        p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_SPLASH, org.bukkit.SoundCategory.PLAYERS, 0.8F, 0.8F);
        this.msg.send(p, water ? "lago-orilla" : "niebla-vuelta");
        this.lakeCurrent.forget(p.getUniqueId());
    }

    private void secondStep(double aggression) {
        if (this.hooks != null) {
            this.hooks.onSecond(this);
            if (!this.running()) {
                return;
            }
        }
        List<Player> alive = this.aliveSurvivors();
        boolean escape = this.state == GameState.ESCAPE;
        this.scares.tick(alive, this.tension(), escape, this.tick, this.random);
        this.ambience.second(this.aliveSurvivors().stream().filter(p -> !this.scares.quiet(p.getUniqueId(), this.tick)).toList(), this.random);
        for (Player p : alive) {
            boolean quiet = this.scares.quiet(p.getUniqueId(), this.tick);
            this.atmosphere.ambient(p, this.tension(), quiet, this.tick, this.random);
            this.bed.second(p, quiet, this.tick);
            if (escape && this.body != null && this.body.alive()) {
                this.atmosphere.roar(p, this.body.location(), this.tick, this.random);
            }
        }

        this.sky.second(this.online(), this.dusk(), escape);
        if (this.tick % 200L == 0L) {
            for (Player p : alive) {
                this.darken(p);
                this.fog(p);
            }
        }

        if (aggression >= 4.0 && this.random.nextDouble() < 0.004166666666666667) {
            for (Player p : alive) {
                this.flashlights.disable(p.getUniqueId(), this.tick + 100L);
                p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 0.8F, 0.5F);
            }
        }

        int gone = this.hooks != null && this.hooks.clockStopped(this) ? 0 : 1;
        if (!escape) {
            this.timeLeft -= gone;
            this.hud.update(this.msg.get("bossbar-playing", "pages", String.valueOf(this.pagesCollected), "total", String.valueOf(this.totalPages), "time", mmss(this.timeLeft)), (float)this.pagesCollected / (float)this.totalPages);
            if (this.timeLeft <= 0) {
                this.broadcast("time-up");
                this.end(this.outcome());
            }
        } else {
            this.escapeLeft -= gone;
            this.hud.update(this.msg.get("bossbar-escape", "seconds", String.valueOf(Math.max(0, this.escapeLeft))), (float)Math.max(0, this.escapeLeft) / (float)Math.max(1, this.escapeTotal));
            if (this.escapeLeft <= 0) {
                this.end(this.outcome());
            }
        }

    }

    /** De 0 a 1 según las páginas: con cada una, los sustos van más seguidos. */
    private double tension() {
        return this.state == GameState.ESCAPE ? 1 : Math.min(1, (double) this.pagesCollected / Math.max(1, this.totalPages));
    }

    /** Las lámparas de alrededor de Slender, fuera mientras ronda (con uno humano no: lo delatarían); y las puertas (1.19). */
    private void surroundings(List<Player> alive, List<Player> everyone) {
        if (this.cfg.lampsGoOut && this.director != null && this.body != null && this.body.alive()) {
            this.lightsOut(this.body.location(), MapLamps.NEAR, this.tick + MapLamps.LINGER);
        }
        this.lamps.step(this.tick, everyone);
        alive.forEach(p -> this.doors.step(p, everyone, this.tick - this.startTick));
        everyone.forEach(p -> this.fresh.due(p.getUniqueId(), this.tick).forEach(c -> this.relight(p, c.x(), c.z(), true)));
    }

    /** Le ha llegado un trozo del mapa, con los bloques de verdad: lo que hay cambiado en él, otra vez; y al rato, su luz. */
    public void chunkSent(Player p, int cx, int cz) {
        if (this.running() && p.getWorld() == this.world) {
            this.relight(p, cx, cz, false);
            this.fresh.sent(p.getUniqueId(), cx, cz, this.tick);
        }
    }

    private void relight(Player p, int cx, int cz, boolean settled) {
        this.lamps.resend(p, cx, cz, settled);
        this.flashlights.resend(p, cx, cz, settled);
    }

    /** Cómo va la noche, de 0 a 1: en una partida suelta, las páginas; en LA NOCHE ENTERA, también las fases (1.19). */
    private double dusk() {
        double done = (double) this.pagesCollected / Math.max(1, this.totalPages);
        return this.hooks == null ? done : this.hooks.dusk(done);
    }

    /** Hasta dónde ve ahora: se cierra con las páginas y en la huida. */
    private void fog(Player p) {
        this.atmosphere.applyFog(p, this.cfg.mist.chunks(this.pagesCollected, this.state == GameState.ESCAPE));
    }

    /** Sitios andables alrededor, para los falsos: los del camino a la salida o, mientras no está, tanteando el suelo. */
    private List<double[]> floorAround(Location at) {
        List<double[]> cells = new ArrayList<>();
        if (this.wayOut != null) {
            cells.addAll(this.wayOut.around(at.getX(), at.getY(), at.getZ(), ScareScheduler.RADIUS));
        } else {
            for (int i = 0; i < 60; i++) {
                double a = this.random.nextDouble() * Math.PI * 2;
                double d = 5 + this.random.nextDouble() * 19;
                Location g = SlenderBody.ground(at.clone().add(Math.cos(a) * d, 0, Math.sin(a) * d), 4, 6);
                if (g != null) {
                    cells.add(new double[]{g.getX(), g.getY(), g.getZ()});
                }
            }
        }
        cells.removeIf(c -> !this.allowed(c[0], c[1], c[2]));
        return cells;
    }

    private boolean allowed(double x, double y, double z) {
        return SpotRules.allows(this.map.id(), (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    /** Cómo se porta Slender con los que quedan (1.22): el último ya no se enfrenta a lo que era para un grupo. */
    private SoloRules rules() {
        return this.slenderCtl != null ? SoloRules.GROUP : SoloRules.forPlayers(this.aliveSurvivors().size(), this.cfg.solo, this.cfg.duo);
    }

    /** Slender anda por el mapa: las puertas que cruza se abren, y de cerca se le oyen los pasos (1.22). */
    private void passing(Location from, Location to) {
        this.doors.open(from, to);
        if (this.tick % 20L == 0L) {
            for (Player p : this.aliveSurvivors()) {
                if (p.getWorld() == to.getWorld() && p.getLocation().distance(to) < HEARD) {
                    ScareKit.step(p, to, 0.6F);
                }
            }
        }
    }

    private double aggression() {
        // el enfado va al ritmo del reloj: si a uno solo se le da ×1,5 de tiempo, tarda ×1,5 en enfadarse (1.17)
        double secs = (this.tick - this.lastPageTick) / 20.0 / this.clock;
        boolean escape = this.state == GameState.ESCAPE;
        return this.hooks != null ? this.hooks.aggression(this.pagesCollected, this.totalPages, secs, escape, this.rules())
                : DirectorMath.aggression(this.pagesCollected, secs, escape, this.rules(), this.cfg.angerSeconds);
    }

    private boolean whole(Player p) {
        return this.hooks == null || this.hooks.whole(this, p);
    }

    public void interactFrame(Player p, Entity frame) {
        if (this.isAliveSurvivor(p) && this.whole(p)) {
            if (!this.scares.onFakePage(p, frame, this.random)) {
                if (this.pages.isPage(frame)) {
                    if (this.cfg.lampsGoOut) {
                        // aquí ya se ha buscado: las lámparas de alrededor no vuelven
                        this.lightsOut(frame.getLocation(), MapLamps.PAGE, Long.MAX_VALUE);
                    }
                    this.pages.collect(frame);
                    ++this.pagesCollected;
                    this.lastPageTick = this.tick;
                    if (this.whisper != null) {
                        this.whisper.pageFound(this.tick);
                    }
                    ++this.stateOf(p.getUniqueId()).pages;
                    if (this.phrases == null) {
                        this.phrases = new PhraseDeck(this.map.ambience().phrasesOr(this.cfg.pagePhrases), this.random);
                    }
                    String phrase = this.phrases.next();
                    for (Player p2 : this.online()) {
                        Hud.title(p2, this.msg.get("page-title", "phrase", phrase), 5, 40, 15);
                        p2.playSound(p2.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, SoundCategory.MASTER, 1.0F, 0.7F);
                        this.atmosphere.pageTaken(p2);
                        p2.setLevel(this.pagesCollected);
                    }

                    this.broadcast("page-collected", "player", p.getName(), "pages", String.valueOf(this.pagesCollected), "total", String.valueOf(this.totalPages));
                    this.aliveSurvivors().forEach(this::fog);

                    long read = this.readAloud(phrase);
                    if (this.pagesCollected >= this.totalPages) {
                        this.startEscape(read);
                    } else {
                        this.scares.onPage(p, this.pagesCollected, this.totalPages, this.tick, this.random);
                    }

                }
            }
        }
    }

    /** Una voz lee la página, y si solo queda una, él lo sabe (1.20). Devuelve cuándo acaba, para quien la oye (ticks). */
    private long readAloud(String phrase) {
        Tones.Tone voice = Tones.PACK.page(phrase).orElse(null);
        long end = voice == null ? 0 : READS + voice.ticks();
        int count = this.pagesCollected;
        boolean last = count == this.totalPages - 1;
        for (Player p : this.online()) {
            if (this.voices.talks(p) && !this.deaths.playing(p.getUniqueId())) {
                // si han cogido dos casi a la vez, la cinta salta de una a otra
                this.voices.hush(p);
                if (voice != null) {
                    this.later(p, READS, () -> {
                        if (count == this.pagesCollected) {
                            this.voices.tell(p, voice.name(), -16);
                        }
                    });
                }
                if (last && this.isAliveSurvivor(p)) {
                    this.later(p, end + BREATHES, () -> {
                        if (count == this.pagesCollected) {
                            this.voices.say(p, ScareKit.behind(p, 0.9), "voz.queda_una", -17);
                        }
                    });
                }
            }
        }
        return end;
    }

    /** Dentro de esos ticks, si sigue en esta partida. */
    private void later(Player p, long ticks, Runnable what) {
        int run = this.wayOutRun;
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            if (run == this.wayOutRun && this.running() && p.isOnline() && this.participants.containsKey(p.getUniqueId())) {
                what.run();
            }
        }, ticks);
    }

    public void pickupBattery(Player p, Item item) {
        if (this.batteries.isBattery(item) && this.isAliveSurvivor(p)) {
            this.batteries.remove(item);
            this.flashlights.charge(p.getUniqueId(), this.cfg.batteryCharge);
            p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.8F, 1.2F);
            p.sendActionBar(this.msg.get("battery-picked", "battery", String.valueOf((int)this.flashlights.battery(p.getUniqueId()))));
        }
    }

    public void toggleFlashlight(Player p) {
        if (this.isAliveSurvivor(p)) {
            this.flashlights.toggle(p);
        }

    }

    public void useAbility(Player p, String ability) {
        if (this.isSlender(p)) {
            this.slenderCtl.use(p, ability, this.aliveSurvivors(), this.pagesCollected, this.tick, this.random);
        }

    }

    public void slenderHit(Player p, Player prey) {
        if (this.isSlender(p) && this.isAliveSurvivor(prey)) {
            this.slenderCtl.tryGrab(p, prey, this.pagesCollected, this.tick);
        }

    }

    private void darken(Player p) {
        if (this.cfg.permanentDarkness) {
            this.atmosphere.darkness(p);
        }
    }

    /** read: lo que tardan en leerle la última página a quien la oye; la sirena, después. */
    private void startEscape(long read) {
        this.state = GameState.ESCAPE;
        // con pocos, unos segundos sin Slender para orientarse y echar a correr
        if (this.director != null && this.rules().escapeGraceSeconds() > 0) {
            this.director.banish(this.tick + 20L * this.rules().escapeGraceSeconds());
        }
        this.escapeTotal = TimeRules.scaled(EscapeTime.seconds(this.cfg.escapeSeconds, this.map.farthestPageFromExit(),
                this.longestWalk()), this.aliveSurvivors().size(), this.cfg.timeByPlayers);
        this.escapeLeft = this.escapeTotal;
        for (BlockPos pos : this.map.gate()) {
            org.bukkit.block.Block cell = this.world.getBlockAt(pos.x(), pos.y(), pos.z());
            boolean waterlogged = cell.getBlockData() instanceof org.bukkit.block.data.Waterlogged w && w.isWaterlogged();
            cell.setType(GateWater.opened(waterlogged), false);
        }

        this.broadcast("escape-start", "seconds", String.valueOf(this.escapeTotal));
        for (Player p : this.online()) {
            if (this.voices.talks(p)) {
                this.later(p, read, () -> this.atmosphere.escapeHorn(p));
            } else {
                this.atmosphere.escapeHorn(p);
            }
        }
        this.beacon = this.cfg.escapeHint ? EscapeBeacon.openedAfter(this.tick) : null;
        this.beaconColumn = null;
        this.aliveSurvivors().forEach(this::fog);
        this.hud.mood(this.cfg.mist.haze(), this.cfg.dusk);
    }

    /** Busca en segundo plano el camino a la salida (1.16); mientras no está, la flecha va en línea recta. */
    private void findWayOut() {
        this.dropWayOut();
        if (!this.map.hasExit()) {
            return;
        }
        int run = this.wayOutRun;
        this.wayOutTask = WayOutLoader.load(this.plugin, this.world, this.map, this.lake == null ? null : this.lake.zone(),
                found -> {
                    if (run == this.wayOutRun) {
                        this.wayOut = found.way();
                        this.rescues = this.trusts(found.way());
                        this.lamps.set(this.cfg.lampsGoOut ? found.lamps() : Map.of());
                        this.doors.set(this.cfg.doorsMove ? found.doors() : List.of());
                    }
                });
    }

    /**
     * Si a algún inicio o página de esta partida no se le ve salida, el mapa tiene algo que el plugin no entiende (un
     * mecanismo, un ascensor): mejor no sacar a nadie de ningún sitio.
     */
    private boolean trusts(WayOut way) {
        boolean all = this.map.spawns().stream().allMatch(s -> way.place(s.x(), s.y(), s.z()) == WayOut.Place.OUT)
                && this.pages.activeSpots().stream().allMatch(s -> way.from(s.pos().x() + 0.5, s.pos().y(), s.pos().z() + 0.5).isPresent());
        if (!all) {
            this.plugin.getLogger().warning("En " + this.map.id() + " hay inicios o páginas sin camino a la salida:"
                    + " en esta partida no se saca a nadie de donde caiga.");
        }
        return all;
    }

    private void dropWayOut() {
        this.wayOutRun++;
        this.wayOut = null;
        this.wayToPages = java.util.Optional.empty();
        this.pagesAsked = Set.of();
        this.rescues = false;
        this.rescue.clear();
        if (this.wayOutTask != null) {
            this.wayOutTask.cancel();
            this.wayOutTask = null;
        }
    }

    private java.util.Optional<WayOut.Way> way(Location at) {
        return this.wayOut == null ? java.util.Optional.empty() : this.wayOut.from(at.getX(), at.getY(), at.getZ());
    }

    /** Lo que le queda andando al que está más lejos (0 si no se sabe): para el tiempo de la huida. */
    private double longestWalk() {
        return this.aliveSurvivors().stream().mapToDouble(p -> this.way(p.getLocation()).map(WayOut.Way::effort).orElse(0.0))
                .max().orElse(0.0);
    }

    /** «Salida ↗ 96 (31 abajo)» junto a la batería, para quien huye (1.13); por los pasillos desde 1.16. */
    private Component exitHint(Player p) {
        Location at = p.getLocation();
        double[] exit = EscapeBeacon.center(this.map.exitMin(), this.map.exitMax());
        return Hud.hint(this.msg, "salida-flecha", ExitHint.to(at.getX(), at.getY(), at.getZ(), at.getYaw(), exit, this.way(at)));
    }

    /** La página que queda más cerca de algún superviviente susurra; solo la oyen los que están a ≤ 18 bloques. */
    private void whisperStep() {
        List<PageSpot> spots = new ArrayList<>(this.pages.activeSpots());
        List<Player> alive = this.aliveSurvivors();
        List<double[]> ps = spots.stream().map(s -> new double[]{s.pos().x() + 0.5, s.pos().y() + 0.5, s.pos().z() + 0.5}).toList();
        List<double[]> qs = alive.stream().map(p -> new double[]{p.getLocation().getX(), p.getLocation().getY(),
            p.getLocation().getZ()}).toList();
        int i = PageWhisper.nearest(ps, qs);
        if (i < 0) {
            return;
        }
        Location at = new Location(this.world, ps.get(i)[0], ps.get(i)[1], ps.get(i)[2]);
        for (Player p : alive) {
            if (p.getWorld() == this.world && p.getLocation().distance(at) <= PageWhisper.RANGE) {
                float pitch = 0.5F + this.random.nextFloat() * 0.2F;
                // hojea tres veces: una sola apenas se oía (1.17)
                for (int k = 0; k < 3; k++) {
                    Bukkit.getScheduler().runTaskLater(this.plugin, () -> p.playSound(at, Sound.ITEM_BOOK_PAGE_TURN,
                            SoundCategory.AMBIENT, PageWhisper.VOLUME, pitch), 1L + 5L * k);
                }
            }
        }
    }

    /** Chispas de alma en la reja y en una columna sobre la salida; campana desde la salida para los que siguen dentro. */
    private void beaconStep() {
        if (this.beaconColumn == null) {
            // La salida no se mueve en lo que dura la huida: su centro y la altura del suelo se miran una vez.
            this.beaconCenter = EscapeBeacon.center(this.map.exitMin(), this.map.exitMax());
            int surface = this.world.getHighestBlockYAt((int) Math.floor(this.beaconCenter[0]), (int) Math.floor(this.beaconCenter[2]));
            this.beaconColumn = EscapeBeacon.column(this.beaconCenter[1], surface, 1.5);
        }
        double[] c = this.beaconCenter;
        if (this.beacon.sparks(this.tick)) {
            for (BlockPos g : this.map.gate()) {
                this.world.spawnParticle(org.bukkit.Particle.SOUL_FIRE_FLAME, new Location(this.world, g.x() + 0.5, g.y() + 0.5, g.z() + 0.5),
                        3, 0.3, 0.4, 0.3, 0.01, null, true);
            }
            for (double y : this.beaconColumn) {
                this.world.spawnParticle(org.bukkit.Particle.SOUL_FIRE_FLAME, new Location(this.world, c[0], y, c[2]),
                        1, 0.08, 0.3, 0.08, 0.01, null, true);
            }
        }
        if (this.beacon.bell(this.tick)) {
            Location at = new Location(this.world, c[0], c[1] + 1, c[2]);
            for (Player p : this.aliveSurvivors()) {
                p.playSound(at, Sound.BLOCK_BELL_USE, SoundCategory.MASTER, EscapeBeacon.BELL_VOLUME, 0.6F);
            }
        }
    }

    private void escape(Player p) {
        SurvivorState stateOf = this.stateOf(p.getUniqueId());
        if (this.hooks != null) {
            this.hooks.onEscape(this, p);
        }
        stateOf.escaped = true;
        if (this.observer != null) {
            this.observer.onEscape(this, p.getUniqueId());
        }
        this.escapes.escaped(p.getUniqueId());
        this.scares.forget(p.getUniqueId());
        this.hush(p);
        p.setGameMode(GameMode.SPECTATOR);
        this.broadcast("escaped", "player", p.getName());
        this.checkEnd();
    }

    public void kill(Player p, String cause) {
        SurvivorState stateOf = this.stateOf(p.getUniqueId());
        // la fase puede encargarse, y esta vez no muere
        if (stateOf != null && stateOf.active() && this.running() && (this.hooks == null || !this.hooks.onCaught(this, p))) {
            stateOf.alive = false;
            if (this.observer != null) {
                this.observer.onDeath(this, p.getUniqueId());
            }
            this.scares.forget(p.getUniqueId());
            this.hush(p);
            this.causes.merge("static".equals(cause) ? "estática" : "atrapado", 1, Integer::sum);
            List<Entity> hidden = new ArrayList<>();
            Entity corpse = this.spawnCorpse(p);
            if (corpse != null) {
                hidden.add(corpse);
            }
            if (this.hooks != null) {
                this.hooks.onKill(this, p);
            }
            this.showDeath(p, hidden, () -> this.msg.send(p, "spectating"));
            this.broadcast("died", "player", p.getName());
            this.checkEnd();
        }
    }

    /** Fuera su linterna, la nieve y la música. */
    private void hush(Player p) {
        this.flashlights.clear(p.getUniqueId(), this.online(), this.world);
        this.snow.clear(p);
        this.bed.stop(p);
    }

    /** @param hidden lo que no pinta nada en el plano, además del de verdad */
    private void showDeath(Player p, List<Entity> hidden, Runnable onEnd) {
        Location killer = null;
        if (this.body != null && this.body.alive()) {
            hidden.addAll(this.body.entities());
            if (this.body.location().distanceSquared(p.getLocation()) < 144) {
                killer = this.body.location();
            }
        }
        this.deaths.play(p, killer, hidden, this.body, onEnd);
    }

    /** Le quitan la cabeza (1.21): dónde se queda y dónde despierta. Vacío si aún no se sabe andar por ahí o no hay sitio. */
    public java.util.Optional<LostHead> loseHead(Player p, double near, double far) {
        if (this.wayOut == null) {
            return java.util.Optional.empty();
        }
        Location at = p.getLocation();
        return this.wayOut.to(at.getX(), at.getY(), at.getZ(), far + LostHead.BEYOND).flatMap(way -> LostHead.open(this.scares.kit(), p, way,
                way.cells(near, far).stream().filter(c -> this.allowed(c.x(), c.y(), c.z())).toList(), this.state == GameState.ESCAPE, this.random));
    }

    /** Su doble, en ese punto del camino que ha hecho (1.21); vacío si lo vería aparecer. */
    public java.util.Optional<TwinBody> twin(Player p, dev.two.slender.logic.Trail.Step where) {
        return java.util.Optional.ofNullable(TwinBody.open(this.scares.kit(), p, this.cfg.flashlightRange, this.items.make("flashlight"), where));
    }

    /** ¿Le está hablando ya alguien? (1.21) */
    public boolean spokenTo(Player p) {
        return this.voices.speaking(p);
    }

    /** Ve su muerte, pero no muere (1.21): despierta en otro sitio, con la pila que tenía. */
    public void knockOut(Player p, Location awake, Runnable onWake) {
        SurvivorState st = this.stateOf(p.getUniqueId());
        if (st == null || !st.active() || !this.running()) {
            return;
        }
        double battery = this.flashlights.battery(p.getUniqueId());
        int run = this.wayOutRun;
        st.away = true;
        this.causes.merge("cabeza quitada", 1, Integer::sum);
        this.safe.forget(p.getUniqueId());
        this.hush(p);
        this.showDeath(p, new ArrayList<>(), () -> {
            if (run == this.wayOutRun && this.running() && st.in()) {
                st.away = false;
                this.standUp(p, st, awake, battery);
                onWake.run();
            }
        });
    }

    private Entity spawnCorpse(Player p) {
        try {
            Location at = p.getLocation();
            at.setPitch(0.0F);
            Mannequin spawn = this.world.spawn(at, Mannequin.class, (mannequin) -> {
                mannequin.setProfile(ResolvableProfile.resolvableProfile(p.getPlayerProfile()));
                mannequin.setImmovable(true);
                mannequin.setInvulnerable(true);
                mannequin.setPersistent(false);
                mannequin.setSilent(true);
                mannequin.setDescription(Component.empty());
                mannequin.setPose(Mannequin.validPoses().contains(Pose.SLEEPING) ? Pose.SLEEPING : Pose.SWIMMING, true);
                mannequin.getScoreboardTags().add("slender_body");
            });
            this.corpses.add(spawn);
            return spawn;
        } catch (RuntimeException e) {
            this.plugin.getLogger().fine("Sin cadáver: " + e.getMessage());
            return null;
        }
    }

    /** ¿Está viendo su muerte? (no se le deja mirar por los ojos de nadie). */
    public boolean dying(UUID id) {
        return this.deaths.playing(id);
    }

    private boolean anyEscaped() {
        return this.escapes.anyEscaped();
    }

    private Winner outcome() {
        if (this.anyEscaped()) {
            return Game.Winner.SURVIVORS;
        } else {
            return this.mode == Mode.ASIM ? Game.Winner.SLENDER : Game.Winner.NOBODY;
        }
    }

    private void checkEnd() {
        if (this.running() && this.participants.values().stream().noneMatch(one -> one.role == Role.SURVIVOR && one.state != null
                && one.state.in() && Bukkit.getPlayer(one.id) != null)) {
            this.end(this.outcome());
        }
    }

    public void end(Winner winner) {
        if (this.running()) {
            this.state = GameState.ENDING;
            this.endLeft = this.cfg.endSeconds;
            if (this.hooks != null) {
                this.hooks.onEnd(this);
            }
            Msg msg = this.msg;
            String key;
            switch (winner.ordinal()) {
                case 0 -> key = "win-survivors";
                case 1 -> key = "win-slender";
                case 2 -> key = "lose-coop";
                default -> throw new MatchException((String)null, (Throwable)null);
            }

            Component title = msg.get(key);
            ArrayList<Component> out = new ArrayList<>();
            for (Participant participant : this.participants.values()) {
                if (participant.role == Role.SURVIVOR && participant.state != null) {
                    out.add(this.msg.get(participant.state.escaped ? "result-escaped" : "result-dead", "player", participant.name));
                }
            }

            for (Player p : this.online()) {
                this.deaths.after(p, () -> {
                    Hud.title(p, title, 10, 80, 20);
                    p.sendMessage(title);
                    for (Object line : out) {
                        p.sendMessage((Component)line);
                    }
                });
            }

            this.hud.update(title, 1.0F);
            this.plugin.getLogger().info("Partida " + this.map.id() + ": " + winner + " en " + mmss((int) ((this.tick - this.startTick) / 20))
                    + ", jugadores " + out.size() + ", páginas " + this.pagesCollected + "/" + this.totalPages + ", muertes "
                    + this.causes + ", sustos (salidos/vistos) " + this.scares.summary() + ".");
            this.scares.clear();
            if (this.observer != null) {
                this.observer.onEnd(this, winner, this.stopping);
            }
        }
    }

    public void stop() {
        this.stopping = true;
        try {
            if (this.running()) {
                this.end(Game.Winner.NOBODY);
            }

            this.reset();
        } finally {
            this.stopping = false;
        }
    }

    /** /slender susto: ese, ahora y a ese jugador; false si no está jugando o no cabe donde está (1.22). */
    public boolean scare(Player p, Mood.Act which) {
        return this.running() && this.scares != null && this.isAliveSurvivor(p) && this.scares.force(p, which, this.tick, this.random);
    }

    /** Apaga las luces del mapa a ≤ radius de center hasta untilTick (tick de la partida). */
    public void lightsOut(Location center, double radius, long untilTick) {
        this.lamps.shade(center, radius, untilTick);
        this.ambience.suppress(center, radius, untilTick);
    }

    public void reset() {
        if (this.observer != null) {
            this.observer.onReset(this);
        }
        this.adminForced = false;
        PhaseHooks h = this.hooks;
        PhaseResult result = null;
        if (h != null) {
            java.util.Set<UUID> esc = new java.util.LinkedHashSet<>();
            java.util.Set<UUID> dead = new java.util.LinkedHashSet<>();
            for (Participant p : this.participants.values()) {
                if (p.state != null && p.state.escaped) {
                    esc.add(p.id);
                } else if (p.state != null && !p.state.alive) {
                    dead.add(p.id);
                }
            }
            result = new PhaseResult(this.outcome(), PhaseResult.aborted(this.state == GameState.ENDING, this.stopping), esc, dead,
                    List.copyOf(this.participants.keySet()));
        }
        for (UUID id : new ArrayList<>(this.participants.keySet())) {
            this.leave(id, LeaveReason.RESET);
        }

        this.dropWayOut();
        this.cleanupWorld();
        if (this.loop != null) {
            this.loop.cancel();
            this.loop = null;
        }

        this.hud.hideAll();
        this.hud.mood(false, false);
        if (this.team != null) {
            try {
                this.team.unregister();
            } catch (IllegalStateException e) {
            }

            this.team = null;
        }

        this.state = GameState.WAITING;
        this.mode = null;
        this.escapes.clear();
        this.beacon = null;
        this.beaconColumn = null;
        this.whisper = null;
        this.safe.clear();
        this.pagesCollected = 0;
        this.totalPages = 0;
        if (h != null) {
            h.onCleanup(this);
            this.hooks = null;
            h.onFinish(this, result);
        }
    }

    /** Dónde hay que ponerse para coger las páginas que quedan: {x, y, z} de los pies (Mapa del Merodeador). */
    public List<double[]> remainingPages() {
        return this.pages.activeSpots().stream().map(s -> new double[]{s.pos().x() + 0.5, s.pos().y() - 1, s.pos().z() + 0.5}).toList();
    }

    /** El camino a la página que quede más cerca andando (1.22); vacío mientras se calcula, que es fuera del hilo del juego. */
    public java.util.Optional<WayOut.Approach> wayToPages() {
        Set<PageSpot> now = this.pages.activeSpots();
        if (this.wayOut != null && !now.equals(this.pagesAsked)) {
            this.pagesAsked = now;
            this.wayToPages = java.util.Optional.empty();
            WayOut map = this.wayOut;
            List<double[]> places = this.remainingPages();
            Bukkit.getScheduler().runTaskAsynchronously(this.plugin, () -> {
                java.util.Optional<WayOut.Approach> way = map.toAny(places, Double.POSITIVE_INFINITY);
                Bukkit.getScheduler().runTask(this.plugin, () -> {
                    if (this.wayOut == map && now.equals(this.pagesAsked)) {
                        this.wayToPages = way;
                    }
                });
            });
        }
        return this.wayToPages;
    }

    /** Vivos que Slender puede elegir y atrapar (en la noche, sin Capa, Poción ni nube). */
    public List<Player> targetableSurvivors() {
        List<Player> alive = this.aliveSurvivors();
        return this.hooks == null ? alive : Targeting.filter(alive, this.hooks::targetable);
    }

    /** Clic derecho con un objeto de la noche: true = lo ha manejado la fase. */
    public boolean useItem(Player p, org.bukkit.inventory.ItemStack item) {
        return this.hooks != null && this.running() && this.hooks.onUseItem(this, p, item);
    }

    /** Devuelve a la partida a un superviviente muerto (caldero de LA NOCHE ENTERA). */
    public void revive(UUID id, Location at, double battery) {
        SurvivorState st = this.stateOf(id);
        Player p = Bukkit.getPlayer(id);
        if (st == null || p == null || !this.running() || st.alive || st.escaped) {
            return;
        }
        this.deaths.stop(id);
        st.alive = true;
        this.standUp(p, st, at, battery);
    }

    /** En pie otra vez, con la linterna en la mano y sin estática. */
    private void standUp(Player p, SurvivorState st, Location at, double battery) {
        st.stat.reset();
        p.setGameMode(GameMode.ADVENTURE);
        p.setWalkSpeed(0.2F);
        p.teleport(at);
        p.getInventory().setItem(0, this.items.make("flashlight"));
        p.getInventory().setHeldItemSlot(0);
        this.flashlights.register(p.getUniqueId());
        this.flashlights.set(p.getUniqueId(), battery);
        this.darken(p);
        this.fog(p);
    }

    /** Clic en un bloque durante una fase de la noche: true = lo ha manejado la fase. */
    public boolean interactBlock(Player p, org.bukkit.block.Block b) {
        return this.hooks != null && this.running() && b != null && this.hooks.onInteractBlock(this, p, b);
    }

    public boolean interactEntity(Player p, Entity e) {
        return this.hooks != null && this.running() && this.hooks.onInteractEntity(this, p, e);
    }

    public PhaseHooks.Pickup pickup(Player p, org.bukkit.entity.Item item) {
        return this.hooks != null && this.running() ? this.hooks.onPickup(this, p, item) : PhaseHooks.Pickup.IGNORE;
    }

    private void holdChunks(boolean hold) {
        for (int[] a : ChunkArea.chunks(this.map.min().x(), this.map.min().z(), this.map.max().x(), this.map.max().z())) {
            if (hold) {
                this.world.addPluginChunkTicket(a[0], a[1], this.plugin);
            } else {
                this.world.removePluginChunkTicket(a[0], a[1], this.plugin);
            }
        }

    }

    private void cleanupWorld() {
        List<Player> online = this.online();
        this.deaths.clear();
        this.online().forEach(this.snow::clear);
        this.pages.clear();
        this.batteries.clear();
        if (this.scares != null) {
            this.scares.clear();
        }

        if (this.director != null) {
            this.director.clear();
        }

        if (this.slenderCtl != null) {
            this.slenderCtl.cleanup((Player)null, List.of());
        }

        if (this.body != null) {
            this.body.remove();
        }

        this.flashlights.clearAll(online, this.world);
        for (Entity entity : this.corpses) {
            entity.remove();
        }

        this.corpses.clear();
        BlockData blockData = Bukkit.createBlockData(this.map.gateBlock());
        for (BlockPos pos : this.map.gate()) {
            org.bukkit.block.Block cell = this.world.getBlockAt(pos.x(), pos.y(), pos.z());
            BlockData closed = blockData.clone();
            if (closed instanceof org.bukkit.block.data.Waterlogged w) {
                w.setWaterlogged(GateWater.wet(cell.getType(),
                        cell.getBlockData() instanceof org.bukkit.block.data.Levelled l ? l.getLevel() : 0,
                        cell.getBlockData() instanceof org.bukkit.block.data.Waterlogged c && c.isWaterlogged()));
            }
            cell.setBlockData(closed, false);
        }

        this.ambience.reset();
        this.atmosphere.clear();
        this.bed.clear();
        this.lamps.clear();
        this.doors.restore();
        this.holdChunks(false);
        this.director = null;
        this.slenderCtl = null;
        this.scares = null;
        this.body = null;
    }

    private void teamAdd(Player p) {
        if (this.team == null) {
            Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
            String id = "slender_" + this.map.id();
            this.team = mainScoreboard.getTeam(id);
            if (this.team == null) {
                this.team = mainScoreboard.registerNewTeam(id);
            }

            this.team.setOption(Option.NAME_TAG_VISIBILITY, OptionStatus.NEVER);
            this.team.setOption(Option.COLLISION_RULE, OptionStatus.NEVER);
        }

        this.team.addEntry(p.getName());
    }

    private void teamRemove(Player p) {
        if (this.team != null) {
            this.team.removeEntry(p.getName());
        }

    }

    private void broadcast(String key, String... pairs) {
        Component prefixed = this.msg.prefixed(key, pairs);
        for (Player p : this.online()) {
            this.deaths.after(p, () -> p.sendMessage(prefixed));
        }

    }

    private Location toLocation(Loc loc) {
        return new Location(this.world, loc.x(), loc.y(), loc.z(), loc.yaw(), 0.0F);
    }

    private List<PageSpot> freePageSpots() {
        Set<PageSpot> activeSpots = this.pages.activeSpots();
        return this.map.pageSpots().stream().filter((pageSpot) -> {
            return !activeSpots.contains(pageSpot);
        }).toList();
    }

    private static String mmss(int seconds) {
        seconds = Math.max(0, seconds);
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    public static enum Winner {
        SURVIVORS,
        SLENDER,
        NOBODY;
    }
}
