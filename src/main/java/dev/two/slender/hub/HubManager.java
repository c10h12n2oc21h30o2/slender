package dev.two.slender.hub;

import dev.two.slender.SlenderPlugin;
import dev.two.slender.game.Game;
import dev.two.slender.game.HubAccess;
import dev.two.slender.logic.DoorTracker;
import dev.two.slender.logic.HubFog;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Hub;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapStore;
import dev.two.slender.player.RestoreMode;
import dev.two.slender.player.SnapshotStore;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

public final class HubManager implements HubAccess {
    private final SlenderPlugin plugin;
    private final MapStore store;
    private final Set<UUID> inside = new LinkedHashSet<>();
    private final DoorTracker doors = new DoorTracker();
    private final Map<UUID, ItemStack[]> leaving = new HashMap<>();
    private Hub hub;
    private BukkitTask task;
    private final Random mistRandom = new Random();

    public HubManager(SlenderPlugin plugin, MapStore store) {
        this.plugin = plugin;
        this.store = store;
        this.hub = store.loadHub().orElse(null);
    }

    public Optional<Hub> hub() {
        return Optional.ofNullable(this.hub);
    }

    public boolean inside(UUID id) {
        return this.inside.contains(id);
    }

    public int size() {
        return this.inside.size();
    }

    public void setHub(Hub hub) {
        this.hub = hub;
        this.store.saveHub(hub);
    }

    /** Un mapa recién construido abre su arco de la estación, si no tenía ya su puerta (1.22). */
    public void open(String map) {
        if (this.hub != null) {
            Hub open = HubBuilder.opened(this.hub, map);
            if (!open.equals(this.hub)) {
                this.setHub(open);
                this.plugin.getLogger().info("Abierta la puerta de " + map + " en la estación.");
            }
        }
    }

    public void start() {
        if (this.task == null) {
            this.task = Bukkit.getScheduler().runTaskTimer(this.plugin, (Runnable)(this::tick), 20L, 10L);
        }

    }

    private Location spawn() {
        if (this.hub == null) {
            return null;
        } else {
            World world = Bukkit.getWorld(this.hub.world());
            if (world == null) {
                return null;
            } else {
                Loc spawn = this.hub.spawn();
                return new Location(world, spawn.x(), spawn.y(), spawn.z(), spawn.yaw(), 0.0F);
            }
        }
    }

    public boolean enter(Player to) {
        UUID id = to.getUniqueId();
        if (this.inside.contains(id)) {
            return true;
        } else {
            Location spawn = this.spawn();
            if (spawn == null) {
                this.plugin.msg().send(to, "hub-missing");
                return false;
            } else {
                SnapshotStore snapshots = this.plugin.snapshots();
                boolean first = !snapshots.has(id);
                if (first) {
                    snapshots.save(id, snapshots.capture(to));
                }

                this.inside.add(id);
                if (to.teleport(spawn) && to.getWorld().equals(spawn.getWorld())) {
                    this.doors.forget(id);
                    this.prepare(to);
                    this.plugin.msg().send(to, "hub-welcome");
                    this.plugin.cosmetics().entered(to);
                    return true;
                } else {
                    this.inside.remove(id);
                    if (first) {
                        snapshots.delete(id);
                    }

                    this.plugin.msg().send(to, "hub-tp-failed");
                    return false;
                }
            }
        }
    }

    public void join(Player to, String id, String usual) {
        if (this.enter(to)) {
            this.plugin.games().join(to, id, usual);
        }

    }

    private void prepare(Player p) {
        SnapshotStore.resetForGame(p);
        this.plugin.snapshots().load(p.getUniqueId()).ifPresent((s) -> {
            SnapshotStore.applyView(p, s);
        });
        int viewDistance = HubFog.viewDistance(p.getViewDistance(), this.plugin.cfg().hubFog);
        if (p.getViewDistance() != viewDistance) {
            p.setViewDistance(viewDistance);
        }

        if (p.getSendViewDistance() != viewDistance) {
            p.setSendViewDistance(viewDistance);
        }

        p.getInventory().setItem(4, this.plugin.items().make("hub-menu"));
        p.getInventory().setItem(8, this.plugin.items().make("hub-exit"));
        p.getInventory().setHeldItemSlot(4);
    }

    public void backToHub(Player p) {
        if (this.inside.contains(p.getUniqueId())) {
            Location spawn = this.spawn();
            if (spawn == null) {
                this.exit(p);
            } else {
                p.teleport(spawn);
                this.doors.forget(p.getUniqueId());
                this.prepare(p);
            }
        }
    }

    /** Como backToHub, pero a otro sitio de la estación (la Sala de los Menesteres). */
    public void sendTo(Player p, Location loc) {
        if (this.inside.contains(p.getUniqueId())) {
            p.teleport(loc);
            this.doors.forget(p.getUniqueId());
            this.prepare(p);
        }
    }

    public void exit(Player to) {
        UUID id = to.getUniqueId();
        if (this.plugin.games().gameOf(id).isPresent()) {
            this.plugin.games().leave(to);
        }

        if (this.inside.remove(id)) {
            this.doors.forget(id);
            this.goHome(to);
            this.plugin.msg().send(to, "hub-left");
        }
    }

    private void goHome(Player p) {
        if (!this.plugin.snapshots().restore(p, true)) {
            SnapshotStore.resetForGame(p);
            p.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
            p.setGameMode(GameMode.SURVIVAL);
        }

    }

    public void noteLeaving(Player p) {
        if (this.inside.contains(p.getUniqueId())) {
            ItemStack[] contents = p.getInventory().getContents();
            ItemStack[] items = new ItemStack[contents.length];

            for(int i = 0; i < contents.length; ++i) {
                items[i] = contents[i] == null ? null : contents[i].clone();
            }

            this.leaving.put(p.getUniqueId(), items);
        }
    }

    public void leftWorld(Player p) {
        UUID id = p.getUniqueId();
        ItemStack[] items = this.leaving.remove(id);
        if (this.inside.remove(id)) {
            this.doors.forget(id);
            if (RestoreMode.after(items, p.getInventory().getContents()) == RestoreMode.FULL) {
                this.plugin.snapshots().restore(p, false);
            } else {
                this.plugin.snapshots().restoreState(p);
            }

        }
    }

    public void quit(Player p) {
        this.leaving.remove(p.getUniqueId());
        this.inside.remove(p.getUniqueId());
        this.doors.forget(p.getUniqueId());
    }

    public void shutdown() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }

        for (UUID id : new ArrayList<>(this.inside)) {
            this.inside.remove(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                this.goHome(p);
            }
        }

    }

    private void tick() {
        if (this.hub == null) {
            return;
        }
        for (UUID id : List.copyOf(this.inside)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.getWorld().getName().equals(this.hub.world())) {
                continue;
            }
            if (this.plugin.games().gameOf(id).filter(g -> !g.acceptingPlayers()).isPresent()) {
                this.doors.forget(id);
                continue;
            }
            Location at = p.getLocation();
            if (at.getY() < this.hub.spawn().y() - 20) {
                this.backToHub(p);
            } else if (this.hub.inExit(at.getX(), at.getY(), at.getZ())) {
                this.exit(p);
            } else {
                String door = this.doors.update(id, this.hub.doorAt(at.getX(), at.getY(), at.getZ()).orElse(null));
                if (door != null) {
                    this.door(p, door);
                }
                if (this.plugin.cfg().hubMist) {
                    this.mist(p, at);
                }
            }
        }
    }

    private void mist(Player p, Location at) {
        BlockPos origin = HubBuilder.ORIGIN;
        if (!(Math.abs(at.getY() - origin.y()) > 12.0)) {
            for (double[] a : HubFog.mist(at.getX() - origin.x(), at.getZ() - origin.z(), 8, 14.0, this.mistRandom)) {
                p.spawnParticle(Particle.CLOUD, origin.x() + a[0], origin.y() + a[1], origin.z() + a[2], 0, this.mistRandom.nextDouble() - 0.5, 0.05, this.mistRandom.nextDouble() - 0.5, 0.03);
            }

        }
    }

    private void door(Player to, String id) {
        if (Anden934.NIGHT_DOOR.equals(id)) {
            this.plugin.night().openMenu(to, dev.two.slender.night.NightStory.HOGWARTS);
            return;
        }
        Optional<Game> gameOf = this.plugin.games().gameOf(to.getUniqueId());
        if (!gameOf.isPresent() || !gameOf.get().map().id().equals(id)) {
            if (!this.plugin.maps().containsKey(id)) {
                this.plugin.msg().send(to, "map-not-built", "map", id);
            } else {
                Optional<Game> game = this.plugin.games().game(id);
                if (!dev.two.slender.ui.MenuGui.asks(id, game.map(Game::size).orElse(0))) {
                    this.plugin.games().join(to, id, (String)null);
                } else {
                    this.plugin.menu().openModes(to, id);
                }

            }
        }
    }
}
