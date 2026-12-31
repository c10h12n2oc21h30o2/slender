package dev.two.slender.map;

import org.bukkit.Chunk;
import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.hub.HubBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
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
            int radius = mapBuilder.radius();
            BlockQueue q = new BlockQueue();
            Builder b = new Builder(q, originOf.x(), originOf.y(), originOf.z(), new Random(n));
            Zone box = mapBuilder.clearBox();
            b.clear(box.min().x(), box.min().y(), box.min().z(), box.max().x(), box.max().y(), box.max().z());
            ArenaMap map = mapBuilder.build(b, world.getName(), n);
            this.buildingMap = id;
            this.run(mapBuilder.displayName(), originOf, radius, q, world, sender, () -> {
                this.store.save(map);
                this.maps.put(map.id(), map);
            }, after);
        }
    }

    public void buildHub(World world, CommandSender sender, Consumer<Hub> done, Runnable after) {
        if (this.building == null) {
            BlockPos origin = HubBuilder.ORIGIN;
            byte x2 = 41;
            BlockQueue q = new BlockQueue();
            Builder x1 = new Builder(q, origin.x(), origin.y(), origin.z(), new Random(1313L));
            x1.clear(-x2, -12, -x2, x2, 60, x2);
            Hub hub = HubBuilder.build(x1, world.getName());
            this.buildingMap = null;
            this.run(this.msg.raw("hub-name"), origin, x2, q, world, sender, () -> {
                done.accept(hub);
            }, after);
        }
    }

    private void run(String id, BlockPos origin, int seed, BlockQueue queue, World world, CommandSender sender, Runnable done, Runnable after) {
        this.building = id;
        this.msg.send(sender, "build-start", "map", id);
        int n = origin.x() - seed >> 4;
        int n2 = origin.x() + seed >> 4;
        int n3 = origin.z() - seed >> 4;
        int n4 = origin.z() + seed >> 4;
        ArrayList<CompletableFuture<Chunk>> out = new ArrayList<>();

        for(int i = n; i <= n2; ++i) {
            for(int j = n3; j <= n4; ++j) {
                out.add(world.getChunkAtAsync(i, j));
                world.addPluginChunkTicket(i, j, this.plugin);
            }
        }

        CompletableFuture.allOf(out.toArray(new CompletableFuture[0])).whenComplete((ignoredA, ignoredB) -> {
            Bukkit.getScheduler().runTask(this.plugin, () -> {
                long budgetNanos = (long)this.cfg.buildMaxMsPerTick * 1000000L;
                int[] ticks = new int[]{0};
                this.task = Bukkit.getScheduler().runTaskTimer(this.plugin, () -> {
                    boolean tick = queue.tick(world, this.cfg.buildMaxBlocksPerTick, budgetNanos);
                    if (++ticks[0] % 100 == 0 && !tick) {
                        this.msg.send(sender, "build-progress", "map", id, "percent", String.valueOf((int)(queue.progress() * 100.0)));
                    }

                    if (tick) {
                        this.task.cancel();
                        this.task = null;

                        for(int i = n; i <= n2; ++i) {
                            for(int j = n3; j <= n4; ++j) {
                                world.removePluginChunkTicket(i, j, this.plugin);
                            }
                        }

                        done.run();
                        this.building = null;
                        this.msg.send(sender, "build-done", "map", id);
                        after.run();
                    }

                }, 1L, 1L);
            });
        });
    }

    public void cancel() {
        if (this.task != null) {
            this.task.cancel();
        }

        this.task = null;
        this.building = null;
    }
}
