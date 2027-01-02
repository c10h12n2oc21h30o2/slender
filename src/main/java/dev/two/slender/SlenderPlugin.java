package dev.two.slender;

import dev.two.slender.command.SlenderCommand;
import dev.two.slender.config.ConfigMigration;
import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.game.GameManager;
import dev.two.slender.game.Items;
import dev.two.slender.game.Packs;
import dev.two.slender.game.Voices;
import dev.two.slender.hub.HubManager;
import dev.two.slender.listener.GameListener;
import dev.two.slender.listener.ProtectionListener;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.BuildManager;
import dev.two.slender.map.MapBuilder;
import dev.two.slender.map.MapCatalog;
import dev.two.slender.map.MapStore;
import dev.two.slender.map.builders.asylum.AsylumBuilder;
import dev.two.slender.map.builders.cornfield.CornfieldBuilder;
import dev.two.slender.map.builders.forest.ForestBuilder;
import dev.two.slender.map.builders.instituto.InstitutoBuilder;
import dev.two.slender.map.builders.instituto.InstitutoSections;
import dev.two.slender.player.SnapshotStore;
import dev.two.slender.ui.MenuGui;
import dev.two.slender.world.VoidGenerator;
import dev.two.slender.world.WorldSetup;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

public final class SlenderPlugin extends JavaPlugin {
    private SlenderConfig cfg;
    private Msg msg;
    private Items items;
    private SnapshotStore snapshots;
    private MapStore mapStore;
    private final Map<String, ArenaMap> maps = new LinkedHashMap<>();
    private BuildManager builds;
    private Packs packs;
    private GameManager games;
    private MenuGui menu;
    private HubManager hub;
    private dev.two.slender.night.NightManager night;
    // Integración con TwoEconomy: diario de partidas, estadísticas y cosméticos. Se crean una vez (no en cada recarga).
    private java.util.concurrent.ExecutorService journalIo;
    private dev.two.slender.stats.MatchJournal journal;
    private dev.two.slender.stats.MatchRecorder recorder;
    private dev.two.slender.cosmetics.HubCosmetics cosmetics;

    public void onEnable() {
        this.saveDefaultConfig();
        this.startIntegration();
        this.snapshots = new SnapshotStore(new File(this.getDataFolder(), "snapshots"), this.getLogger());
        this.mapStore = new MapStore(new File(this.getDataFolder(), "maps"), this.getLogger());
        this.packs = new Packs(this, this::cfg, this::msg);
        this.loadAll();
        this.packs.start();
        this.getServer().getPluginManager().registerEvents(this.packs, this);
        this.getServer().getPluginManager().registerEvents(new GameListener(this), this);
        this.getServer().getPluginManager().registerEvents(new ProtectionListener(this), this);
        SlenderCommand slenderCommand = new SlenderCommand(this);
        PluginCommand slender = Objects.requireNonNull(this.getCommand("slender"));
        slender.setExecutor(slenderCommand);
        slender.setTabCompleter(slenderCommand);
        this.getServer().getScheduler().runTask(this, (Runnable)(() -> {
            WorldSetup.ensure(this, this.cfg.world);
            for (Player online : this.getServer().getOnlinePlayers()) {
                if (this.snapshots.has(online.getUniqueId())) {
                    this.snapshots.restore(online, true);
                }
            }

        }));
    }

    private void loadAll() {
        this.reloadConfig();
        if (ConfigMigration.migrate(this.getConfig())) {
            this.getLogger().info("config.yml actualizado a la versión " + ConfigMigration.VERSION + ".");
        }

        this.getConfig().options().copyDefaults(true);
        this.saveConfig();
        this.cfg = new SlenderConfig(this.getConfig());
        this.msg = new Msg(this.getConfig().getConfigurationSection("messages"));
        this.items = new Items(this, this.msg);
        this.maps.clear();
        this.maps.putAll(this.mapStore.loadAll());
        this.builds = new BuildManager(this, this.cfg, this.msg, this.mapStore, this.maps, this.builders());
        this.hub = new HubManager(this, this.mapStore);
        this.games = new GameManager(this, this.cfg, this.msg, new Voices(this.packs::has, this.cfg.packVoices), this.items, this.hub, this.maps, () -> {
            return Bukkit.getWorld(this.cfg.world);
        });
        this.games.observer(this.recorder);
        this.menu = new MenuGui(this);
        this.hub.start();
        this.night = new dev.two.slender.night.NightManager(this,
                new dev.two.slender.night.NightStore(new File(this.getDataFolder(), "noches"), this.getLogger()));
        this.night.start();
    }

    /** Todo lo que se sabe construir. Lo nuevo, al final: el sitio de los cuatro primeros sale de su puesto en la lista. */
    private List<MapBuilder> builders() {
        List<MapBuilder> out = new java.util.ArrayList<>(List.of(new ForestBuilder(), new AsylumBuilder(), new CornfieldBuilder(), new InstitutoBuilder()));
        out.addAll(dev.two.slender.map.builders.hogwarts.HogwartsMaps.safely(
                () -> dev.two.slender.map.builders.hogwarts.HogwartsMaps.all(this.cfg.ambientLight), this.getLogger()));
        out.addAll(MapCatalog.safely("La Noche del instituto", InstitutoSections::all, this.getLogger()));
        return out;
    }

    public void reloadAll() {
        this.night.shutdown();
        this.games.shutdown();
        this.hub.shutdown();
        this.builds.cancel();
        this.loadAll();
        this.packs.again();
        WorldSetup.ensure(this, this.cfg.world);
    }

    public void onDisable() {
        if (this.night != null) {
            this.night.shutdown();
        }

        if (this.games != null) {
            this.games.shutdown();
        }

        if (this.hub != null) {
            this.hub.shutdown();
        }

        if (this.builds != null) {
            this.builds.cancel();
        }

        this.stopIntegration();
    }

    // ------------------------------------------------------------------ integración con TwoEconomy

    private void startIntegration() {
        this.journalIo = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Slender-Registro");
            t.setDaemon(true);
            return t;
        });
        java.util.concurrent.Executor main = r -> {
            if (this.isEnabled()) {
                this.getServer().getScheduler().runTask(this, r);
            }
        };
        this.journal = new dev.two.slender.stats.MatchJournal(
                new File(this.getDataFolder(), "registro/partidas.jsonl").toPath(), this.journalIo, main, this.getLogger());
        this.cosmetics = new dev.two.slender.cosmetics.HubCosmetics(this);
        this.recorder = new dev.two.slender.stats.MatchRecorder(this.journal, this.getLogger(),
                () -> this.getConfig().getBoolean("integracion.registro", true), r -> {
                    this.getServer().getPluginManager().callEvent(new dev.two.slender.api.SlenderMatchEndEvent(
                            dev.two.slender.api.MatchMaps.of(r, this.journal.journalId())));
                    this.cosmetics.matchEnded(r);
                }, id -> this.cosmetics.escaped(id));
        this.journal.load(() -> this.getLogger().info("Diario de partidas listo: " + this.journal.size() + " partida(s)."));
        this.cosmetics.start();
    }

    private void stopIntegration() {
        if (this.cosmetics != null) {
            this.cosmetics.shutdown();
        }
        if (this.journalIo != null) {
            // Las partidas cortadas por el apagado se acaban de escribir (como anuladas) antes de salir.
            this.journalIo.shutdown();
            try {
                if (!this.journalIo.awaitTermination(3, java.util.concurrent.TimeUnit.SECONDS)) {
                    this.getLogger().warning("El diario de partidas no terminó de escribirse a tiempo.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public dev.two.slender.stats.MatchRecorder recorder() {
        return this.recorder;
    }

    public dev.two.slender.cosmetics.HubCosmetics cosmetics() {
        return this.cosmetics;
    }

    /** API pública de solo lectura, versión 1 (la misma forma que la de URSSZombies). */
    public int progressApiVersion() {
        return dev.two.slender.api.ProgressSnapshots.SCHEMA_VERSION;
    }

    /**
     * Las estadísticas de un jugador, sacadas del diario de partidas terminadas (no de la partida en curso). Si el diario
     * no está disponible falla: quien llame debe tomarlo como «desconocido», nunca como cero.
     */
    public java.util.concurrent.CompletableFuture<Map<String, Long>> progressSnapshot(java.util.UUID playerId) {
        if (playerId == null) {
            return java.util.concurrent.CompletableFuture.failedFuture(new IllegalArgumentException("playerId null"));
        }
        dev.two.slender.stats.MatchJournal j = this.journal;
        if (!this.isEnabled() || j == null || !j.ready()) {
            return java.util.concurrent.CompletableFuture.failedFuture(
                    new java.util.concurrent.RejectedExecutionException("Diario de Slender no disponible"));
        }
        try {
            List<String> maps = this.catalog();
            return java.util.concurrent.CompletableFuture.completedFuture(
                    j.withTotals(playerId, t -> dev.two.slender.api.ProgressSnapshots.of(t, maps)));
        } catch (RuntimeException e) {
            return java.util.concurrent.CompletableFuture.failedFuture(e);
        }
    }

    public int matchApiVersion() {
        return dev.two.slender.api.MatchMaps.SCHEMA_VERSION;
    }

    /** Las partidas del diario con secuencia mayor que {@code afterSeq}, en orden (como mucho 200 por llamada). */
    public java.util.concurrent.CompletableFuture<List<Map<String, Object>>> finishedMatches(long afterSeq, int limit) {
        dev.two.slender.stats.MatchJournal j = this.journal;
        if (!this.isEnabled() || j == null || !j.ready()) {
            return java.util.concurrent.CompletableFuture.failedFuture(
                    new java.util.concurrent.RejectedExecutionException("Diario de Slender no disponible"));
        }
        String id = j.journalId();
        return java.util.concurrent.CompletableFuture.completedFuture(j.after(Math.max(0, afterSeq), limit).stream()
                .map(r -> dev.two.slender.api.MatchMaps.of(r, id)).toList());
    }

    public ChunkGenerator getDefaultWorldGenerator(String world, String id) {
        return new VoidGenerator();
    }

    public SlenderConfig cfg() {
        return this.cfg;
    }

    public Msg msg() {
        return this.msg;
    }

    public Items items() {
        return this.items;
    }

    public SnapshotStore snapshots() {
        return this.snapshots;
    }

    public BuildManager builds() {
        return this.builds;
    }

    public Packs packs() {
        return this.packs;
    }

    public GameManager games() {
        return this.games;
    }

    public Map<String, ArenaMap> maps() {
        return this.maps;
    }

    public MenuGui menu() {
        return this.menu;
    }

    public dev.two.slender.night.NightManager night() {
        return this.night;
    }

    public HubManager hub() {
        return this.hub;
    }

    public MapStore mapStore() {
        return this.mapStore;
    }

    public List<String> catalog() {
        return MapCatalog.offered(this.builds.builders().stream().map(MapBuilder::id).toList(), this.maps.keySet(), InstitutoSections.IDS);
    }

    public World world() {
        return Bukkit.getWorld(this.cfg.world);
    }
}
