package dev.two.slender.game;

import dev.two.slender.map.BlockPos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.util.Vector;

public final class BatteryManager {
    public static final String TAG = "slender_battery";
    private final Items items;
    private final Map<UUID, Item> spawned = new HashMap<>();

    public BatteryManager(Items items) {
        this.items = items;
    }

    public void spawn(World world, List<BlockPos> pos) {
        for (BlockPos pos2 : pos) {
            Item dropItem = world.dropItem(new Location(world, pos2.x() + 0.5, pos2.y() + 0.2, pos2.z() + 0.5), this.items.make("battery"), (item) -> {
                item.setUnlimitedLifetime(true);
                item.setCanMobPickup(false);
                item.setPickupDelay(0);
                item.setWillAge(false);
                item.setPersistent(false);
                item.setVelocity(new Vector());
                item.getScoreboardTags().add("slender_battery");
            });
            this.spawned.put(dropItem.getUniqueId(), dropItem);
        }

    }

    public boolean isBattery(Item item) {
        return this.spawned.containsKey(item.getUniqueId());
    }

    public void remove(Item item) {
        this.spawned.remove(item.getUniqueId());
        item.remove();
    }

    public void clear() {
        for (Item item : this.spawned.values()) {
            if (item.isValid()) {
                item.remove();
            }
        }

        this.spawned.clear();
    }
}
