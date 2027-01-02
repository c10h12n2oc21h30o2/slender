package dev.two.slender.map;

import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.hub.Garita;
import dev.two.slender.hub.HubBuilder;
import dev.two.slender.hub.Sala;
import dev.two.slender.night.NightStory;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public final class BuildManager {
    private final Plugin plugin;
    private final SlenderConfig cfg;
    private final Msg msg;
    private final MapStore store;
    private final Map<String, ArenaMap> maps;
    private final Map<String, MapBuilder> builders = new LinkedHashMap<>();
    private BukkitTask task;
    private Terrain terrain;
    private String building;
    /** El mapa que se está construyendo; null si es el vestíbulo o no hay obra. */
    private String buildingMap;

    public BuildManager(Plugin plugin, SlenderConfig cfg, Msg msg, MapStore store, Map<String, ArenaMap> maps, List<MapBuilder> mapBuilders) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.msg = msg;
        this.store = store;
        this.maps = maps;
        for (MapBuilder mapBuilder : mapBuilders) {
            this.builders.put(mapBuilder.id(), mapBuilder);
        }

    }

    public Collection<MapBuilder> builders() {
        return this.builders.values();
    }

    public Optional<MapBuilder> builder(String id) {
        return Optional.ofNullable(this.builders.get(id));
    }

    public boolean isBuilding() {
        return this.building != null;
    }

    /** ¿Se está construyendo ese mapa? Entonces no se entra: la partida se quedaría con el mapa viejo (1.22). */
    public boolean isBuilding(String id) {
        return this.building != null && id.equals(this.buildingMap);
    }

    public BlockPos originOf(String id) {
        int indexOf = (new ArrayList<>(this.builders.keySet())).indexOf(id);
        MapBuilder b = this.builders.get(id);
        return b != null ? b.origin(Math.max(0, indexOf)) : new BlockPos(Math.max(0, indexOf) * 2000, 64, 0);
    }

    public void build(String id, World world, CommandSender sender, Runnable after) {
        MapBuilder mapBuilder = this.builders.get(id);
        if (mapBuilder != null && this.building == null) {
            BlockPos originOf = this.originOf(id);
            long n = (long)id.hashCode() * 31L + 1234L;
            String worldName = world.getName();
            this.buildingMap = id;
            this.run(mapBuilder.displayName(), originOf, mapBuilder.radius(), world, sender, q -> {
                Builder b = new Builder(q, originOf.x(), originOf.y(), originOf.z(), new Random(n));
                Zone box = mapBuilder.clearBox();
                b.clear(box.min().x(), box.min().y(), box.min().z(), box.max().x(), box.max().y(), box.max().z());
                return mapBuilder.build(b, worldName, n);
            }, map -> {
                this.store.save(map);
                this.maps.put(map.id(), map);
            }, after);
        }
    }

    public void buildHub(World world, CommandSender sender, Consumer<Hub> done, Runnable after) {
        if (this.building == null) {
            BlockPos origin = HubBuilder.ORIGIN;
            int radius = 41;
            String worldName = world.getName();
            this.buildingMap = null;
            this.run(this.msg.raw("hub-name"), origin, radius, world, sender, q -> {
                Builder b = new Builder(q, origin.x(), origin.y(), origin.z(), new Random(1313L));
                b.clear(-radius, -12, -radius, radius, 60, radius);
                return HubBuilder.build(b, worldName);
            }, done, after);
        }
    }

    /** La garita de Xosé, donde se espera en la noche del instituto: va en su propia caja, así que la estación no se toca. */
    public void buildGarita(World world, CommandSender sender, Runnable after) {
        if (this.building == null) {
            BlockPos origin = NightStory.INSTITUTO.room();
            this.buildingMap = null;
            this.run(this.msg.raw("garita-nombre"), origin, Sala.box().max().z() + 2, world, sender, q -> {
                Builder b = new Builder(q, origin.x(), origin.y(), origin.z(), new Random(1958L));
                Zone box = Sala.box();
                b.clear(box.min().x() - 2, box.min().y() - 2, box.min().z() - 2, box.max().x() + 2, box.max().y() + 2, box.max().z() + 2);
                Garita.build(b);
                return origin;
            }, built -> {
            }, after);
        }
    }

    /**
     * Una obra: el plano se dibuja aparte (en un mapa grande son varios segundos) mientras llega el terreno, y luego el servidor solo
     * coloca bloques, unos pocos por tick.
     */
    private <T> void run(String name, BlockPos origin, int radius, World world, CommandSender sender, Function<BlockQueue, T> draw, Consumer<T> done, Runnable after) {
        this.building = name;
        this.msg.send(sender, "build-start", "map", name);
        BlockQueue queue = new BlockQueue();
        Terrain ground = new Terrain(world, this.plugin, origin, radius);
        this.terrain = ground;
        ground.hold().thenCombine(CompletableFuture.supplyAsync(() -> draw.apply(queue)), (held, drawn) -> drawn).whenComplete((drawn, error) ->
                Bukkit.getScheduler().runTask(this.plugin, () -> {
            if (this.terrain != ground) {
                return;   // la cancelaron mientras tanto
            }
            if (error != null) {
                this.plugin.getLogger().log(Level.SEVERE, "No se ha podido generar " + name, error);
                this.cancel();
                this.msg.send(sender, "build-failed", "map", name);
                return;
            }
            this.place(name, queue, world, sender, () -> {
                done.accept(drawn);
                this.cancel();
                this.msg.send(sender, "build-done", "map", name);
                after.run();
            });
        }));
    }

    private void place(String name, BlockQueue queue, World world, CommandSender sender, Runnable done) {
        long budgetNanos = (long)this.cfg.buildMaxMsPerTick * 1000000L;
        int[] ticks = new int[]{0};
        this.task = Bukkit.getScheduler().runTaskTimer(this.plugin, () -> {
            boolean finished = queue.tick(world, this.cfg.buildMaxBlocksPerTick, budgetNanos);
            if (++ticks[0] % 100 == 0 && !finished) {
                this.msg.send(sender, "build-progress", "map", name, "percent", String.valueOf((int)(queue.progress() * 100.0)));
            }
            if (finished) {
                done.run();
            }
        }, 1L, 1L);
    }

    /** Para la obra, si la hay, y suelta su terreno. */
    public void cancel() {
        if (this.task != null) {
            this.task.cancel();
        }
        if (this.terrain != null) {
            this.terrain.release();
        }
        this.task = null;
        this.terrain = null;
        this.building = null;
    }
}
