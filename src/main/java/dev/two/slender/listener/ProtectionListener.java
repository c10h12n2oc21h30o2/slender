package dev.two.slender.listener;

import dev.two.slender.SlenderPlugin;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.Event.Result;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public final class ProtectionListener implements Listener {
    private final SlenderPlugin plugin;

    public ProtectionListener(SlenderPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean guarded(World world) {
        return world.getName().equals(this.plugin.cfg().world);
    }

    private boolean bypass(Player p) {
        return p.hasPermission("slender.admin") && p.getGameMode() == GameMode.CREATIVE;
    }

    public static boolean isOpenable(Material material) {
        return Tag.DOORS.isTagged(material) && material != Material.IRON_DOOR || Tag.TRAPDOORS.isTagged(material) && material != Material.IRON_TRAPDOOR;
    }

    @EventHandler(
        ignoreCancelled = true
    )
    public void onBreak(BlockBreakEvent e) {
        if (this.guarded(e.getBlock().getWorld()) && !this.bypass(e.getPlayer())) {
            e.setCancelled(true);
        }

    }

    @EventHandler(
        ignoreCancelled = true
    )
    public void onPlace(BlockPlaceEvent e) {
        if (this.guarded(e.getBlock().getWorld()) && !this.bypass(e.getPlayer())) {
            e.setCancelled(true);
        }

    }

    @EventHandler(
        ignoreCancelled = true
    )
    public void onBucket(PlayerBucketEmptyEvent e) {
        if (this.guarded(e.getBlock().getWorld()) && !this.bypass(e.getPlayer())) {
            e.setCancelled(true);
        }

    }

    @EventHandler(
        ignoreCancelled = true
    )
    public void onBucketFill(PlayerBucketFillEvent e) {
        if (this.guarded(e.getBlock().getWorld()) && !this.bypass(e.getPlayer())) {
            e.setCancelled(true);
        }

    }

    @EventHandler(
        priority = EventPriority.LOW
    )
    public void onInteract(PlayerInteractEvent e) {
        if (this.guarded(e.getPlayer().getWorld()) && !this.bypass(e.getPlayer())) {
            Block clickedBlock = e.getClickedBlock();
            if (clickedBlock != null) {
                if (e.getAction() == Action.PHYSICAL) {
                    if (clickedBlock.getType() == Material.FARMLAND) {
                        e.setCancelled(true);
                    }

                } else if (e.getAction() != Action.RIGHT_CLICK_BLOCK || !isOpenable(clickedBlock.getType())) {
                    e.setUseInteractedBlock(Result.DENY);
                }
            }
        }
    }

    @EventHandler(
        ignoreCancelled = true
    )
    public void onEntityChange(EntityChangeBlockEvent e) {
        if (this.guarded(e.getBlock().getWorld())) {
            e.setCancelled(true);
        }

    }
}
