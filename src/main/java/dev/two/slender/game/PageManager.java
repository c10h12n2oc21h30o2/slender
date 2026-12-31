package dev.two.slender.game;

import dev.two.slender.logic.LightDiff;
import dev.two.slender.map.PageSpot;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class PageManager {
    public static final String TAG = "slender_page";
    public static final String FAKE_TAG = "slender_fake_page";
    private final Plugin plugin;
    private final Items items;
    private final Map<UUID, PageSpot> spots = new HashMap<>();
    private final Map<UUID, ItemFrame> frames = new HashMap<>();
    private final Map<UUID, UUID> fakeViewer = new HashMap<>();

    public PageManager(Plugin plugin, Items items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void spawnAll(World world, List<PageSpot> pageSpots) {
        for (PageSpot pageSpot : pageSpots) {
            ItemFrame spawn = this.spawn(world, pageSpot, true);
            if (spawn == null) {
                Logger logger = this.plugin.getLogger();
                String label = pageSpot.label();
                logger.warning("No se pudo colgar la página en " + label + " " + pageSpot.pos().serialize());
            } else {
                this.spots.put(spawn.getUniqueId(), pageSpot);
                this.frames.put(spawn.getUniqueId(), spawn);
            }
        }

    }

    private ItemFrame spawn(World world, PageSpot pageSpot, boolean real) {
        Location at = new Location(world, pageSpot.pos().x() + 0.5, pageSpot.pos().y() + 0.5, pageSpot.pos().z() + 0.5);
        BlockFace facing = BlockFace.valueOf(pageSpot.facing());

        try {
            return world.spawn(at, ItemFrame.class, (itemFrame) -> {
                itemFrame.setFacingDirection(facing, true);
                itemFrame.setItem(this.items.make("page"), false);
                itemFrame.setFixed(true);
                itemFrame.setInvulnerable(true);
                itemFrame.setPersistent(false);
                itemFrame.setVisibleByDefault(real);
                itemFrame.getScoreboardTags().add(real ? "slender_page" : "slender_fake_page");
            });
        } catch (RuntimeException e) {
            return null;
        }
    }

    public boolean isPage(Entity entity) {
        return this.spots.containsKey(entity.getUniqueId());
    }

    public void collect(Entity entity) {
        this.spots.remove(entity.getUniqueId());
        this.frames.remove(entity.getUniqueId());
        entity.remove();
    }

    public int remaining() {
        return this.spots.size();
    }

    public Set<Long> framePositions() {
        HashSet<Long> out = new HashSet<>();
        for (ItemFrame itemFrame : this.frames.values()) {
            if (itemFrame.isValid()) {
                Location at = itemFrame.getLocation();
                out.add(LightDiff.pack(at.getBlockX(), at.getBlockY(), at.getBlockZ()));
            }
        }

        return out;
    }

    public Set<PageSpot> activeSpots() {
        return new HashSet<>(this.spots.values());
    }

    public ItemFrame spawnFake(World world, PageSpot pageSpot, Player p) {
        ItemFrame spawn = this.spawn(world, pageSpot, false);
        if (spawn == null) {
            return null;
        } else {
            p.showEntity(this.plugin, spawn);
            this.frames.put(spawn.getUniqueId(), spawn);
            this.fakeViewer.put(spawn.getUniqueId(), p.getUniqueId());
            return spawn;
        }
    }

    public boolean isFake(Entity entity) {
        return this.fakeViewer.containsKey(entity.getUniqueId());
    }

    public boolean hasFake(UUID id) {
        return this.fakeViewer.containsValue(id);
    }

    public void removeFake(Entity entity) {
        this.fakeViewer.remove(entity.getUniqueId());
        this.frames.remove(entity.getUniqueId());
        entity.remove();
    }

    public void clear() {
        for (ItemFrame itemFrame : this.frames.values()) {
            if (itemFrame.isValid()) {
                itemFrame.remove();
            }
        }

        this.frames.clear();
        this.spots.clear();
        this.fakeViewer.clear();
    }
}
