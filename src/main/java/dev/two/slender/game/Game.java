package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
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
    private final Map<UUID, Participant> participants = new LinkedHashMap();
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
    private final List<Entity> corpses = new ArrayList();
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
    private final LakeCurrent lakeCurrent = new LakeCurrent(4, 6, 3);
    /** Último sitio seguro de cada jugador (1.12): al salirse o caer, de vuelta allí. */
    private final SafeSpots safe = new SafeSpots();
    /** A quien se queda donde no hay salida lo sacan de ahí (1.19), en los mapas cuyo camino se entiende entero. */
    private final Rescue rescue;
    private boolean rescues;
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
    /** Cómo aprieta Slender según cuántos empezaron (1.13). */
    private SoloRules solo = SoloRules.GROUP;
    /** Cuánto se ha alargado el reloj por ser pocos (1.17): el enfado de Slender se alarga igual. */
    private double clock = 1.0;
    /** El centro de la salida y las alturas de su columna de chispas: una vez por huida, no cada medio segundo. */
    private double[] beaconCenter;
    private List<Double> beaconColumn;
    /** El camino andando a la salida (1.16): se calcula al empezar la noche; null hasta que está. */
    private WayOut wayOut;
    private BukkitTask wayOutTask;
    private int wayOutRun;
    /** Durante stop(): la fase de la noche que acabe ahora no cuenta. */
    private boolean stopping;
    /** Integración (diario y estadísticas): mira la partida sin cambiar sus reglas; null = nadie mira. */
    private GameObserver observer;
    /** La arrancó un admin con /slender start (queda apuntado en el diario). */
    private boolean adminForced;

    public Game(Plugin var1, SlenderConfig var2, Msg var3, Voices voices, Items var4, HubAccess var5, ArenaMap var6, World var7, Consumer<UUID> var8) {
        this.state = GameState.WAITING;
        this.plugin = var1;
        this.cfg = var2;
        this.msg = var3;
        this.items = var4;
        this.hub = var5;
        this.map = var6;
        this.world = var7;
        this.onRemove = var8;
        this.sight = new SightService(var2);
        this.flashlights = new Flashlights(var2);
        this.voices = voices;
        this.atmosphere = new Atmosphere(voices);
        this.effects = new SurvivorEffects(var3, voices);
        this.pages = new PageManager(var1, var4);
        this.batteries = new BatteryManager(var4);
        this.flashlights.reserve(() -> this.scares == null ? this.pages.framePositions() : this.scares.reserved());
        this.ambience = new MapAmbience(var1, var7, var6.ambience());
        this.snow = new SnowScreen(var1, var2, voices);
        this.rescue = new Rescue(var2.rescueSeconds);
        this.sky = new Sky(var2.dusk);
        this.bed = new SoundBed(Mood.of(var6.id()), var2.soundBed);
        this.lamps = new MapLamps(var7, var6.ambience().lights().stream().map(MapLight::pos).toList());
        this.doors = new MapDoors(var7, this.random);
        this.deaths = new DeathScene(var1, var2, this.hud, this.snow, voices, this.pages::framePositions);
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
        ArrayList var1 = new ArrayList();
        Iterator var2 = this.participants.keySet().iterator();

        while(var2.hasNext()) {
            UUID var3 = (UUID)var2.next();
            Player var4 = Bukkit.getPlayer(var3);
            if (var4 != null) {
                var1.add(var4);
            }
        }

        return var1;
    }

    public List<Player> aliveSurvivors() {
        ArrayList var1 = new ArrayList();
        Iterator var2 = this.participants.values().iterator();

        while(var2.hasNext()) {
            Participant var3 = (Participant)var2.next();
            if (var3.role == Role.SURVIVOR && var3.state != null && var3.state.active()) {
                Player var4 = Bukkit.getPlayer(var3.id);
                if (var4 != null) {
                    var1.add(var4);
                }
            }
        }

        return var1;
    }

    public SurvivorState stateOf(UUID var1) {
        Participant var2 = (Participant)this.participants.get(var1);
        return var2 == null ? null : var2.state;
    }

    public boolean isAliveSurvivor(Player var1) {
        Participant var2 = (Participant)this.participants.get(var1.getUniqueId());
        return this.running() && var2 != null && var2.role == Role.SURVIVOR && var2.state != null && var2.state.active();
    }

    public boolean isSlender(Player var1) {
        return this.running() && this.slenderCtl != null && this.slenderCtl.isSlender(var1.getUniqueId());
    }

    public void join(Player var1, Mode var2) {
        if (this.participants.isEmpty()) {
            this.mode = var2;
        }

        this.participants.put(var1.getUniqueId(), new Participant(var1.getUniqueId(), var1.getName()));
        this.hud.show(var1);
        this.teamAdd(var1);
        this.broadcast("player-joined", "player", var1.getName(), "count", String.valueOf(this.size()), "max", String.valueOf(this.cfg.maxPlayers(this.mode.id())));
        this.ensureLoop();
        this.checkCountdown();
    }

    public void leave(UUID var1, LeaveReason var2) {
        boolean var3 = this.state == GameState.PLAYING || this.state == GameState.ESCAPE || this.state == GameState.ENDING;
        Participant var4 = (Participant)this.participants.remove(var1);
        if (var4 != null && this.observer != null && var2 != LeaveReason.RESET && this.running()) {
            this.observer.onLeave(this, var4, var2);
        }
        if (var4 != null && this.hooks != null && var2 != LeaveReason.RESET && this.running() && var4.state != null && var4.state.in()) {
            Player leaving = Bukkit.getPlayer(var1);
            var4.state.alive = false;
            this.hooks.onLeave(this, var1, leaving == null ? null : leaving.getLocation());
        }
        if (var4 != null) {
            this.deaths.stop(var1);
            if (this.scares != null) {
                this.scares.forget(var1);
            }
            this.onRemove.accept(var1);
            Player var5 = Bukkit.getPlayer(var1);
            List var6 = this.online();
            this.flashlights.clear(var1, var6, this.world);
            if (this.slenderCtl != null && this.slenderCtl.isSlender(var1)) {
                this.slenderCtl.cleanup(var5, var6);
            } else if (this.slenderCtl != null && var5 != null) {
                this.slenderCtl.revealTo(var5);
            }

            if (var5 != null) {
                this.atmosphere.forget(var5);
                this.bed.stop(var5);
                this.sky.leave(var5);
                this.lamps.restore(var5);
                this.fresh.forget(var1);
                this.snow.clear(var5);
                this.hud.hide(var5);
                this.teamRemove(var5);
                if (var3 && (var2 == LeaveReason.COMMAND || var2 == LeaveReason.RESET)) {
                    SnapshotStore.resetForGame(var5);
                    // en la noche, al acabar la fase los lleva NightManager a la sala (no a la estación)
                    if (!(var2 == LeaveReason.RESET && this.hooks != null)) {
                        this.hub.backToHub(var5);
                    }
                }
            }

            if (var2 != LeaveReason.RESET) {
                this.broadcast("player-left", "player", var4.name, "count", String.valueOf(this.size()), "max", String.valueOf(this.cfg.maxPlayers(this.mode == null ? "coop" : this.mode.id())));
                if (this.acceptingPlayers()) {
                    this.checkCountdown();
                } else if (this.running()) {
                    if (var4.role == Role.SLENDER) {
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
        } catch (RuntimeException var2) {
            this.plugin.getLogger().log(Level.SEVERE, "Error en la partida " + this.map.id(), var2);
        }

    }

    private void checkCountdown() {
        if (this.mode != null) {
            int var1 = this.size();
            int var2 = this.cfg.minPlayers(this.mode.id());
            int var3 = this.cfg.maxPlayers(this.mode.id());
            if (this.state == GameState.WAITING && var1 >= var2) {
                this.state = GameState.COUNTDOWN;
                this.countdown = var1 >= var3 ? this.cfg.fullCountdownSeconds : this.cfg.countdownSeconds;
                this.broadcast("countdown", "seconds", String.valueOf(this.countdown));
            } else if (this.state == GameState.COUNTDOWN) {
                if (var1 < var2) {
                    this.state = GameState.WAITING;
                    this.broadcast("countdown-cancelled");
                } else if (var1 >= var3) {
                    this.countdown = Math.min(this.countdown, this.cfg.fullCountdownSeconds);
                }
            }

        }
    }

    private void countdownSecond() {
        --this.countdown;
        this.hud.update(this.msg.get("bossbar-countdown", "seconds", String.valueOf(Math.max(0, this.countdown))), (float)Math.max(0, this.countdown) / (float)Math.max(1, this.cfg.countdownSeconds));
        if (this.countdown > 0 && this.countdown <= 5) {
            Iterator var1 = this.online().iterator();

            while(var1.hasNext()) {
                Player var2 = (Player)var1.next();
                Hud.title(var2, this.msg.parse("<dark_red>" + this.countdown + "</dark_red>"), 0, 20, 5);
                var2.playSound(var2.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, SoundCategory.MASTER, 1.0F, 0.6F);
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
        List var1 = this.online();
        if (var1.isEmpty()) {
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
                    () -> this.body, this::floorAround, Mood.of(this.map.id()), this.lamps, this.doors);
            Collections.shuffle(var1, this.random);
            Player var2 = this.mode == Mode.ASIM && var1.size() >= 2 ? (Player)var1.get(0) : null;
            // el tiempo, según los que buscan: cuantos menos, más
            int seekers = var2 != null ? var1.size() - 1 : var1.size();
            this.timeLeft = TimeRules.scaled(this.hooks != null ? this.hooks.timeSeconds(wantPages)
                    : this.cfg.timeLimit(this.mode.id()), seekers, this.cfg.timeByPlayers);
            this.clock = Math.max(0.1, TimeRules.factor(seekers, this.cfg.timeByPlayers));
            int var3 = 0;
            Iterator var4 = var1.iterator();

            while(var4.hasNext()) {
                Player var5 = (Player)var4.next();
                Participant var6 = (Participant)this.participants.get(var5.getUniqueId());
                if (var5 == var2) {
                    var6.role = Role.SLENDER;
                } else {
                    var6.role = Role.SURVIVOR;
                    var6.state = new SurvivorState(var5.getUniqueId(), this.cfg, this.hooks != null ? this.hooks.staticFactor() : 1.0);
                    var5.teleport(this.toLocation((Loc)this.map.spawns().get(var3++ % this.map.spawns().size())));
                    var5.getInventory().clear();
                    var5.getInventory().setItem(0, this.items.make("flashlight"));
                    var5.getInventory().setHeldItemSlot(0);
                    this.flashlights.register(var5.getUniqueId());
                    this.darken(var5);
                    this.fog(var5);
                    var5.setLevel(0);
                    Hud.title(var5, this.msg.get(this.mode == Mode.COOP ? "start-coop" : "start-asim-survivor", "pages", String.valueOf(wantPages)), 10, 70, 20);
                    if (this.hooks != null && this.hooks.startsAsSpectator(var5.getUniqueId())) {
                        var6.state.alive = false;
                        this.flashlights.clear(var5.getUniqueId(), var1, this.world);
                        var5.getInventory().clear();
                        var5.setGameMode(GameMode.SPECTATOR);
                    }
                }
            }

            this.pages.spawnAll(this.world, PageSelector.choose(this.map.pageSpots(), wantPages, this.random));
            this.totalPages = Math.max(1, this.pages.remaining());
            this.batteries.spawn(this.world, PageSelector.choose(this.map.batterySpots(), this.cfg.batteriesPerGame, this.random));
            this.solo = var2 == null ? SoloRules.forPlayers(this.aliveSurvivors().size(), this.cfg.solo) : SoloRules.GROUP;
            if (var2 == null) {
                this.director = new Director(this.cfg, this.voices, this.sight, this.body, this.map, this::kill, this.solo);
            } else {
                this.slenderCtl = new SlenderPlayerController(this.plugin, this.cfg, this.msg, this.items, this.sight, this.body, this.flashlights, this.scares, this.map, this::kill);
                ArrayList var7 = new ArrayList(var1);
                var7.remove(var2);
                var2.getInventory().clear();
                this.slenderCtl.setup(var2, this.farthestSpot(), var7);
                Hud.title(var2, this.msg.get("start-asim-slender"), 10, 70, 20);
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
        hidden.prepare(this.toLocation((Loc) this.map.spawns().get(0)), true);
        Bukkit.getScheduler().runTaskLater(this.plugin, hidden::remove, 200L);
    }

    private Location farthestSpot() {
        Location var1 = this.toLocation((Loc)this.map.spawns().get(0));
        Location var2 = var1;
        double var3 = -1.0;
        Iterator var5 = this.map.pageSpots().iterator();

        while(var5.hasNext()) {
            PageSpot var6 = (PageSpot)var5.next();
            Location var7 = new Location(this.world, (double)var6.pos().x() + 0.5, (double)var6.pos().y(), (double)var6.pos().z() + 0.5);
            double var8 = var7.distance(var1);
            if (var8 > var3) {
                Location var10 = SlenderBody.ground(var7, 2, 4);
                if (var10 != null) {
                    var3 = var8;
                    var2 = var10;
                }
            }
        }

        return var2;
    }

    private void playStep() {
        List var1 = this.online();
        List var2 = this.aliveSurvivors();
        boolean var3 = this.state == GameState.ESCAPE;
        double var4 = this.aggression();
        this.flashlights.tick(var2, var1, this.tick, this.random, (var1x) -> {
            this.msg.send(var1x, "battery-dead");
        });
        if (this.tick % 10L == 0L) {
            this.ambience.lights(this.tick, this.random);
        }
        if (this.tick % MapLamps.EVERY_TICKS == 0L) {
            this.surroundings(var2, var1);
        }

        if (var3 && this.beacon != null) {
            this.beaconStep();
        }

        if (!var3 && this.whisper != null && this.whisper.due(this.tick, this.random)) {
            this.whisperStep();
        }

        boolean var6 = this.body != null && this.body.alive();
        boolean watched = false;
        Iterator var7 = var2.iterator();

        do {
            while(true) {
                Player var8;
                SurvivorState var9;
                do {
                    do {
                        if (!var7.hasNext()) {
                            if (var6) {
                                this.body.animate(watched, this.tick);
                            }
                            this.scares.tickApparitions(this.tick, this.tension(), this.random);
                            if (this.hooks != null) {
                                this.hooks.onTick(this);
                                if (!this.running()) {
                                    return;
                                }
                            }
                            if (this.slenderCtl != null && this.slenderCtl.slender() != null) {
                                Player var15 = Bukkit.getPlayer(this.slenderCtl.slender());
                                if (var15 != null) {
                                    this.slenderCtl.tick(var15, this.aliveSurvivors(), this.pagesCollected, this.tick);
                                }
                            }

                            if (this.tick % 10L == 0L) {
                                if (this.director != null) {
                                    boolean var16 = !var3 && (this.hooks == null || this.hooks.dormantAllowed()) && DirectorMath.dormant(this.pagesCollected, (double)(this.tick - this.startTick) / 20.0);
                                    Director var10000 = this.director;
                                    List var10001 = this.targetableSurvivors();
                                    Function<UUID, SurvivorState> var10002 = this::stateOf;
                                    Flashlights var10003 = this.flashlights;
                                    Objects.requireNonNull(var10003);
                                    var10000.tick(var10001, var10002, var10003::isOn, var4, var16, this.tick, this.random);
                                    if (!this.running()) {
                                        return;
                                    }
                                }

                                var7 = this.aliveSurvivors().iterator();

                                while(var7.hasNext()) {
                                    var8 = (Player)var7.next();
                                    var9 = this.stateOf(var8.getUniqueId());
                                    Component line = this.effects.actionBar(var9, this.flashlights.battery(var8.getUniqueId()), this.flashlights.isOn(var8.getUniqueId()),
                                            this.tick < var9.glitchUntil, this.random);
                                    Component more = this.hooks == null ? null : this.hooks.status(this);
                                    if (more == null && var3 && this.cfg.escapeHint) {
                                        more = this.exitHint(var8);
                                    }
                                    var8.sendActionBar(more == null ? line : line.append(Component.text("   ")).append(more));
                                }
                            }

                            if (this.tick % 20L == 0L) {
                                this.secondStep(var4);
                            }

                            return;
                        }

                        var8 = (Player)var7.next();
                        var9 = this.stateOf(var8.getUniqueId());
                    } while(var9 == null);
                } while(!var9.active());

                this.effects.applyStamina(var8, var9, var8.isSprinting(), 0.1);
                double var10 = var6 && this.body.location().getWorld() == var8.getWorld() ? this.body.location().distance(var8.getLocation()) : 999.0;
                boolean var12 = var6 && this.sight.staticLook(var8, this.body.center(), this.body.head());
                watched |= var12;
                var9.stat.update(0.1, var12, var10, this.hooks != null ? this.hooks.staticRate(var8.getUniqueId()) : 1.0);
                this.effects.applyStatic(var8, var9, var12, this.tick, this.random);
                this.snow.tick(var8, var9, this.tick, this.random);
                this.atmosphere.heartbeat(var8, var9, var10, this.tick);
                if (var9.stat.lethal()) {
                    this.kill(var8, "static");
                    break;
                }

                Location var13 = var8.getLocation();
                if (var3 && this.map.inExit(var13.getX(), var13.getY(), var13.getZ()) && this.whole(var8)) {
                    this.escape(var8);
                    if (!this.running()) {
                        return;
                    }
                } else {
                    boolean var14 = !this.map.inBounds(var13.getX(), var13.getZ()) && !this.map.inExit(var13.getX(), var13.getY(), var13.getZ());
                    if (var14 || var13.getY() < (double)this.map.fallY()) {
                        if (this.lake != null) {
                            this.toShore(var8);
                        } else {
                            this.backToSafety(var8);
                        }
                    } else {
                        if (this.lake != null && LakeCurrent.due(this.tick)) {
                            this.lakeStep(var8, var13);
                        }
                        if (this.lake != null && this.tick % 10L == 0L) {
                            this.mistStep(var8, var13);
                        }
                        if (Rescue.due(this.tick)) {
                            this.footing(var8, var13);
                        }
                    }
                }
            }
        } while(this.running());

    }

    public void lake(dev.two.slender.map.LakeBounds lake) {
        this.lake = lake;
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
        WayOut.Place place = this.rescues && (standing || wet) ? this.wayOut.place(at.getX(), at.getY(), at.getZ()) : WayOut.Place.UNKNOWN;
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
            p.teleport(this.toLocation((Loc) this.map.spawns().get(this.random.nextInt(this.map.spawns().size()))));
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
            p.teleport(this.toLocation((Loc)this.map.spawns().get(this.random.nextInt(this.map.spawns().size()))));
            return;
        }
        p.setFallDistance(0F);
        p.teleport(new Location(this.world, b.get().x() + 0.5, b.get().y(), b.get().z() + 0.5, at.getYaw(), at.getPitch()));
        p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_SPLASH, org.bukkit.SoundCategory.PLAYERS, 0.8F, 0.8F);
        this.msg.send(p, water ? "lago-orilla" : "niebla-vuelta");
        this.lakeCurrent.forget(p.getUniqueId());
    }

    private void secondStep(double var1) {
        if (this.hooks != null) {
            this.hooks.onSecond(this);
            if (!this.running()) {
                return;
            }
        }
        List var3 = this.aliveSurvivors();
        boolean var4 = this.state == GameState.ESCAPE;
        this.scares.tick(var3, this.tension(), var4, this.tick, this.random);
        this.ambience.second(this.aliveSurvivors().stream().filter(p -> !this.scares.quiet(p.getUniqueId(), this.tick)).toList(), this.random);
        Iterator var5 = var3.iterator();

        Player var6;
        while(var5.hasNext()) {
            var6 = (Player)var5.next();
            boolean quiet = this.scares.quiet(var6.getUniqueId(), this.tick);
            this.atmosphere.ambient(var6, this.tension(), quiet, this.tick, this.random);
            this.bed.second(var6, quiet, this.tick);
            if (var4 && this.body != null && this.body.alive()) {
                this.atmosphere.roar(var6, this.body.location(), this.tick, this.random);
            }
        }

        this.sky.second(this.online(), this.dusk(), var4);
        if (this.tick % 200L == 0L) {
            var5 = var3.iterator();

            while(var5.hasNext()) {
                var6 = (Player)var5.next();
                this.darken(var6);
                this.fog(var6);
            }
        }

        if (var1 >= 4.0 && this.random.nextDouble() < 0.004166666666666667) {
            var5 = var3.iterator();

            while(var5.hasNext()) {
                var6 = (Player)var5.next();
                this.flashlights.disable(var6.getUniqueId(), this.tick + 100L);
                var6.playSound(var6.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 0.8F, 0.5F);
            }
        }

        int gone = this.hooks != null && this.hooks.clockStopped(this) ? 0 : 1;
        if (!var4) {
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

    private double aggression() {
        // el enfado va al ritmo del reloj: si a uno solo se le da ×1,5 de tiempo, tarda ×1,5 en enfadarse (1.17)
        double secs = (double)(this.tick - this.lastPageTick) / 20.0 / this.clock;
        boolean escape = this.state == GameState.ESCAPE;
        return this.hooks != null ? this.hooks.aggression(this.pagesCollected, this.totalPages, secs, escape, this.solo)
                : DirectorMath.aggression(this.pagesCollected, secs, escape, this.solo, this.cfg.angerSeconds);
    }

    private boolean whole(Player p) {
        return this.hooks == null || this.hooks.whole(this, p);
    }

    public void interactFrame(Player var1, Entity var2) {
        if (this.isAliveSurvivor(var1) && this.whole(var1)) {
            if (!this.scares.onFakePage(var1, var2, this.random)) {
                if (this.pages.isPage(var2)) {
                    if (this.cfg.lampsGoOut) {
                        // aquí ya se ha buscado: las lámparas de alrededor no vuelven
                        this.lightsOut(var2.getLocation(), MapLamps.PAGE, Long.MAX_VALUE);
                    }
                    this.pages.collect(var2);
                    ++this.pagesCollected;
                    this.lastPageTick = this.tick;
                    if (this.whisper != null) {
                        this.whisper.pageFound(this.tick);
                    }
                    ++this.stateOf(var1.getUniqueId()).pages;
                    if (this.phrases == null) {
                        this.phrases = new PhraseDeck(this.map.ambience().phrasesOr(this.cfg.pagePhrases), this.random);
                    }
                    String var4 = this.phrases.next();
                    Iterator var5 = this.online().iterator();

                    Player var6;
                    while(var5.hasNext()) {
                        var6 = (Player)var5.next();
                        Hud.title(var6, this.msg.get("page-title", "phrase", var4), 5, 40, 15);
                        var6.playSound(var6.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, SoundCategory.MASTER, 1.0F, 0.7F);
                        this.atmosphere.pageTaken(var6);
                        var6.setLevel(this.pagesCollected);
                    }

                    this.broadcast("page-collected", "player", var1.getName(), "pages", String.valueOf(this.pagesCollected), "total", String.valueOf(this.totalPages));
                    this.aliveSurvivors().forEach(this::fog);

                    long read = this.readAloud(var4);
                    if (this.pagesCollected >= this.totalPages) {
                        this.startEscape(read);
                    } else {
                        this.scares.onPage(var1, this.pagesCollected, this.totalPages, this.tick, this.random);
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

    public void pickupBattery(Player var1, Item var2) {
        if (this.batteries.isBattery(var2) && this.isAliveSurvivor(var1)) {
            this.batteries.remove(var2);
            this.flashlights.charge(var1.getUniqueId(), this.cfg.batteryCharge);
            var1.playSound(var1.getLocation(), Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.8F, 1.2F);
            var1.sendActionBar((Component)this.msg.get("battery-picked", "battery", String.valueOf((int)this.flashlights.battery(var1.getUniqueId()))));
        }
    }

    public void toggleFlashlight(Player var1) {
        if (this.isAliveSurvivor(var1)) {
            this.flashlights.toggle(var1);
        }

    }

    public void useAbility(Player var1, String var2) {
        if (this.isSlender(var1)) {
            this.slenderCtl.use(var1, var2, this.aliveSurvivors(), this.pagesCollected, this.tick, this.random);
        }

    }

    public void slenderHit(Player var1, Player var2) {
        if (this.isSlender(var1) && this.isAliveSurvivor(var2)) {
            this.slenderCtl.tryGrab(var1, var2, this.pagesCollected, this.tick);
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
        // en solitario, unos segundos sin Slender para orientarse y echar a correr
        if (this.director != null && this.solo.escapeGraceSeconds() > 0) {
            this.director.banish(this.tick + 20L * this.solo.escapeGraceSeconds());
        }
        this.escapeTotal = TimeRules.scaled(EscapeTime.seconds(this.cfg.escapeSeconds, this.map.farthestPageFromExit(),
                this.longestWalk()), this.aliveSurvivors().size(), this.cfg.timeByPlayers);
        this.escapeLeft = this.escapeTotal;
        Iterator var1 = this.map.gate().iterator();

        while(var1.hasNext()) {
            BlockPos var2 = (BlockPos)var1.next();
            org.bukkit.block.Block cell = this.world.getBlockAt(var2.x(), var2.y(), var2.z());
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

    private void escape(Player var1) {
        SurvivorState var2 = this.stateOf(var1.getUniqueId());
        if (this.hooks != null) {
            this.hooks.onEscape(this, var1);
        }
        var2.escaped = true;
        if (this.observer != null) {
            this.observer.onEscape(this, var1.getUniqueId());
        }
        this.escapes.escaped(var1.getUniqueId());
        this.scares.forget(var1.getUniqueId());
        this.hush(var1);
        var1.setGameMode(GameMode.SPECTATOR);
        this.broadcast("escaped", "player", var1.getName());
        this.checkEnd();
    }

    public void kill(Player var1, String var2) {
        SurvivorState var3 = this.stateOf(var1.getUniqueId());
        // la fase puede encargarse, y esta vez no muere
        if (var3 != null && var3.active() && this.running() && (this.hooks == null || !this.hooks.onCaught(this, var1))) {
            var3.alive = false;
            if (this.observer != null) {
                this.observer.onDeath(this, var1.getUniqueId());
            }
            this.scares.forget(var1.getUniqueId());
            this.hush(var1);
            this.causes.merge("static".equals(var2) ? "estática" : "atrapado", 1, Integer::sum);
            List<Entity> hidden = new ArrayList<>();
            Entity corpse = this.spawnCorpse(var1);
            if (corpse != null) {
                hidden.add(corpse);
            }
            if (this.hooks != null) {
                this.hooks.onKill(this, var1);
            }
            this.showDeath(var1, hidden, () -> this.msg.send(var1, "spectating"));
            this.broadcast("died", "player", var1.getName());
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

    private Entity spawnCorpse(Player var1) {
        try {
            Location var2 = var1.getLocation();
            var2.setPitch(0.0F);
            Mannequin var3 = (Mannequin)this.world.spawn(var2, Mannequin.class, (var1x) -> {
                var1x.setProfile(ResolvableProfile.resolvableProfile(var1.getPlayerProfile()));
                var1x.setImmovable(true);
                var1x.setInvulnerable(true);
                var1x.setPersistent(false);
                var1x.setSilent(true);
                var1x.setDescription(Component.empty());
                var1x.setPose(Mannequin.validPoses().contains(Pose.SLEEPING) ? Pose.SLEEPING : Pose.SWIMMING, true);
                var1x.getScoreboardTags().add("slender_body");
            });
            this.corpses.add(var3);
            return var3;
        } catch (RuntimeException var4) {
            this.plugin.getLogger().fine("Sin cadáver: " + var4.getMessage());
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
        if (this.running()) {
            Iterator var1 = this.participants.values().iterator();

            Participant var2;
            do {
                if (!var1.hasNext()) {
                    this.end(this.outcome());
                    return;
                }

                var2 = (Participant)var1.next();
            } while(var2.role != Role.SURVIVOR || var2.state == null || !var2.state.in() || Bukkit.getPlayer(var2.id) == null);

        }
    }

    public void end(Winner var1) {
        if (this.running()) {
            this.state = GameState.ENDING;
            this.endLeft = this.cfg.endSeconds;
            if (this.hooks != null) {
                this.hooks.onEnd(this);
            }
            Msg var10000 = this.msg;
            String var10001;
            switch (var1.ordinal()) {
                case 0 -> var10001 = "win-survivors";
                case 1 -> var10001 = "win-slender";
                case 2 -> var10001 = "lose-coop";
                default -> throw new MatchException((String)null, (Throwable)null);
            }

            Component var2 = var10000.get(var10001);
            ArrayList var3 = new ArrayList();
            Iterator var4 = this.participants.values().iterator();

            while(var4.hasNext()) {
                Participant var5 = (Participant)var4.next();
                if (var5.role == Role.SURVIVOR && var5.state != null) {
                    var3.add(this.msg.get(var5.state.escaped ? "result-escaped" : "result-dead", "player", var5.name));
                }
            }

            var4 = this.online().iterator();

            while(var4.hasNext()) {
                Player var6 = (Player)var4.next();
                this.deaths.after(var6, () -> {
                    Hud.title(var6, var2, 10, 80, 20);
                    var6.sendMessage((Component)var2);
                    for (Object line : var3) {
                        var6.sendMessage((Component)line);
                    }
                });
            }

            this.hud.update(var2, 1.0F);
            this.plugin.getLogger().info("Partida " + this.map.id() + ": " + var1 + " en " + mmss((int) ((this.tick - this.startTick) / 20))
                    + ", jugadores " + var3.size() + ", páginas " + this.pagesCollected + "/" + this.totalPages + ", muertes "
                    + this.causes + ", sustos (salidos/vistos) " + this.scares.summary() + ".");
            this.scares.clear();
            if (this.observer != null) {
                this.observer.onEnd(this, var1, this.stopping);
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
        Iterator var1 = (new ArrayList(this.participants.keySet())).iterator();

        while(var1.hasNext()) {
            UUID var2 = (UUID)var1.next();
            this.leave(var2, LeaveReason.RESET);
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
            } catch (IllegalStateException var3) {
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

    /** Sitios de las páginas que quedan por coger (Mapa del Merodeador). */
    public List<dev.two.slender.map.BlockPos> remainingPageSpots() {
        return this.pages.activeSpots().stream().map(dev.two.slender.map.PageSpot::pos).toList();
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

    private void holdChunks(boolean var1) {
        Iterator var2 = ChunkArea.chunks(this.map.min().x(), this.map.min().z(), this.map.max().x(), this.map.max().z()).iterator();

        while(var2.hasNext()) {
            int[] var3 = (int[])var2.next();
            if (var1) {
                this.world.addPluginChunkTicket(var3[0], var3[1], this.plugin);
            } else {
                this.world.removePluginChunkTicket(var3[0], var3[1], this.plugin);
            }
        }

    }

    private void cleanupWorld() {
        List var1 = this.online();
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

        this.flashlights.clearAll(var1, this.world);
        Iterator var2 = this.corpses.iterator();

        while(var2.hasNext()) {
            Entity var3 = (Entity)var2.next();
            var3.remove();
        }

        this.corpses.clear();
        BlockData var5 = Bukkit.createBlockData(this.map.gateBlock());
        Iterator var6 = this.map.gate().iterator();

        while(var6.hasNext()) {
            BlockPos var4 = (BlockPos)var6.next();
            org.bukkit.block.Block cell = this.world.getBlockAt(var4.x(), var4.y(), var4.z());
            BlockData closed = var5.clone();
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

    private void teamAdd(Player var1) {
        if (this.team == null) {
            Scoreboard var2 = Bukkit.getScoreboardManager().getMainScoreboard();
            String var3 = "slender_" + this.map.id();
            this.team = var2.getTeam(var3);
            if (this.team == null) {
                this.team = var2.registerNewTeam(var3);
            }

            this.team.setOption(Option.NAME_TAG_VISIBILITY, OptionStatus.NEVER);
            this.team.setOption(Option.COLLISION_RULE, OptionStatus.NEVER);
        }

        this.team.addEntry(var1.getName());
    }

    private void teamRemove(Player var1) {
        if (this.team != null) {
            this.team.removeEntry(var1.getName());
        }

    }

    private void broadcast(String var1, String... var2) {
        Component var3 = this.msg.prefixed(var1, var2);
        Iterator var4 = this.online().iterator();

        while(var4.hasNext()) {
            Player var5 = (Player)var4.next();
            this.deaths.after(var5, () -> var5.sendMessage((Component)var3));
        }

    }

    private Location toLocation(Loc var1) {
        return new Location(this.world, var1.x(), var1.y(), var1.z(), var1.yaw(), 0.0F);
    }

    private List<PageSpot> freePageSpots() {
        Set var1 = this.pages.activeSpots();
        return this.map.pageSpots().stream().filter((var1x) -> {
            return !var1.contains(var1x);
        }).toList();
    }

    private static String mmss(int var0) {
        var0 = Math.max(0, var0);
        return String.format("%d:%02d", var0 / 60, var0 % 60);
    }

    public static enum Winner {
        SURVIVORS,
        SLENDER,
        NOBODY;
    }
}
