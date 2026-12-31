package dev.two.slender.listener;

import com.destroystokyo.paper.event.player.PlayerStartSpectatingEntityEvent;
import dev.two.slender.SlenderPlugin;
import dev.two.slender.game.Game;
import dev.two.slender.game.PhaseHooks;
import dev.two.slender.ui.MenuHolder;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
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

    public GameListener(SlenderPlugin plugin) {
        this.plugin = plugin;
    }

    private Optional<Game> game(Player p) {
        return this.plugin.games().gameOf(p.getUniqueId());
    }

    private boolean inHub(Player p) {
        return this.plugin.hub().inside(p.getUniqueId());
    }

    private boolean guarded(Player p) {
        return this.game(p).isPresent() || this.inHub(p);
    }

    private static boolean tagged(Entity entity) {
        for (String tag : entity.getScoreboardTags()) {
            if (TAGS.contains(tag)) {
                return true;
            }
        }

        return false;
    }

    @EventHandler(
        priority = EventPriority.HIGH
    )
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() == EquipmentSlot.HAND && e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Optional<Game> night = this.game(e.getPlayer());
            if (night.isPresent() && night.get().interactBlock(e.getPlayer(), e.getClickedBlock())) {
                e.setCancelled(true);
                return;
            }
        }
        // sala de la noche: el objeto "Recompensa" reabre el menú y el atril del Sombrero da la ficha
        if (e.getHand() == EquipmentSlot.HAND
                && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)
                && dev.two.slender.night.items.NightItems.isReward(e.getItem())) {
            e.setCancelled(true);
            Bukkit.getScheduler().runTask(this.plugin, () -> this.plugin.night().openReward(e.getPlayer()));
            return;
        }
        if (e.getHand() == EquipmentSlot.HAND && e.getAction() == Action.RIGHT_CLICK_BLOCK
                && e.getClickedBlock() != null && e.getClickedBlock().getType() == org.bukkit.Material.LECTERN
                && this.inHub(e.getPlayer()) && this.plugin.night().hatClick(e.getPlayer(), e.getClickedBlock())) {
            e.setCancelled(true);
            return;
        }
        // objetos de LA NOCHE ENTERA (kit y encontrados): clic derecho con el objeto en la mano
        if (e.getHand() == EquipmentSlot.HAND
                && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)
                && dev.two.slender.night.items.NightItems.typeOf(e.getItem()).isPresent()
                && dev.two.slender.night.items.NightItems.usesOnClick(e.getAction() == Action.RIGHT_CLICK_BLOCK,
                        e.getClickedBlock() != null && ProtectionListener.isOpenable(e.getClickedBlock().getType()))) {
            e.setCancelled(true);
            this.game(e.getPlayer()).ifPresent(g -> g.useItem(e.getPlayer(), e.getItem()));
            return;
        }
        if (e.getHand() == EquipmentSlot.HAND && e.getAction() != Action.PHYSICAL) {
            Player p = e.getPlayer();
            String idOf = this.plugin.items().idOf(e.getItem());
            if (idOf != null) {
                boolean used = e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK;
                if (!"hub-menu".equals(idOf) && !"hub-exit".equals(idOf)) {
                    Optional<Game> game = this.game(p);
                    if (!game.isEmpty()) {
                        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null || !ProtectionListener.isOpenable(e.getClickedBlock().getType())) {
                            e.setCancelled(true);
                            if (used) {
                                if ("flashlight".equals(idOf)) {
                                    game.get().toggleFlashlight(p);
                                } else {
                                    game.get().useAbility(p, idOf);
                                }

                            }
                        }
                    }
                } else {
                    e.setCancelled(true);
                    if (this.inHub(p)) {
                        if ("hub-menu".equals(idOf)) {
                            Bukkit.getScheduler().runTask(this.plugin, (Runnable)(() -> {
                                this.plugin.menu().openMaps(p);
                            }));
                        } else if (used) {
                            Bukkit.getScheduler().runTask(this.plugin, (Runnable)(() -> {
                                this.plugin.hub().exit(p);
                            }));
                        }

                    }
                }
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (this.guarded(e.getPlayer())) {
            e.setCancelled(true);
            Optional<Game> game = this.game(e.getPlayer());
            if (game.isPresent() && "flashlight".equals(this.plugin.items().idOf(e.getItemDrop().getItemStack()))) {
                game.get().toggleFlashlight(e.getPlayer());
            }

        }
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (this.guarded(e.getPlayer())) {
            e.setCancelled(true);
        }

    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        HumanEntity whoClicked = e.getWhoClicked();
        if (whoClicked instanceof Player p) {
            InventoryHolder holder = e.getInventory().getHolder();
            if (holder instanceof MenuHolder menuHolder) {
                e.setCancelled(true);
                if (e.getClickedInventory() == e.getInventory()) {
                    this.plugin.menu().click(p, menuHolder, e.getSlot());
                }

            } else {
                if (this.guarded(p)) {
                    e.setCancelled(true);
                }

            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof MenuHolder) {
            e.setCancelled(true);
        } else {
            HumanEntity whoClicked = e.getWhoClicked();
            if (whoClicked instanceof Player) {
                Player p = (Player)whoClicked;
                if (this.guarded(p)) {
                    e.setCancelled(true);
                }
            }

        }
    }

    @EventHandler(
        priority = EventPriority.HIGH
    )
    public void onEntityInteract(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) {
            if (tagged(e.getRightClicked())) {
                e.setCancelled(true);
            }

        } else {
            Entity rightClicked = e.getRightClicked();
            Optional<Game> game = this.game(e.getPlayer());
            if (game.isPresent() && game.get().interactEntity(e.getPlayer(), rightClicked)) {
                e.setCancelled(true);
                return;
            }
            if (tagged(rightClicked) || game.isPresent() && rightClicked instanceof ItemFrame) {
                e.setCancelled(true);
            }

            if (game.isPresent() && rightClicked instanceof ItemFrame) {
                game.get().interactFrame(e.getPlayer(), rightClicked);
            }

        }
    }

    @EventHandler(
        priority = EventPriority.HIGH
    )
    public void onPreAttack(PrePlayerAttackEntityEvent e) {
        Entity attacked = e.getAttacked();
        if (tagged(attacked)) {
            e.setCancelled(true);
        }

        Optional<Game> game = this.game(e.getPlayer());
        if (!game.isEmpty()) {
            e.setCancelled(true);
            if (attacked instanceof ItemFrame) {
                game.get().interactFrame(e.getPlayer(), attacked);
            } else if (attacked instanceof Player) {
                Player p = (Player)attacked;
                game.get().slenderHit(e.getPlayer(), p);
            }

        }
    }

    @EventHandler(
        priority = EventPriority.HIGH
    )
    public void onDamageBy(EntityDamageByEntityEvent e) {
        if (tagged(e.getEntity())) {
            e.setCancelled(true);
        }

        Entity damager = e.getDamager();
        if (damager instanceof Player p) {
            if (this.guarded(p)) {
                e.setCancelled(true);
            }
        }

    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (tagged(e.getEntity())) {
            e.setCancelled(true);
        } else {
            Entity entity = e.getEntity();
            if (entity instanceof Player) {
                Player p = (Player)entity;
                if (this.guarded(p)) {
                    e.setCancelled(true);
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
    public void onHangingBreak(HangingBreakEvent e) {
        if (e.getEntity().getWorld().getName().equals(this.plugin.cfg().world)) {
            e.setCancelled(true);
        }

    }

    @EventHandler
    public void onPickup(PlayerAttemptPickupItemEvent e) {
        Item item = e.getItem();
        Optional<Game> night = this.game(e.getPlayer());
        if (night.isPresent()) {
            PhaseHooks.Pickup v = night.get().pickup(e.getPlayer(), item);
            if (v == PhaseHooks.Pickup.ALLOW) {
                return;
            }
            if (v == PhaseHooks.Pickup.DENY) {
                e.setCancelled(true);
                return;
            }
        }
        // cabezas y cromos de la noche: solo los coge quien juega la fase (lo ha decidido arriba)
        if (dev.two.slender.night.HeadItems.blockedForOutsider(item.getScoreboardTags())) {
            e.setCancelled(true);
            return;
        }
        if (item.getScoreboardTags().contains("slender_battery")) {
            e.setCancelled(true);
            this.game(e.getPlayer()).ifPresent((game) -> {
                game.pickupBattery(e.getPlayer(), item);
            });
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        HumanEntity entity = e.getEntity();
        if (entity instanceof Player p) {
            if (this.guarded(p)) {
                e.setCancelled(true);
            }
        }

    }

    /** El trozo de mapa que le llega trae las lámparas encendidas: las que su partida tiene apagadas, otra vez (1.19). */
    @EventHandler
    public void onChunkSent(io.papermc.paper.event.packet.PlayerChunkLoadEvent e) {
        this.game(e.getPlayer()).ifPresent(g -> g.chunkSent(e.getPlayer(), e.getChunk().getX(), e.getChunk().getZ()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        this.plugin.games().quit(e.getPlayer());
        this.plugin.hub().quit(e.getPlayer());
        this.plugin.night().left(e.getPlayer());
        this.plugin.cosmetics().quit(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (this.plugin.snapshots().has(p.getUniqueId())) {
            Bukkit.getScheduler().runTaskLater(this.plugin, (Runnable)(() -> {
                if (p.isOnline() && this.plugin.games().gameOf(p.getUniqueId()).isEmpty()) {
                    this.plugin.snapshots().restore(p, true);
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
    public void onWorldLeaving(PlayerChangedWorldEvent e) {
        String world = this.plugin.cfg().world;
        if (e.getFrom().getName().equals(world) && !e.getPlayer().getWorld().getName().equals(world)) {
            this.plugin.hub().noteLeaving(e.getPlayer());
        }

    }

    @EventHandler(
        priority = EventPriority.HIGHEST
    )
    public void onWorldChange(PlayerChangedWorldEvent e) {
        org.bukkit.entity.Player p = e.getPlayer();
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
        if (!e.getPlayer().getWorld().getName().equals(this.plugin.cfg().world)) {
            this.plugin.games().worldChanged(e.getPlayer());
            this.plugin.hub().leftWorld(e.getPlayer());
            this.plugin.night().left(e.getPlayer());
        }
    }
}
