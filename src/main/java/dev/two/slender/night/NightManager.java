package dev.two.slender.night;

import dev.two.slender.SlenderPlugin;
import dev.two.slender.config.Msg;
import dev.two.slender.game.Game;
import dev.two.slender.game.PhaseResult;
import dev.two.slender.hub.Garita;
import dev.two.slender.hub.Sala;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapBuilder;
import dev.two.slender.map.PhaseMap;
import dev.two.slender.map.Zone;
import dev.two.slender.ui.MenuHolder;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

/**
 * La noche por fases en el servidor (spec §4, §9): una sola activa, sea de la historia que sea ({@link NightStory}), su sala
 * entre fases, el arranque de cada fase con {@link NightPhase} y lo que pasa al acabar ({@link NightRules}).
 */
public final class NightManager {
    /** Pasos de 10 ticks (0,5 s). */
    private static final int READY_STEPS = 20;
    private static final int ANY_STEPS = 60;
    private static final int SHRINE_STEPS = 6;

    /** El menú que tiene abierto un jugador: de qué puerta es y qué se le ofrece. */
    private record Menu(NightStory story, List<String> options) {
    }

    private final SlenderPlugin plugin;
    private final NightStore store;
    private final NightSettings set;
    /** Los textos de cada historia. */
    private final Map<String, Msg> texts = new HashMap<>();
    private final Random random = new Random();
    private final Map<UUID, Menu> menus = new HashMap<>();
    private final Map<UUID, Integer> shrine = new HashMap<>();
    private final Set<UUID> shrineUsed = new HashSet<>();
    private NightState active;
    private NightPhase current;
    private BukkitTask task;
    private long step;
    private int countdown = -1;
    private long anyInSince = -1;
    private boolean pending;
    private List<String> lastBoard = List.of();
    private boolean worksChecked;
    // casas y objetos (1.10)
    private dev.two.slender.night.items.GroupVote vote;
    private final Set<UUID> rewardShown = new HashSet<>();
    private org.bukkit.entity.ItemDisplay hat;

    public NightManager(SlenderPlugin plugin, NightStore store) {
        this.plugin = plugin;
        this.store = store;
        this.set = plugin.cfg().night;
        for (NightStory story : NightStory.ALL) {
            this.texts.put(story.id(), plugin.msg().under(story.texts()));
        }
    }

    public void start() {
        if (this.task == null) {
            this.task = Bukkit.getScheduler().runTaskTimer(this.plugin, this::tick, 20L, 10L);
        }
    }

    public Optional<NightState> active() {
        return Optional.ofNullable(this.active);
    }

    /** La historia de la noche en marcha; sin ninguna, la de Hogwarts. */
    private NightStory story() {
        return this.active == null ? NightStory.HOGWARTS : this.active.story;
    }

    private Props props() {
        return Props.of(this.story());
    }

    private Msg msg() {
        return this.msg(this.story());
    }

    private Msg msg(NightStory story) {
        return this.texts.get(story.id());
    }

    // ------------------------------------------------------------------ menú de la puerta de cada noche

    /** El menú de mapas se abre también en plena partida: desde ahí no se entra en una noche, ni se vuelve a la sala de la suya. */
    private boolean playing(Player p) {
        boolean busy = this.plugin.games().gameOf(p.getUniqueId()).filter(g -> g.hooks() != null || !g.acceptingPlayers()).isPresent();
        if (busy) {
            this.msg().send(p, "already-in-game");
        }
        return busy;
    }

    public void openMenu(Player p, NightStory story) {
        if (this.playing(p)) {
            return;
        }
        if (NightRules.elsewhere(this.active, story)) {
            this.msg().send(p, "noche-ocupada"); // con los textos de la que está en marcha: dice dónde es
            return;
        }
        Msg msg = this.msg(story);
        UUID id = p.getUniqueId();
        Optional<NightState> saved = this.active != null ? Optional.empty() : this.store.latestFor(id, story);
        List<String> opts = NightMenu.options(this.active != null,
                this.active != null && this.active.members.containsKey(id), saved);
        MenuHolder h = new MenuHolder(MenuHolder.Type.NIGHT, null);
        Inventory inv = Bukkit.createInventory(h, 27, msg.get("noche-menu-titulo"));
        h.setInventory(inv);
        int[] slots = NightMenu.slots(opts.size());
        for (int i = 0; i < opts.size(); i++) {
            String key = opts.get(i);
            Material icon = switch (key) {
                case NightMenu.CONTINUE -> Material.WRITABLE_BOOK;
                case NightMenu.JOIN -> Material.SOUL_LANTERN;
                default -> Material.CANDLE;
            };
            Component name = saved.isPresent() && key.equals(NightMenu.CONTINUE)
                    ? msg.get(key, "phase", String.valueOf(saved.get().phase), "candles", String.valueOf(saved.get().candles))
                    : msg.get(key);
            ItemStack it = new ItemStack(icon);
            it.editMeta(m -> m.displayName(name.decoration(TextDecoration.ITALIC, false)));
            inv.setItem(slots[i], it);
        }
        this.menus.put(id, new Menu(story, opts));
        p.openInventory(inv);
    }

    public void click(Player p, int slot) {
        Menu menu = this.menus.get(p.getUniqueId());
        if (menu == null) {
            return;
        }
        List<String> opts = menu.options();
        int[] slots = NightMenu.slots(opts.size());
        for (int i = 0; i < opts.size(); i++) {
            if (slots[i] == slot) {
                String key = opts.get(i);
                Bukkit.getScheduler().runTask(this.plugin, () -> {
                    p.closeInventory();
                    if (this.playing(p)) {
                        return;   // la fase ha empezado con el menú abierto
                    }
                    switch (key) {
                        case NightMenu.NEW -> this.newNight(p, menu.story());
                        case NightMenu.CONTINUE -> this.continueNight(p, menu.story());
                        default -> this.join(p, menu.story());
                    }
                });
                return;
            }
        }
    }

    public void newNight(Player p, NightStory story) {
        if (this.active != null) {
            this.msg().send(p, "noche-ocupada");
            return;
        }
        if (!this.built(story)) {
            this.msg(story).send(p, "noche-sin-hogwarts");
            return;
        }
        NightState s = NightState.create(story, p.getUniqueId(), p.getName(), this.random);
        s.candles = this.set.candlesStart();
        this.store.save(s);
        this.activate(s);
        if (this.toSala(p)) {
            this.msg().send(p, "noche-premisa");
        }
    }

    public void continueNight(Player p, NightStory story) {
        if (this.active != null) {
            this.msg().send(p, "noche-ocupada");
            return;
        }
        if (!this.built(story)) {
            this.msg(story).send(p, "noche-sin-hogwarts");
            return;
        }
        Optional<NightState> s = this.store.latestFor(p.getUniqueId(), story);
        if (s.isEmpty()) {
            this.openMenu(p, story);
            return;
        }
        this.activate(s.get());
        this.toSala(p);
    }

    public void join(Player p, NightStory story) {
        if (this.active == null || NightRules.elsewhere(this.active, story)) {
            this.openMenu(p, story);
            return;
        }
        UUID id = p.getUniqueId();
        if (!NightRules.canJoin(this.active, id, this.set.maxMembers())) {
            this.msg().send(p, "noche-llena", "max", String.valueOf(this.set.maxMembers()));
            return;
        }
        if (!this.active.members.containsKey(id)) {
            this.active.members.put(id, p.getName());
            if (this.current != null) {
                // a mitad de fase: en disco solo el miembro nuevo, no lo que va pasando en la fase
                this.store.addMember(this.active.id, id, p.getName());
            } else {
                this.store.save(this.active);
            }
        }
        this.toSala(p);
    }

    private void activate(NightState s) {
        this.active = s;
        this.current = null;
        this.resetTimers();
        this.lastBoard = List.of();
        this.vote = null;
        this.rewardShown.clear();
        this.ensureHat();
    }

    /** ¿Están hechas todas sus fases y la sala donde se espera? La de Hogwarts es parte de la estación. */
    private boolean built(NightStory story) {
        World w = this.hubWorld();
        return story.sections().stream().allMatch(this.plugin.maps()::containsKey)
                && (story != NightStory.INSTITUTO || w != null && Garita.standing(w, story.room()));
    }

    // ------------------------------------------------------------------ sala

    /** Cada 10 ticks: salida, altar de la vela, círculo de listos y tablón. */
    public void tick() {
        this.step++;
        if (!this.worksChecked) {
            this.recoverWorks();
        }
        this.exitDoor();
        if (this.active == null || this.current != null) {
            return;
        }
        List<Player> present = this.present(null);
        if (present.isEmpty()) {
            this.release();
            return;
        }
        if (this.step % 20 == 0) {
            this.ensureHat();
        }
        this.sortHats(present);
        this.rewardItems(present);
        this.shrine(present);
        if (this.pending) {
            if (this.step % 2 == 0) {
                this.beginPhase();
            }
        } else {
            this.ready(present);
        }
        if (this.active != null && this.current == null && this.step % 2 == 0) {
            this.board();
        }
    }

    /**
     * Si el servidor se cayó a mitad de fase, lo que puso (caldero, brasero) sigue en el castillo: se deshace al
     * arrancar, en cuanto el mundo está cargado.
     */
    private void recoverWorks() {
        Optional<Map.Entry<String, List<String>>> works = this.store.loadWorks();
        if (works.isEmpty()) {
            this.worksChecked = true;
            return;
        }
        World w = Bukkit.getWorld(works.get().getKey());
        if (w == null) {
            return; // aún no está cargado: se reintenta en el siguiente tick
        }
        for (Map.Entry<BlockPos, String> e : BlockRestore.parse(works.get().getValue()).restoreOrder()) {
            BlockPos p = e.getKey();
            try {
                w.getBlockAt(p.x(), p.y(), p.z()).setBlockData(Bukkit.createBlockData(e.getValue()), false);
            } catch (IllegalArgumentException ex) {
                this.plugin.getLogger().warning("Bloque sin deshacer en " + p + ": " + e.getValue());
            }
        }
        this.store.clearWorks();
        this.worksChecked = true;
        this.plugin.getLogger().info("Deshecho lo que dejó a medias una fase de la noche.");
    }

    /** Cualquiera en el hueco de la salida vuelve a la estación (haya noche o no); si es miembro, se guarda. */
    private void exitDoor() {
        World w = this.hubWorld();
        if (w == null) {
            return;
        }
        for (Player p : List.copyOf(w.getPlayers())) {
            UUID id = p.getUniqueId();
            if (inRoom(Sala.exitDoor(), p) && this.plugin.hub().inside(id) && this.plugin.games().gameOf(id).isEmpty()) {
                if (this.active != null && this.current == null && this.active.members.containsKey(id)) {
                    this.store.save(this.active);
                }
                this.plugin.hub().backToHub(p);
            }
        }
    }

    /** Todos los que quedan en la sala, a la estación (la noche se ha acabado o se ha terminado). */
    private void evacuateSala() {
        World w = this.hubWorld();
        if (w == null) {
            return;
        }
        for (Player p : List.copyOf(w.getPlayers())) {
            UUID id = p.getUniqueId();
            if (inRoom(Sala.box(), p) && this.plugin.hub().inside(id) && this.plugin.games().gameOf(id).isEmpty()) {
                this.plugin.hub().backToHub(p);
            }
        }
    }

    private World hubWorld() {
        return this.plugin.hub().hub().map(h -> Bukkit.getWorld(h.world())).orElse(null);
    }

    /** Miembros de la noche que están en la sala (dentro de la estación y en su caja). */
    private List<Player> present(Player except) {
        List<Player> out = new ArrayList<>();
        if (this.active == null) {
            return out;
        }
        Zone box = Sala.absolute(this.active.story.room(), Sala.box());
        for (UUID id : this.active.members.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p != except && p.isOnline() && this.plugin.hub().inside(id)
                    && this.plugin.games().gameOf(id).isEmpty() && in(box, p)) {
                out.add(p);
            }
        }
        return out;
    }

    /** ¿Está en esa parte de la sala, sea la de la noche que sea? */
    private static boolean inRoom(Zone rel, Player p) {
        return NightStory.ALL.stream().anyMatch(s -> in(Sala.absolute(s.room(), rel), p));
    }

    private static boolean in(Zone z, Player p) {
        Location l = p.getLocation();
        return z.contains(l.getX(), l.getY(), l.getZ());
    }

    private void ready(List<Player> present) {
        Zone ring = Sala.absolute(this.active.story.room(), Sala.readyCircle());
        List<Player> eligible = present.stream().filter(p -> !this.active.lost.containsKey(p.getUniqueId())).toList();
        if (eligible.isEmpty()) {
            eligible = present;
        }
        boolean all = eligible.stream().allMatch(p -> in(ring, p));
        boolean any = present.stream().anyMatch(p -> in(ring, p));
        if (!any) {
            this.anyInSince = -1;
        } else if (this.anyInSince < 0) {
            this.anyInSince = this.step;
        }
        if (any && this.step - this.anyInSince >= ANY_STEPS) {
            this.beginPhase();
            return;
        }
        if (!all) {
            this.countdown = -1;
            return;
        }
        this.countdown = this.countdown < 0 ? READY_STEPS : this.countdown - 1;
        if (this.countdown <= 0) {
            this.beginPhase();
        } else if (this.countdown % 2 == 0) {
            Component bar = this.msg().get("noche-listos", "seconds", String.valueOf(this.countdown / 2));
            for (Player p : present) {
                p.sendActionBar(bar);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, SoundCategory.MASTER, 0.6F, 0.8F);
            }
        }
    }

    /** 3 s en el altar con perdidos y velas: −1 vela y vuelve el perdido que más lleva (antes los que están aquí). */
    private void shrine(List<Player> present) {
        Zone z = Sala.absolute(this.active.story.room(), Sala.candleShrine());
        for (Player p : present) {
            UUID id = p.getUniqueId();
            if (!in(z, p)) {
                this.shrine.remove(id);
                this.shrineUsed.remove(id);
                continue;
            }
            if (this.shrineUsed.contains(id) || this.shrine.merge(id, 1, Integer::sum) < SHRINE_STEPS) {
                continue;
            }
            this.shrine.remove(id);
            this.shrineUsed.add(id);
            Set<UUID> here = new HashSet<>();
            present.forEach(q -> here.add(q.getUniqueId()));
            Optional<UUID> who = this.active.lost.entrySet().stream()
                    .sorted(Comparator.<Map.Entry<UUID, Integer>, Boolean>comparing(e -> !here.contains(e.getKey()))
                            .thenComparing(Map.Entry::getValue))
                    .map(Map.Entry::getKey).findFirst();
            if (who.isEmpty() || !NightRules.spendForLost(this.active, who.get())) {
                this.msg().send(p, "noche-velas", "candles", String.valueOf(this.active.candles));
                continue;
            }
            this.store.save(this.active);
            String name = this.active.members.getOrDefault(who.get(), "?");
            for (Player q : present) {
                this.msg().send(q, "noche-vela-gastada", "player", name);
                q.playSound(q.getLocation(), Sound.BLOCK_CANDLE_EXTINGUISH, SoundCategory.MASTER, 1F, 0.8F);
            }
        }
    }

    private void release() {
        if (this.active != null && this.current == null) {
            this.store.save(this.active);
        }
        BlockPos room = this.story().room();
        this.active = null;
        this.current = null;
        this.vote = null;
        this.resetTimers();
        this.writeBoard(room, java.util.Collections.nCopies(32, ""));
        this.lastBoard = List.of();
    }

    // ------------------------------------------------------------------ casas y objetos (1.10)

    private Location hatLocation() {
        World w = this.hubWorld();
        if (w == null) {
            return null;
        }
        BlockPos h = Sala.hatStand();
        BlockPos o = this.story().room();
        return new Location(w, o.x() + h.x(), o.y() + h.y(), o.z() + h.z());
    }

    /** El atril y lo que flota encima (el sombrero, o una llave): si la sala es de la 1.9 y no tiene atril, se pone. */
    private void ensureHat() {
        Location at = this.hatLocation();
        if (at == null || !at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
            return;
        }
        Block b = at.getBlock();
        if (b.getType() != Material.LECTERN) {
            b.setBlockData(Bukkit.createBlockData("minecraft:lectern[facing=west]"), false);
        }
        if (this.hat == null || !this.hat.isValid() || this.hat.getLocation().distanceSquared(at) > 9) { // > 9: el de la otra noche
            if (this.hat != null) {
                this.hat.remove();
            }
            // tras un /slender reload puede quedar el de antes (no se guarda, pero sigue ahí hasta reiniciar)
            for (org.bukkit.entity.Entity e : at.getWorld().getNearbyEntities(at.clone().add(0.5, 1, 0.5), 2, 2, 2)) {
                if (e.getScoreboardTags().contains("slender_hat")) {
                    e.remove();
                }
            }
            ItemStack stand = new ItemStack(this.props().stand());
            stand.editMeta(m -> {
                if (m instanceof org.bukkit.inventory.meta.LeatherArmorMeta lm) {
                    lm.setColor(org.bukkit.Color.fromRGB(0x5A3A1E));
                }
            });
            this.hat = at.getWorld().spawn(at.clone().add(0.5, 1.25, 0.5), org.bukkit.entity.ItemDisplay.class, d -> {
                d.setItemStack(stand);
                d.setPersistent(false);
                d.getScoreboardTags().add("slender_hat");
            });
        }
    }

    /** Quien está en la sala sin casa recibe una del Sombrero (al azar, sin repetir mientras queden libres). */
    private void sortHats(List<Player> present) {
        NightState s = this.active;
        boolean changed = false;
        for (Player p : present) {
            if (s.loadouts.containsKey(p.getUniqueId())) {
                continue;
            }
            this.ensureHat();
            this.assignHouse(s, p);
            changed = true;
        }
        if (changed) {
            this.store.save(s);
        }
    }

    private dev.two.slender.night.items.Loadout assignHouse(NightState s, Player p) {
        dev.two.slender.night.items.House h = dev.two.slender.night.items.SortingHat.assign(
                s.loadouts.values().stream().map(dev.two.slender.night.items.Loadout::house).toList(), this.random);
        dev.two.slender.night.items.Loadout l = new dev.two.slender.night.items.Loadout(h);
        s.loadouts.put(p.getUniqueId(), l);
        String name = this.msg().raw("objeto-casa-" + h.key());
        p.showTitle(Title.title(this.msg().get("objeto-sombrero", "color", h.color(), "house", name.toUpperCase(Locale.ROOT)),
                Component.empty(), Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofSeconds(1))));
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.MASTER, 1F, 0.8F);
        this.msg().send(p, "objeto-casa", "color", h.color(), "house", name);
        this.msg().send(p, "objeto-pasiva-" + h.key());
        return l;
    }

    /** Tras ganar una fase: 3 cartas para cada uno y 2 opciones para el voto de grupo. */
    private void offerRewards(NightState s) {
        for (dev.two.slender.night.items.Loadout l : s.loadouts.values()) {
            l.offer(dev.two.slender.night.items.RewardCards.draw(l));
        }
        s.voteOptions.clear();
        s.voteOptions.addAll(dev.two.slender.night.items.GroupVote.options(this.random));
        this.vote = new dev.two.slender.night.items.GroupVote(s.voteOptions);
        this.rewardShown.clear();
    }

    private dev.two.slender.night.items.GroupVote vote() {
        if (this.vote == null && this.active != null && !this.active.voteOptions.isEmpty()) {
            this.vote = new dev.two.slender.night.items.GroupVote(this.active.voteOptions);
        }
        return this.vote;
    }

    private boolean pendingFor(UUID id) {
        dev.two.slender.night.items.Loadout l = this.active.loadouts.get(id);
        dev.two.slender.night.items.GroupVote v = this.vote();
        return l != null && !l.pendingCards().isEmpty() || v != null && !v.voted(id);
    }

    /** Objeto "Recompensa" en el hueco 7 mientras quede algo por elegir; el menú se abre solo la primera vez. */
    private void rewardItems(List<Player> present) {
        for (Player p : present) {
            UUID id = p.getUniqueId();
            ItemStack cur = p.getInventory().getItem(dev.two.slender.night.items.Hotbar.REWARD);
            if (this.pendingFor(id)) {
                if (!dev.two.slender.night.items.NightItems.isReward(cur)) {
                    p.getInventory().setItem(dev.two.slender.night.items.Hotbar.REWARD,
                            dev.two.slender.night.items.NightItems.reward(this.msg()));
                }
                if (this.rewardShown.add(id)) {
                    this.openReward(p);
                }
            } else if (dev.two.slender.night.items.NightItems.isReward(cur)) {
                p.getInventory().setItem(dev.two.slender.night.items.Hotbar.REWARD, null);
            }
        }
    }

    public void openReward(Player p) {
        if (this.active == null || this.current != null) {
            return;
        }
        dev.two.slender.night.items.Loadout l = this.active.loadouts.get(p.getUniqueId());
        MenuHolder h = new MenuHolder(MenuHolder.Type.REWARD, null);
        Inventory inv = Bukkit.createInventory(h, 27, this.msg().get("objeto-recompensa-titulo"));
        h.setInventory(inv);
        int[] cs = dev.two.slender.night.items.RewardMenu.cardSlots();
        List<dev.two.slender.night.items.RewardCard> cards = l == null ? List.of() : l.pendingCards();
        for (int i = 0; i < cards.size() && i < cs.length; i++) {
            dev.two.slender.night.items.RewardCard c = cards.get(i);
            Material icon = switch (c) {
                case UPGRADE_ITEM -> Material.EXPERIENCE_BOTTLE;
                case UPGRADE_PASSIVE -> Material.ENCHANTED_BOOK;
                case RARE -> Material.AMETHYST_SHARD;
                case OTHER_ITEM -> Material.CHEST;
                case FROGS -> this.props().treat();
            };
            Component name = this.msg().get("objeto-carta-" + c.key(), "item",
                    this.msg().raw("objeto-" + l.house().kit().key()));
            inv.setItem(cs[i], icon(icon, name));
        }
        dev.two.slender.night.items.GroupVote v = this.vote();
        if (v != null) {
            int[] vs = dev.two.slender.night.items.RewardMenu.voteSlots();
            for (int i = 0; i < v.options().size() && i < vs.length; i++) {
                inv.setItem(vs[i], icon(v.voted(p.getUniqueId()) ? Material.GRAY_DYE : Material.BEACON,
                        this.msg().get("objeto-voto-" + v.options().get(i).key())));
            }
        }
        p.openInventory(inv);
    }

    private static ItemStack icon(Material m, Component name) {
        ItemStack it = new ItemStack(m);
        it.editMeta(meta -> meta.displayName(name.decoration(TextDecoration.ITALIC, false)));
        return it;
    }

    public void rewardClick(Player p, int slot) {
        if (this.active == null || this.current != null) {
            return;
        }
        UUID id = p.getUniqueId();
        dev.two.slender.night.items.Loadout l = this.active.loadouts.get(id);
        Optional<Integer> card = dev.two.slender.night.items.RewardMenu.cardAt(slot);
        Optional<Integer> opt = dev.two.slender.night.items.RewardMenu.voteAt(slot);
        boolean changed = false;
        if (card.isPresent() && l != null && card.get() < l.pendingCards().size()) {
            dev.two.slender.night.items.RewardCard c = l.pendingCards().get(card.get());
            Optional<dev.two.slender.night.items.FoundItem> won = dev.two.slender.night.items.RewardCards.apply(l, c, this.random);
            this.msg().send(p, "objeto-elegido", "card", this.msg().raw("objeto-carta-" + c.key())
                    .replace("{item}", this.msg().raw("objeto-" + l.house().kit().key())));
            won.ifPresent(f -> this.msg().send(p, "objeto-tocado", "item", this.msg().raw("objeto-" + f.type().key()),
                    "level", String.valueOf(f.level())));
            this.store.save(this.active);
            changed = true;
        }
        dev.two.slender.night.items.GroupVote v = this.vote();
        if (opt.isPresent() && v != null && v.vote(id, opt.get())) {
            this.msg().send(p, "objeto-votado", "bonus", this.msg().raw("objeto-voto-" + v.options().get(opt.get()).key()));
            changed = true;
        }
        if (changed) {
            Bukkit.getScheduler().runTask(this.plugin, () -> {
                if (this.pendingFor(id)) {
                    this.openReward(p);
                } else {
                    p.closeInventory();
                }
            });
        }
    }

    /** Al empezar la fase: cartas pendientes al azar, casas que falten y el resultado del voto. */
    private void settleRewards(List<Player> players) {
        NightState s = this.active;
        for (Player p : players) {
            if (!s.loadouts.containsKey(p.getUniqueId())) {
                this.assignHouse(s, p);
            }
            // ya no hay nada que elegir, y al cambiar de sitio no se cierra solo: taparía el principio de la fase
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof MenuHolder) {
                p.closeInventory();
            }
        }
        for (dev.two.slender.night.items.Loadout l : s.loadouts.values()) {
            List<dev.two.slender.night.items.RewardCard> cards = l.pendingCards();
            if (!cards.isEmpty()) {
                dev.two.slender.night.items.RewardCards.apply(l, cards.get(this.random.nextInt(cards.size())), this.random);
            }
        }
        dev.two.slender.night.items.GroupVote v = this.vote();
        if (v != null) {
            s.nextBonus = v.winner(this.random);
            String bonus = this.msg().raw("objeto-voto-" + s.nextBonus.key());
            players.forEach(p -> this.msg().send(p, "objeto-voto", "bonus", bonus));
        }
        s.voteOptions.clear();
        this.vote = null;
        this.rewardShown.clear();
    }

    /** Clic en el atril del Sombrero: la ficha de tu casa. */
    public boolean hatClick(Player p, Block b) {
        Location at = this.hatLocation();
        if (at == null || !b.getLocation().equals(at.getBlock().getLocation())) {
            return false;
        }
        dev.two.slender.night.items.Loadout l = this.active == null ? null : this.active.loadouts.get(p.getUniqueId());
        if (l == null) {
            this.msg().send(p, "objeto-sin-casa");
            return true;
        }
        String found = l.found().isEmpty() ? "-" : String.join(", ", l.found().stream()
                .map(f -> this.msg().raw("objeto-" + f.type().key()) + " " + f.level()).toList());
        this.msg().send(p, "objeto-ficha", "color", l.house().color(), "house", this.msg().raw("objeto-casa-" + l.house().key()),
                "item", this.msg().raw("objeto-" + l.house().kit().key()), "level", String.valueOf(l.itemLevel()),
                "passive", String.valueOf(l.passiveLevel()), "found", found);
        return true;
    }

    private void resetTimers() {
        this.countdown = -1;
        this.anyInSince = -1;
        this.pending = false;
        this.shrine.clear();
        this.shrineUsed.clear();
    }

    private Location salaSpawn() {
        World w = this.hubWorld();
        if (w == null) {
            return null;
        }
        Loc l = Sala.spawn(this.story().room());
        return new Location(w, l.x(), l.y(), l.z(), l.yaw(), 0F);
    }

    /** A la sala (pasando por la estación si hace falta). */
    private boolean toSala(Player p) {
        UUID id = p.getUniqueId();
        Optional<Game> g = this.plugin.games().gameOf(id);
        if (g.isPresent() && g.get().hooks() == null) {
            this.plugin.games().leave(p);
        }
        Location spawn = this.salaSpawn();
        if (spawn == null || !this.plugin.hub().enter(p)) {
            if (spawn == null) {
                this.msg().send(p, "hub-missing");
            }
            return false;
        }
        this.plugin.hub().sendTo(p, spawn);
        return true;
    }

    // ------------------------------------------------------------------ fases

    private void beginPhase() {
        this.countdown = -1;
        this.anyInSince = -1;
        NightState s = this.active;
        String section = s.story.sectionOf(s.phase);
        Optional<MapBuilder> b = this.plugin.builds().builder(section);
        List<Player> players = this.present(null);
        if (players.isEmpty()) {
            this.pending = false;
            return;
        }
        if (!(b.orElse(null) instanceof PhaseMap map) || !this.plugin.maps().containsKey(section)) {
            this.pending = false;
            players.forEach(p -> this.msg().send(p, "noche-sin-hogwarts"));
            return;
        }
        Set<UUID> spectators = new LinkedHashSet<>();
        for (Player p : players) {
            if (s.lost.containsKey(p.getUniqueId())) {
                spectators.add(p.getUniqueId());
            }
        }
        if (spectators.size() == players.size()) {
            // sin nadie vivo en la sala, los perdidos vuelven: una fase sin supervivientes no tiene sentido
            spectators.forEach(s.lost::remove);
            spectators.clear();
        }
        this.settleRewards(players);
        this.store.save(s);
        NightPhase phase = new NightPhase(this::phaseFinished, s, new NightPlan(this.set, s.story), this.set, this.plugin.cfg(), map, spectators,
                players.size() - spectators.size(), players.stream().map(Player::getUniqueId).toList());
        String worldName = this.plugin.maps().get(section).world();
        phase.journal(r -> {
            if (r.isEmpty()) {
                this.store.clearWorks();
            } else {
                this.store.saveWorks(worldName, r.serialize());
            }
        });
        this.current = phase;
        Optional<String> err = this.plugin.games().startPhase(section, players, phase);
        if (err.isPresent()) {
            this.current = null;
            if ("busy".equals(err.get())) {
                if (!this.pending) {
                    String name = this.plugin.menu().nameOf(section);
                    players.forEach(p -> this.msg().send(p, "noche-esperando", "name", name));
                }
                this.pending = true;
            } else {
                this.pending = false;
                players.forEach(p -> this.msg().send(p, "noche-sin-hogwarts"));
            }
            return;
        }
        this.pending = false;
        if (this.current != phase) {
            return; // la fase ya ha acabado (p. ej. nadie pudo entrar)
        }
        Title t = Title.title(this.msg().get("noche-fase-numero", "n", String.valueOf(s.phase)),
                this.msg().get("noche-fase-lugar", "name", this.plugin.menu().nameOf(section)),
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1)));
        for (Player p : players) {
            p.showTitle(t);
            this.msg().send(p, "noche-diario-" + s.phase);
            if (spectators.contains(p.getUniqueId())) {
                this.msg().send(p, "noche-perdido", "player", p.getName());
            }
        }
    }

    /** Lo llama la fase al acabar (desde Game.reset). */
    public void phaseFinished(NightPhase phase, PhaseResult r) {
        if (phase != this.current || this.active == null) {
            return;
        }
        this.current = null;
        NightState s = this.active;
        List<Player> online = r.participants().stream().map(Bukkit::getPlayer).filter(Objects::nonNull)
                .filter(Player::isOnline).toList();
        if (phase.missionFailedNow()) {
            online.forEach(p -> this.msg().send(p, "noche-mision-fallida"));
        }
        boolean nobody = s.members.keySet().stream().map(Bukkit::getPlayer).noneMatch(Objects::nonNull);
        PhaseOutcome o = new PhaseOutcome(r.aborted() || phase.aborted() || nobody || online.isEmpty(),
                r.winner() == Game.Winner.SURVIVORS, phase.rescued(), phase.lostNow());
        switch (NightRules.afterPhase(s, o, this.set.candlesMax())) {
            case NEXT_PHASE -> {
                s.nextBonus = null; // el bono de grupo valía para esta fase
                this.offerRewards(s);
                this.store.save(s);
                for (Player p : online) {
                    this.msg().send(p, "noche-fase-ganada");
                    this.toSala(p);
                }
                for (UUID lost : s.lost.keySet()) {
                    String name = s.members.getOrDefault(lost, "?");
                    online.forEach(p -> this.msg().send(p, "noche-perdido", "player", name));
                }
            }
            case REPEAT -> {
                s.nextBonus = null;
                this.store.save(s);
                for (Player p : online) {
                    this.msg().send(p, "noche-fase-perdida", "candles", String.valueOf(s.candles));
                    this.toSala(p);
                }
            }
            case NIGHT_WON -> {
                this.plugin.recorder().nightWon(online, s.story); // integración: la noche superada queda en el diario
                this.ending(s, online, "noche-final-bueno", NamedTextColor.GOLD);
            }
            case NIGHT_LOST -> this.ending(s, online, "noche-final-malo", NamedTextColor.DARK_RED);
            case ANNULLED -> {
                // lo guardado es la noche al empezar la fase: lo que pasó en ella no cuenta
                online.forEach(this.plugin.hub()::backToHub);
                this.resetTimers();
                if (phase.aborted()) {
                    this.active = null;
                    this.evacuateSala();
                } else {
                    // se fueron todos de la fase: si queda alguien esperando en la sala, la noche sigue (spec §9)
                    this.active = this.store.load(s.id).orElse(null);
                }
            }
        }
        this.lastBoard = List.of();
    }

    private void ending(NightState s, List<Player> online, String key, NamedTextColor color) {
        String text = plain(this.msg().get(key));
        int dot = text.indexOf('.');
        Component head = Component.text(dot > 0 ? text.substring(0, dot) : text, color);
        Title t = Title.title(head, Component.empty(), Title.Times.times(Duration.ofSeconds(1), Duration.ofSeconds(5),
                Duration.ofSeconds(2)));
        for (Player p : online) {
            this.msg().send(p, key);
            p.showTitle(t);
            this.plugin.hub().backToHub(p);
        }
        this.store.delete(s.id);
        this.active = null;
        this.resetTimers();
        this.evacuateSala();
        this.writeBoard(s.story.room(), java.util.Collections.nCopies(32, ""));
    }

    // ------------------------------------------------------------------ tablón

    private void board() {
        NightState s = this.active;
        String section = s.story.sectionOf(s.phase);
        String mission = plain(this.msg().get("noche-mision-" + s.mission.type().name().toLowerCase(Locale.ROOT)));
        String state = s.mission.done() ? "cumplida" : s.mission.failed() ? "fallida"
                : s.mission.progress() + "/" + s.mission.goal();
        List<String> lines = NightMenu.board(s.phase, this.plugin.menu().nameOf(section), s.candles, this.set.candlesMax(),
                mission, state, plain(this.msg().get("noche-diario-titulo")), NightMenu.entry(plain(this.msg().get("noche-diario-" + s.phase))));
        if (!lines.equals(this.lastBoard)) {
            this.writeBoard(s.story.room(), lines);
            this.lastBoard = lines;
        }
    }

    private void writeBoard(BlockPos o, List<String> lines) {
        World w = this.hubWorld();
        if (w == null) {
            return;
        }
        List<BlockPos> signs = Sala.boardSigns();
        for (int i = 0; i < signs.size(); i++) {
            BlockPos rel = signs.get(i);
            if (!w.isChunkLoaded(o.x() + rel.x() >> 4, o.z() + rel.z() >> 4)) {
                continue;
            }
            Block b = w.getBlockAt(o.x() + rel.x(), o.y() + rel.y(), o.z() + rel.z());
            if (b.getState() instanceof Sign sign) {
                SignSide side = sign.getSide(Side.FRONT);
                for (int j = 0; j < 4; j++) {
                    side.line(j, Component.text(lines.get(i * 4 + j)));
                }
                side.setGlowingText(true);
                sign.update(false, false);
            }
        }
    }

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    // ------------------------------------------------------------------ salidas, apagado y comandos

    /** Al salir del servidor o del mundo (después de que la estación lo haya soltado). */
    public void left(Player p) {
        UUID id = p.getUniqueId();
        this.menus.remove(id);
        this.shrine.remove(id);
        this.shrineUsed.remove(id);
        if (this.active != null && this.current == null && this.active.members.containsKey(id)
                && this.present(p).isEmpty()) {
            this.release();
        }
    }

    /** Al apagar o recargar: la fase en curso se anula; la noche queda guardada como estaba al empezarla. */
    public void shutdown() {
        this.terminate();
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
    }

    public void terminate() {
        if (this.active == null) {
            return;
        }
        if (this.current != null) {
            NightPhase phase = this.current;
            phase.abort();
            this.plugin.games().stop(phase.sectionId());
            // stop → reset → phaseFinished (ANNULLED) los manda a la estación y libera la noche
            if (this.current == phase) {
                this.current = null;
                this.active = null;
                this.resetTimers();
                this.evacuateSala();
            }
            return;
        }
        this.release();
        this.evacuateSala();
    }

    public String status() {
        NightState s = this.active;
        if (s == null) {
            return null;
        }
        String mission = s.mission.type().name().toLowerCase(Locale.ROOT) + " " + s.mission.progress() + "/" + s.mission.goal()
                + (s.mission.failed() ? " (fallida)" : "");
        List<String> members = new ArrayList<>();
        s.members.forEach((id, name) -> {
            dev.two.slender.night.items.Loadout l = s.loadouts.get(id);
            members.add(l == null ? name : name + " (" + this.msg().raw("objeto-casa-" + l.house().key()) + " "
                    + l.itemLevel() + "/" + l.passiveLevel() + (l.found().isEmpty() ? "" : ", " + l.found().size() + " obj.") + ")");
        });
        return this.msg().fill("noche-estado", "phase", s.phase + (this.current != null ? " (en juego)" : ""),
                "candles", String.valueOf(s.candles), "members", String.join(", ", members), "mission", mission);
    }

    /** /slender noche dar: pone un objeto guardado a un miembro (para probar). Devuelve el aviso de por qué no, si no puede. */
    public Optional<String> give(Player target, dev.two.slender.night.items.FoundItem f) {
        if (this.active == null) {
            return Optional.of("noche-ninguna");
        }
        dev.two.slender.night.items.Loadout l = this.active.loadouts.get(target.getUniqueId());
        if (l == null) {
            return Optional.of("objeto-no-juega");
        }
        if (!l.addFound(f)) {
            return Optional.of("objeto-lleno-otro");
        }
        // en una partida suelta, a mitad de otra cosa, solo se le guarda
        if (this.plugin.games().gameOf(target.getUniqueId()).filter(g -> g.hooks() != null).isPresent()) {
            dev.two.slender.night.items.NightItems.layout(target, l, this.msg(), this.props());
        } else if (this.current != null) {
            // con una fase en marcha no se guarda la noche entera (lo de la fase no cuenta si se anula)
            this.store.addFound(this.active.id, target.getUniqueId(), f);
        } else {
            this.store.save(this.active);
        }
        return Optional.empty();
    }

    public boolean setPhase(int n) {
        if (this.active == null || this.current != null || n < 1 || n > this.active.story.phases()) {
            return false;
        }
        this.active.phase = n;
        this.resetTimers();
        this.store.save(this.active);
        this.lastBoard = List.of();
        return true;
    }
}
