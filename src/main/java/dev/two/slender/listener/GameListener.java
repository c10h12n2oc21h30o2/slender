package dev.two.slender.listener;

import com.destroystokyo.paper.event.player.PlayerStartSpectatingEntityEvent;
import dev.two.slender.SlenderPlugin;
import dev.two.slender.game.Game;
import dev.two.slender.game.PhaseHooks;
import dev.two.slender.ui.MenuHolder;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Iterator;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;

public final class GameListener implements Listener {
    private static final Set<String> TAGS = Set.of("slender_page", "slender_fake_page", "slender_body", "slender_battery");
    private final SlenderPlugin plugin;

    public GameListener(SlenderPlugin var1) {
        this.plugin = var1;
    }

    private Optional<Game> game(Player var1) {
        return this.plugin.games().gameOf(var1.getUniqueId());
    }

    private boolean inHub(Player var1) {
        return this.plugin.hub().inside(var1.getUniqueId());
    }

    private boolean guarded(Player var1) {
        return this.game(var1).isPresent() || this.inHub(var1);
    }

    private static boolean tagged(Entity var0) {
        Iterator var1 = var0.getScoreboardTags().iterator();

        String var2;
        do {
            if (!var1.hasNext()) {
                return false;
            }

            var2 = (String)var1.next();
        } while(!TAGS.contains(var2));

        return true;
    }

    @EventHandler(
        priority = EventPriority.HIGH
    )
    public void onInteract(PlayerInteractEvent var1) {
        if (var1.getHand() == EquipmentSlot.HAND && var1.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Optional<Game> night = this.game(var1.getPlayer());
            if (night.isPresent() && night.get().interactBlock(var1.getPlayer(), var1.getClickedBlock())) {
                var1.setCancelled(true);
                return;
            }
        }
        // sala de la noche: el objeto "Recompensa" reabre el menú y el atril del Sombrero da la ficha
        if (var1.getHand() == EquipmentSlot.HAND
                && (var1.getAction() == Action.RIGHT_CLICK_AIR || var1.getAction() == Action.RIGHT_CLICK_BLOCK)
                && dev.two.slender.night.items.NightItems.isReward(var1.getItem())) {
            var1.setCancelled(true);
            Bukkit.getScheduler().runTask(this.plugin, () -> this.plugin.night().openReward(var1.getPlayer()));
            return;
        }
        if (var1.getHand() == EquipmentSlot.HAND && var1.getAction() == Action.RIGHT_CLICK_BLOCK
                && var1.getClickedBlock() != null && var1.getClickedBlock().getType() == org.bukkit.Material.LECTERN
                && this.inHub(var1.getPlayer()) && this.plugin.night().hatClick(var1.getPlayer(), var1.getClickedBlock())) {
            var1.setCancelled(true);
            return;
        }
        // objetos de LA NOCHE ENTERA (kit y encontrados): clic derecho con el objeto en la mano
        if (var1.getHand() == EquipmentSlot.HAND
                && (var1.getAction() == Action.RIGHT_CLICK_AIR || var1.getAction() == Action.RIGHT_CLICK_BLOCK)
                && dev.two.slender.night.items.NightItems.typeOf(var1.getItem()).isPresent()
                && dev.two.slender.night.items.NightItems.usesOnClick(var1.getAction() == Action.RIGHT_CLICK_BLOCK,
                        var1.getClickedBlock() != null && ProtectionListener.isOpenable(var1.getClickedBlock().getType()))) {
            var1.setCancelled(true);
            this.game(var1.getPlayer()).ifPresent(g -> g.useItem(var1.getPlayer(), var1.getItem()));
            return;
        }
        if (var1.getHand() == EquipmentSlot.HAND && var1.getAction() != Action.PHYSICAL) {
            Player var2 = var1.getPlayer();
            String var3 = this.plugin.items().idOf(var1.getItem());
            if (var3 != null) {
                boolean var4 = var1.getAction() == Action.RIGHT_CLICK_AIR || var1.getAction() == Action.RIGHT_CLICK_BLOCK;
                if (!"hub-menu".equals(var3) && !"hub-exit".equals(var3)) {
                    Optional var5 = this.game(var2);
                    if (!var5.isEmpty()) {
                        if (var1.getAction() != Action.RIGHT_CLICK_BLOCK || var1.getClickedBlock() == null || !ProtectionListener.isOpenable(var1.getClickedBlock().getType())) {
                            var1.setCancelled(true);
                            if (var4) {
                                if ("flashlight".equals(var3)) {
                                    ((Game)var5.get()).toggleFlashlight(var2);
                                } else {
                                    ((Game)var5.get()).useAbility(var2, var3);
                                }

                            }
                        }
                    }
                } else {
                    var1.setCancelled(true);
                    if (this.inHub(var2)) {
                        if ("hub-menu".equals(var3)) {
                            Bukkit.getScheduler().runTask(this.plugin, (Runnable)(() -> {
                                this.plugin.menu().openMaps(var2);
                            }));
                        } else if (var4) {
                            Bukkit.getScheduler().runTask(this.plugin, (Runnable)(() -> {
                                this.plugin.hub().exit(var2);
                            }));
                        }

                    }
                }
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent var1) {
        if (this.guarded(var1.getPlayer())) {
            var1.setCancelled(true);
            Optional var2 = this.game(var1.getPlayer());
            if (var2.isPresent() && "flashlight".equals(this.plugin.items().idOf(var1.getItemDrop().getItemStack()))) {
                ((Game)var2.get()).toggleFlashlight(var1.getPlayer());
            }

        }
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent var1) {
        if (this.guarded(var1.getPlayer())) {
            var1.setCancelled(true);
        }

    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent var1) {
        HumanEntity var3 = var1.getWhoClicked();
        if (var3 instanceof Player var2) {
            InventoryHolder var4 = var1.getInventory().getHolder();
            if (var4 instanceof MenuHolder var5) {
                var1.setCancelled(true);
                if (var1.getClickedInventory() == var1.getInventory()) {
                    this.plugin.menu().click(var2, var5, var1.getSlot());
                }

            } else {
                if (this.guarded(var2)) {
                    var1.setCancelled(true);
                }

            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent var1) {
        if (var1.getInventory().getHolder() instanceof MenuHolder) {
            var1.setCancelled(true);
        } else {
            HumanEntity var3 = var1.getWhoClicked();
            if (var3 instanceof Player) {
                Player var2 = (Player)var3;
                if (this.guarded(var2)) {
                    var1.setCancelled(true);
                }
            }

        }
    }

    @EventHandler(
        priority = EventPriority.HIGH
    )
    public void onEntityInteract(PlayerInteractEntityEvent var1) {
        if (var1.getHand() != EquipmentSlot.HAND) {
            if (tagged(var1.getRightClicked())) {
                var1.setCancelled(true);
            }

        } else {
            Entity var2 = var1.getRightClicked();
            Optional var3 = this.game(var1.getPlayer());
            if (var3.isPresent() && ((Game)var3.get()).interactEntity(var1.getPlayer(), var2)) {
                var1.setCancelled(true);
                return;
            }
            if (tagged(var2) || var3.isPresent() && var2 instanceof ItemFrame) {
                var1.setCancelled(true);
            }

            if (var3.isPresent() && var2 instanceof ItemFrame) {
                ((Game)var3.get()).interactFrame(var1.getPlayer(), var2);
            }

        }
    }

    @EventHandler(
        priority = EventPriority.HIGH
    )
    public void onPreAttack(PrePlayerAttackEntityEvent var1) {
        Entity var2 = var1.getAttacked();
        if (tagged(var2)) {
            var1.setCancelled(true);
        }

        Optional var3 = this.game(var1.getPlayer());
        if (!var3.isEmpty()) {
            var1.setCancelled(true);
            if (var2 instanceof ItemFrame) {
                ((Game)var3.get()).interactFrame(var1.getPlayer(), var2);
            } else if (var2 instanceof Player) {
                Player var4 = (Player)var2;
                ((Game)var3.get()).slenderHit(var1.getPlayer(), var4);
            }

        }
    }

    @EventHandler(
        priority = EventPriority.HIGH
    )
    public void onDamageBy(EntityDamageByEntityEvent var1) {
        if (tagged(var1.getEntity())) {
            var1.setCancelled(true);
        }

        Entity var3 = var1.getDamager();
        if (var3 instanceof Player var2) {
            if (this.guarded(var2)) {
                var1.setCancelled(true);
            }
        }

    }

    @EventHandler
    public void onDamage(EntityDamageEvent var1) {
        if (tagged(var1.getEntity())) {
            var1.setCancelled(true);
        } else {
            Entity var3 = var1.getEntity();
            if (var3 instanceof Player) {
                Player var2 = (Player)var3;
                if (this.guarded(var2)) {
                    var1.setCancelled(true);
                }
            }

        }
    }

    /** Un clic de susto no debe meterle la cámara dentro de El Hueco en mitad de su muerte. */
    @EventHandler
    public void onSpectate(PlayerStartSpectatingEntityEvent e) {
        if (this.game(e.getPlayer()).filter(g -> g.dying(e.getPlayer().getUniqueId())).isPresent()) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onHangingBreak(HangingBreakEvent var1) {
        if (var1.getEntity().getWorld().getName().equals(this.plugin.cfg().world)) {
            var1.setCancelled(true);
        }

    }

    @EventHandler
    public void onPickup(PlayerAttemptPickupItemEvent var1) {
        Item var2 = var1.getItem();
        Optional<Game> night = this.game(var1.getPlayer());
        if (night.isPresent()) {
            PhaseHooks.Pickup v = night.get().pickup(var1.getPlayer(), var2);
            if (v == PhaseHooks.Pickup.ALLOW) {
                return;
            }
            if (v == PhaseHooks.Pickup.DENY) {
                var1.setCancelled(true);
                return;
            }
        }
        // cabezas y cromos de la noche: solo los coge quien juega la fase (lo ha decidido arriba)
        if (dev.two.slender.night.HeadItems.blockedForOutsider(var2.getScoreboardTags())) {
            var1.setCancelled(true);
            return;
        }
        if (var2.getScoreboardTags().contains("slender_battery")) {
            var1.setCancelled(true);
            this.game(var1.getPlayer()).ifPresent((var2x) -> {
                var2x.pickupBattery(var1.getPlayer(), var2);
            });
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent var1) {
        HumanEntity var3 = var1.getEntity();
        if (var3 instanceof Player var2) {
            if (this.guarded(var2)) {
                var1.setCancelled(true);
            }
        }

    }

    /** El trozo de mapa que le llega trae las lámparas encendidas: las que su partida tiene apagadas, otra vez (1.19). */
    @EventHandler
    public void onChunkSent(io.papermc.paper.event.packet.PlayerChunkLoadEvent e) {
        this.game(e.getPlayer()).ifPresent(g -> g.chunkSent(e.getPlayer(), e.getChunk().getX(), e.getChunk().getZ()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent var1) {
        this.plugin.games().quit(var1.getPlayer());
        this.plugin.hub().quit(var1.getPlayer());
        this.plugin.night().left(var1.getPlayer());
        this.plugin.cosmetics().quit(var1.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent var1) {
        Player var2 = var1.getPlayer();
        if (this.plugin.snapshots().has(var2.getUniqueId())) {
            Bukkit.getScheduler().runTaskLater(this.plugin, (Runnable)(() -> {
                if (var2.isOnline() && this.plugin.games().gameOf(var2.getUniqueId()).isEmpty()) {
                    this.plugin.snapshots().restore(var2, true);
                }

            }), 5L);
        }
    }

    /**
     * Portal o /mv tp al mundo de Slender: la foto (inventario y sitio de vuelta) se hace aquí, antes del cambio de
     * mundo; si no, Multiverse-Inventories ya ha cambiado el inventario por el del mundo de Slender (1.12.3).
     */
    @EventHandler(
        priority = EventPriority.MONITOR,
        ignoreCancelled = true
    )
    public void onTeleportIn(org.bukkit.event.player.PlayerTeleportEvent e) {
        org.bukkit.Location f = e.getFrom();
        if (e.getTo() == null || f.getWorld() == null || e.getTo().getWorld() == null) {
            return;
        }
        org.bukkit.entity.Player p = e.getPlayer();
        dev.two.slender.player.SnapshotStore snaps = this.plugin.snapshots();
        if (dev.two.slender.hub.Arrival.snapshotAtTeleport(f.getWorld().getName(), e.getTo().getWorld().getName(),
                this.plugin.cfg().world, snaps.has(p.getUniqueId()))) {
            dev.two.slender.player.PlayerSnapshot s = snaps.capture(p);
            org.bukkit.Location back = outOfPortal(f);
            snaps.save(p.getUniqueId(), s.withLocation(dev.two.slender.hub.Arrival.locationText(
                    back.getWorld().getName(), back.getX(), back.getY(), back.getZ(), back.getYaw(), back.getPitch())));
        }
    }

    /**
     * Sitio de vuelta fuera del portal (1.12.5): unos bloques atrás de donde entró, mirando hacia fuera, con suelo y
     * sitio para estar de pie (prueba 3, 2, 4 y 5 bloques, y una altura arriba o abajo); si no hay, donde entró.
     */
    private static org.bukkit.Location outOfPortal(org.bukkit.Location f) {
        for (double d : new double[]{3, 2, 4, 5}) {
            double[] b = dev.two.slender.hub.Arrival.stepBack(f.getX(), f.getZ(), f.getYaw(), d);
            for (int dy : new int[]{0, 1, -1}) {
                org.bukkit.Location l = new org.bukkit.Location(f.getWorld(), b[0], Math.floor(f.getY()) + dy, b[1], (float) b[2], 0F);
                org.bukkit.block.Block feet = l.getBlock();
                if (feet.isPassable() && feet.getRelative(org.bukkit.block.BlockFace.UP).isPassable()
                        && feet.getRelative(org.bukkit.block.BlockFace.DOWN).getType().isSolid()
                        && feet.getType() != org.bukkit.Material.NETHER_PORTAL && !feet.isLiquid()) {
                    return l;
                }
            }
        }
        return f;
    }

    @EventHandler(
        priority = EventPriority.LOWEST
    )
    public void onWorldLeaving(PlayerChangedWorldEvent var1) {
        String var2 = this.plugin.cfg().world;
        if (var1.getFrom().getName().equals(var2) && !var1.getPlayer().getWorld().getName().equals(var2)) {
            this.plugin.hub().noteLeaving(var1.getPlayer());
        }

    }

    @EventHandler(
        priority = EventPriority.HIGHEST
    )
    public void onWorldChange(PlayerChangedWorldEvent var1) {
        org.bukkit.entity.Player p = var1.getPlayer();
        if (dev.two.slender.hub.Arrival.toStation(p.getWorld().getName(), this.plugin.cfg().world,
                this.plugin.hub().inside(p.getUniqueId()), this.plugin.games().gameOf(p.getUniqueId()).isPresent())) {
            // llegó por un portal: a la estación (guarda su inventario como /slender), un tick después del cambio
            org.bukkit.Bukkit.getScheduler().runTask(this.plugin, () -> {
                if (p.isOnline() && p.getWorld().getName().equals(this.plugin.cfg().world)
                        && !this.plugin.hub().inside(p.getUniqueId())) {
                    this.plugin.hub().enter(p);
                }
            });
        }
        if (!var1.getPlayer().getWorld().getName().equals(this.plugin.cfg().world)) {
            this.plugin.games().worldChanged(var1.getPlayer());
            this.plugin.hub().leftWorld(var1.getPlayer());
            this.plugin.night().left(var1.getPlayer());
        }
    }
}
