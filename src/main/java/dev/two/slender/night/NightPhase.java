package dev.two.slender.night;

import dev.two.slender.logic.SoloRules;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.game.Game;
import dev.two.slender.game.GameState;
import dev.two.slender.game.MapAmbience;
import dev.two.slender.game.PhaseHooks;
import dev.two.slender.game.PhaseResult;
import dev.two.slender.game.SightService;
import dev.two.slender.logic.Vec3;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.PhaseMap;
import dev.two.slender.map.SpotRules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/** Una fase de la noche sobre una sección de su mapa: cabezas, caldero, misión, Snitch y poderes (spec §6–8). */
public final class NightPhase implements PhaseHooks {
    private final BiConsumer<NightPhase, PhaseResult> onDone;
    private final NightState state;
    private final NightPlan plan;
    private final NightSettings set;
    private final SlenderConfig cfg;
    private final PhaseMap section;
    /** Con qué pinta sale cada cosa en esta noche. */
    private final Props props;
    private final Set<UUID> spectators;
    private final int players;
    private final int phase;
    private final Random random = new Random();
    private final Map<UUID, Item> headItems = new HashMap<>();
    private final BlockRestore placed = new BlockRestore();
    private HeadLedger heads;
    private Ritual ritual;
    private NightPowers powers;
    private SoloPowers solo;
    private Location altar;
    private boolean ritualLured;
    private Cat cat;
    private Item card;
    private BlockPos brazier;
    private SnitchMotion snitch;
    private ItemDisplay snitchDisplay;
    private double snitchNextAt = Double.MAX_VALUE;
    private double snitchUntil;
    private boolean aborted;
    private boolean missionFailedNow;
    /** Avisa de lo puesto en el mundo (vacío al deshacerlo), para apuntarlo en disco por si el servidor se cae. */
    private java.util.function.Consumer<BlockRestore> journal = r -> {
    };
    // casas y objetos (1.10)
    private final Map<UUID, dev.two.slender.night.items.Loadout> loadouts;
    private final dev.two.slender.night.items.GroupBonus bonus;
    private dev.two.slender.night.items.ItemEffects effects;
    private final java.util.Set<BlockPos> chests = new java.util.HashSet<>();
    private int powerSteps;
    private Game game;
    /** El timbre, si suena en esta fase, y las casas que se encienden. */
    private NightBell bell;
    private HouseLights village;

    public NightPhase(BiConsumer<NightPhase, PhaseResult> onDone, NightState state, NightPlan plan, NightSettings set,
                      SlenderConfig cfg, PhaseMap section, Set<UUID> spectators, int players,
                      java.util.Collection<UUID> participants) {
        this.onDone = onDone;
        this.state = state;
        this.plan = plan;
        this.set = set;
        this.cfg = cfg;
        this.section = section;
        this.props = Props.of(state.story);
        this.spectators = Set.copyOf(spectators);
        this.players = players;
        this.phase = state.phase;
        this.loadouts = state.loadouts;
        this.bonus = state.nextBonus;
        // el poder del grupo tiene que saberse ya: Game fija la estática de cada uno antes de onStart
        List<dev.two.slender.night.items.Loadout> inPhase = new java.util.ArrayList<>();
        for (UUID id : participants) {
            if (this.loadouts.get(id) != null) {
                inPhase.add(this.loadouts.get(id));
            }
        }
        this.powerSteps = dev.two.slender.night.items.GroupPower.steps(inPhase, set.items().levelsPerStep());
        this.solo = new SoloPowers(plan, this.phase, false);
    }

    private dev.two.slender.night.items.ItemSettings items() {
        return this.set.items();
    }

    private dev.two.slender.night.items.Loadout loadout(UUID id) {
        return this.loadouts.get(id);
    }

    public int phase() {
        return this.phase;
    }

    public String sectionId() {
        return this.section.id();
    }

    /** Marca la fase como anulada (reload, terminar): al acabar no cuenta ni gasta vela. */
    public void abort() {
        this.aborted = true;
    }

    public boolean aborted() {
        return this.aborted;
    }

    /** La misión ha quedado imposible al acabar esta fase (lo avisa NightManager a quien sigue conectado). */
    public boolean missionFailedNow() {
        return this.missionFailedNow;
    }

    public void journal(java.util.function.Consumer<BlockRestore> j) {
        this.journal = j;
    }

    public Set<UUID> rescued() {
        return this.heads == null ? Set.of() : this.heads.rescued();
    }

    public Set<UUID> lostNow() {
        return this.heads == null ? Set.of() : this.heads.lostAtEnd();
    }

    // ------------------------------------------------------------------ reglas

    @Override
    public int pages(int spots) {
        return this.plan.pages(this.phase, this.players, spots);
    }

    @Override
    public int timeSeconds(int pages) {
        return this.plan.timeSeconds(this.phase, pages);
    }

    @Override
    public double aggression(int collected, int total, double secsSincePage, boolean escape, SoloRules rules) {
        double a = this.plan.aggression(this.phase, collected, total, secsSincePage, escape, rules)
                + dev.two.slender.night.items.GroupPower.aggression(this.powerSteps, this.items().powerAggression());
        if (this.bonus == dev.two.slender.night.items.GroupBonus.SLOWER_SLENDER) {
            a -= 0.5;
        }
        return Math.max(0, a);
    }

    @Override
    public double dusk(double done) {
        return dev.two.slender.logic.Dusk.night(this.phase, this.state.story.phases(), done);
    }

    @Override
    public boolean dormantAllowed() {
        return this.plan.dormantAllowed(this.phase);
    }

    @Override
    public double staticFactor() {
        return this.plan.staticFactor(this.phase)
                * dev.two.slender.night.items.GroupPower.staticFactor(this.powerSteps, this.items().powerStatic());
    }

    @Override
    public boolean targetable(UUID id) {
        return this.effects == null || this.game == null || this.effects.targetable(this.game, id);
    }

    @Override
    public double staticRate(UUID id) {
        double r = dev.two.slender.night.items.Passives.staticRate(this.loadout(id), this.items());
        return this.effects == null ? r : r * this.effects.staticRate(id);
    }

    @Override
    public boolean onUseItem(Game g, Player p, ItemStack item) {
        UUID id = p.getUniqueId();
        dev.two.slender.night.items.Loadout l = this.loadout(id);
        Optional<dev.two.slender.night.items.ItemType> type = dev.two.slender.night.items.NightItems.typeOf(item);
        if (l == null || type.isEmpty() || this.heads == null || !this.heads.alive(id) || this.effects == null) {
            return true;
        }
        if (dev.two.slender.night.items.NightItems.KIT.equals(dev.two.slender.night.items.NightItems.originOf(item))) {
            if (l.charges() <= 0) {
                g.msg().send(p, "objeto-sin-cargas", "item", g.msg().raw("objeto-" + l.house().kit().key()));
            } else if (this.effects.use(g, p, l.house().kit(), l.itemLevel())) {
                l.useCharge();
            }
        } else {
            Optional<Integer> idx = dev.two.slender.night.items.NightItems.foundIndex(item);
            if (idx.isPresent() && idx.get() < l.found().size()) {
                dev.two.slender.night.items.FoundItem f = l.found().get(idx.get());
                if (f.type() == type.get() && this.effects.use(g, p, f.type(), f.level())) {
                    l.removeFound(idx.get());
                }
            }
        }
        dev.two.slender.night.items.NightItems.layout(p, l, g.msg(), this.props);
        return true;
    }

    @Override
    public boolean startsAsSpectator(UUID id) {
        return this.spectators.contains(id);
    }

    // ------------------------------------------------------------------ ciclo

    @Override
    public void onStart(Game g) {
        World w = g.world();
        List<UUID> alive = g.aliveSurvivors().stream().map(Player::getUniqueId).toList();
        this.heads = new HeadLedger(alive);
        this.ritual = new Ritual(this.set.altar().seconds(), this.set.altar().radius(), this.set.altar().cooldown());
        this.game = g;
        this.powers = new NightPowers(this.plan, this.set, this.cfg, this.phase, this.heads,
                id -> Optional.ofNullable(this.headItems.get(id)).filter(Item::isValid),
                id -> dev.two.slender.night.items.Passives.sprintBonus(this.loadout(id), this.items()));
        this.solo = new SoloPowers(this.plan, this.phase, alive.size() == 1);
        this.effects = new dev.two.slender.night.items.ItemEffects(this.items(), g.msg(), this.props, this.cfg);
        this.startItems(g, w);
        BlockPos a = this.section.altarWorld();
        if (a != null) {
            this.altar = new Location(w, a.x(), a.y(), a.z());
            this.place(w, a, "minecraft:soul_campfire[lit=true]");
            this.place(w, new BlockPos(a.x(), a.y() + 1, a.z()), "minecraft:cauldron");
        }
        if (this.state.mission.appearsIn(this.phase)) {
            this.spawnMission(g, w);
        }
        if (this.state.story.rings(this.phase) && this.cfg.bell.on()) {
            this.bell = new NightBell(this.cfg.bell, this.set.sprint().distance(), this.now(g), this.random);
        }
        if (!this.section.houses().isEmpty()) {
            this.village = new HouseLights(this.section, (p, block) -> this.place(w, p, block));
        }
        this.section.plates().stream().skip(this.players).forEach(p -> this.place(w, p, "minecraft:air"));
        if (this.state.snitchPhase == this.phase && !this.state.snitchCaught) {
            this.snitchNextAt = this.now(g) + this.between(this.set.snitch().everyMin(), this.set.snitch().everyMax());
        }
    }

    @Override
    public void onTick(Game g) {
        this.solo.tick(g);
        if (!this.solo.busy()) {
            this.powers.tick(g);
        }
        this.effects.tick(g);
        if (g.tick() % 40 == 0) {
            this.sparkles(g);
        }
        if (this.snitch != null) {
            this.tickSnitch(g);
        }
        if (this.bell != null) {
            this.bell.tick(g, () -> this.bellWaits(g));
        }
        if (this.village != null) {
            this.village.tick(g);
        }
    }

    /** El timbre no pilla a nadie con otra cosa encima: él a la vista o persiguiendo, un ritual, una cabeza por recuperar. En la huida no suena. */
    private boolean bellWaits(Game g) {
        dev.two.slender.game.Director d = g.director();
        return g.state() != GameState.PLAYING || this.solo.busy() || this.ritual.running() || this.headMissing(g)
                || d != null && (d.suspended() || d.observed(g.aliveSurvivors()));
    }

    private boolean headMissing(Game g) {
        return java.util.stream.Stream.concat(this.heads.onGround().stream(),
                g.aliveSurvivors().stream().flatMap(p -> this.heads.carriedBy(p.getUniqueId()).stream())).anyMatch(id -> Bukkit.getPlayer(id) != null);
    }

    @Override
    public void onSecond(Game g) {
        this.tickRitual(g);
        this.solo.second(g);
        if (!this.solo.busy()) {
            this.powers.second(g);
        }
        double now = this.now(g);
        if (this.snitch == null && now >= this.snitchNextAt) {
            this.spawnSnitch(g);
        } else if (this.snitch != null && now >= this.snitchUntil) {
            this.removeSnitch();
            this.snitchNextAt = now + this.between(this.set.snitch().everyMin(), this.set.snitch().everyMax());
        }
        if (this.altar != null) {
            for (Item it : this.headItems.values()) {
                Location l = it.getLocation();
                if (it.isValid() && (Places.outside(l.getX(), l.getY(), l.getZ(), g.map().min(), g.map().max(), g.map().fallY())
                        || this.section.flooded() && it.isInWater())) {
                    it.teleport(this.besideAltar());
                    it.setVelocity(new Vector());
                }
            }
        }
    }

    @Override
    public boolean onCaught(Game g, Player p) {
        return this.solo.caught(g, p);
    }

    @Override
    public boolean whole(Game g, Player p) {
        return this.solo.whole(g, p);
    }

    @Override
    public net.kyori.adventure.text.Component status(Game g) {
        return this.solo.status(g);
    }

    @Override
    public boolean clockStopped(Game g) {
        return this.solo.clockStopped();
    }

    @Override
    public void onEnd(Game g) {
        this.solo.stop(g);
        this.bell = null;
        if (this.effects != null) {
            this.effects.cleanup(g);
        }
    }

    @Override
    public void onKill(Game g, Player p) {
        if (this.effects != null) {
            this.effects.forget(p.getUniqueId());
        }
        this.solo.stop(g);
        this.dropHeads(g, p.getUniqueId(), p, p.getLocation());
    }

    @Override
    public void onLeave(Game g, UUID id, Location last) {
        if (this.effects != null) {
            this.effects.left(id);
        }
        this.solo.stop(g);
        // si ha salido del mundo (/spawn, /home…), last está en otro mundo: las cabezas van al caldero
        this.dropHeads(g, id, Bukkit.getPlayer(id), Places.dropSpot(last, g.world(),
                this.altar == null ? null : this.besideAltar()));
    }

    @Override
    public void onEscape(Game g, Player p) {
        if (this.effects != null) {
            this.effects.forget(p.getUniqueId());
        }
        this.solo.stop(g);
        List<UUID> saved = this.heads.escaped(p.getUniqueId());
        removeHeads(p, saved);
    }

    @Override
    public boolean onInteractBlock(Game g, Player p, Block b) {
        BlockPos at = new BlockPos(b.getX(), b.getY(), b.getZ());
        if (this.altar != null && at.x() == this.altar.getBlockX() && at.z() == this.altar.getBlockZ()
                && (at.y() == this.altar.getBlockY() || at.y() == this.altar.getBlockY() + 1)) {
            Optional<UUID> owner = HeadItems.ownerOf(p.getInventory().getItemInMainHand());
            if (owner.isPresent() && this.heads.carriedBy(p.getUniqueId()).contains(owner.get())) {
                double now = this.now(g);
                double secs = dev.two.slender.night.items.Passives.ritualSeconds(this.loadout(p.getUniqueId()),
                        this.set.altar().seconds(), this.items());
                switch (this.ritual.tryStart(p.getUniqueId(), owner.get(), now, canReturn(g, owner.get()), secs)) {
                    case STARTED -> {
                        this.ritualLured = false;
                        g.msg().send(p, "noche-ritual", "seconds", String.valueOf((int) Math.ceil(secs)));
                    }
                    case COOLDOWN -> g.msg().send(p, "noche-caldero-espera", "seconds",
                            String.valueOf((int) Math.ceil(this.ritual.cooldownLeft(now))));
                    case OWNER_GONE -> g.msg().send(p, "noche-caldero-ausente", "player", this.nameOf(owner.get()));
                    default -> {
                    }
                }
            }
            return true;
        }
        if (this.chests.contains(at)) {
            this.openChest(g, p, b, at);
            return true;
        }
        if (at.equals(this.brazier) && b.getBlockData() instanceof Lightable l && !l.isLit()) {
            if (this.missionFound(g, p) != MissionRules.Found.IGNORED) {
                l.setLit(true);
                b.setBlockData(l, false);
                w(g).playSound(b.getLocation(), Sound.ITEM_FIRECHARGE_USE, SoundCategory.BLOCKS, 1F, 1F);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean onInteractEntity(Game g, Player p, Entity e) {
        if (this.cat != null && e.equals(this.cat)) {
            if (this.missionFound(g, p) != MissionRules.Found.IGNORED) {
                this.cat.remove();
                this.cat = null;
            }
            return true;
        }
        return false;
    }

    @Override
    public Pickup onPickup(Game g, Player p, Item item) {
        Optional<UUID> owner = HeadItems.ownerOf(item.getItemStack());
        if (owner.isPresent()) {
            if (this.heads.pickUp(owner.get(), p.getUniqueId())) {
                this.headItems.remove(owner.get());
                g.msg().send(p, "noche-cabeza", "player", this.nameOf(owner.get()));
                return Pickup.ALLOW;
            }
            if (this.heads.alive(p.getUniqueId()) && this.heads.full(p.getUniqueId())) {
                p.sendActionBar(g.msg().get("noche-cabezas-llenas"));
            }
            return Pickup.DENY;
        }
        if (HeadItems.isCard(item.getItemStack())) {
            if (this.missionFound(g, p) != MissionRules.Found.IGNORED) {
                item.remove();
                this.card = null;
            }
            return Pickup.DENY;
        }
        return Pickup.IGNORE;
    }

    @Override
    public void onCleanup(Game g) {
        World w = g.world();
        for (Map.Entry<BlockPos, String> e : this.placed.restoreOrder()) {
            BlockPos p = e.getKey();
            w.getBlockAt(p.x(), p.y(), p.z()).setBlockData(Bukkit.createBlockData(e.getValue()), false);
        }
        this.placed.clear();
        this.journal.accept(this.placed);
        this.headItems.values().forEach(Entity::remove);
        this.headItems.clear();
        if (this.cat != null) {
            this.cat.remove();
        }
        if (this.card != null) {
            this.card.remove();
        }
        this.removeSnitch();
        if (this.powers != null) {
            this.powers.cleanup(g);
        }
        this.solo.stop(g);
        if (this.effects != null) {
            this.effects.cleanup(g);
        }
        this.chests.clear();
    }

    @Override
    public void onFinish(Game g, PhaseResult r) {
        boolean won = !this.aborted && !r.aborted() && r.winner() == Game.Winner.SURVIVORS;
        if (won) {
            // los jugadores ya han salido de la partida: el aviso lo da NightManager
            this.missionFailedNow = MissionRules.endPhase(this.state);
        }
        this.onDone.accept(this, r);
    }

    // ------------------------------------------------------------------ casas y objetos

    /** Al empezar: cargas del kit, objetos en la barra, poder del grupo y baúles (spec B §7). */
    private void startItems(Game g, World w) {
        dev.two.slender.night.items.ItemSettings is = this.items();
        int kitBonus = this.bonus == dev.two.slender.night.items.GroupBonus.KIT_CHARGE ? 1 : 0;
        for (UUID id : g.participantIds()) {
            dev.two.slender.night.items.Loadout l = this.loadout(id);
            if (l == null) {
                continue;
            }
            l.recharge(kitBonus);
            Player p = Bukkit.getPlayer(id);
            if (p != null && !this.spectators.contains(id)) {
                dev.two.slender.night.items.NightItems.layout(p, l, g.msg(), this.props);
            }
        }
        int n = is.chests() + (this.bonus == dev.two.slender.night.items.GroupBonus.EXTRA_CHEST ? 1 : 0);
        List<BlockPos> candidates = new java.util.ArrayList<>();
        Location back = this.altar == null ? null : this.besideAltar();
        for (int i = 0; i < 400 && this.section.floorCount() > 0; i++) {
            BlockPos c = this.section.floorWorld(this.random.nextInt(this.section.floorCount()));
            // ni donde aparece quien vuelve por el caldero
            if (this.clearCell(w, c) && (back == null || Math.hypot(c.x() + 0.5 - back.getX(), c.z() + 0.5 - back.getZ()) > 2)) {
                candidates.add(c);
            }
        }
        for (BlockPos c : dev.two.slender.night.items.ChestSpots.pick(n, candidates, 20, this.section.spawnCellsWorld(), 15,
                this.random)) {
            this.place(w, c, "minecraft:chest[facing=" + new String[]{"north", "south", "east", "west"}[this.random.nextInt(4)] + "]");
            this.chests.add(c);
        }
    }

    /** Hueco a la altura de la cabeza: aire, o la luz ambiental invisible de Hogwarts. */
    static boolean headFree(Material m) {
        return m == Material.AIR || m == Material.CAVE_AIR || m == Material.LIGHT;
    }

    private boolean clearCell(World w, BlockPos c) {
        return w.getBlockAt(c.x(), c.y(), c.z()).getType().isAir() && headFree(w.getBlockAt(c.x(), c.y() + 1, c.z()).getType())
                && w.getBlockAt(c.x(), c.y() - 1, c.z()).getType().isSolid();
    }

    private void openChest(Game g, Player p, Block b, BlockPos at) {
        dev.two.slender.night.items.Loadout l = this.loadout(p.getUniqueId());
        if (l == null || !this.heads.alive(p.getUniqueId())) {
            return;
        }
        if (l.found().size() >= dev.two.slender.night.items.Loadout.MAX_FOUND) {
            g.msg().send(p, "objeto-lleno");
            return;
        }
        dev.two.slender.night.items.FoundItem f = dev.two.slender.night.items.ChestLoot.roll(l.house(), this.items().chestRare(),
                this.random);
        l.addFound(f);
        this.chests.remove(at);
        b.setType(Material.AIR, false);
        Location c = b.getLocation().add(0.5, 0.5, 0.5);
        b.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, c, 15, 0.4, 0.4, 0.4, 0);
        b.getWorld().playSound(c, Sound.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, 1F, 1F);
        g.msg().send(p, "objeto-baul", "item", g.msg().raw("objeto-" + f.type().key()), "level", String.valueOf(f.level()));
        dev.two.slender.night.items.NightItems.layout(p, l, g.msg(), this.props);
    }

    /** Chispas en las páginas cercanas, solo para quien las ve (Ravenclaw o el voto de grupo). */
    private void sparkles(Game g) {
        boolean group = this.bonus == dev.two.slender.night.items.GroupBonus.SPARKLES;
        List<double[]> pages = g.remainingPages();
        for (Player p : g.aliveSurvivors()) {
            double range = dev.two.slender.night.items.Passives.sparkles(this.loadout(p.getUniqueId()), this.items(), group);
            if (range <= 0) {
                continue;
            }
            Location at = p.getLocation();
            for (double[] f : pages) {
                if (Math.hypot(f[0] - at.getX(), f[2] - at.getZ()) <= range && Math.abs(f[1] - at.getY()) <= range) {
                    p.spawnParticle(Particle.END_ROD, f[0], f[1] + 1.5, f[2], 6, 0.25, 0.25, 0.25, 0.005);
                }
            }
        }
    }

    // ------------------------------------------------------------------ cabezas y caldero

    private void dropHeads(Game g, UUID who, Player p, Location at) {
        List<UUID> owners = this.heads.died(who);
        if (p != null) {
            removeHeads(p, owners);
        }
        for (UUID owner : owners) {
            Player o = Bukkit.getPlayer(owner);
            if (o == null || at == null) {
                continue;
            }
            Item it = at.getWorld().dropItem(at, HeadItems.make(o), i -> {
                i.setGlowing(true);
                i.setUnlimitedLifetime(true);
                i.setPersistent(false);
                i.setInvulnerable(true);
                i.setPickupDelay(20);
                i.setVelocity(new Vector());
                i.getScoreboardTags().add(NightPowers.TAG);
            });
            this.headItems.put(owner, it);
        }
    }

    private static void removeHeads(Player p, List<UUID> owners) {
        ItemStack[] inv = p.getInventory().getContents();
        for (int i = 0; i < inv.length; i++) {
            Optional<UUID> o = HeadItems.ownerOf(inv[i]);
            if (o.isPresent() && owners.contains(o.get())) {
                p.getInventory().setItem(i, null);
            }
        }
    }

    private void tickRitual(Game g) {
        if (!this.ritual.running() || this.altar == null) {
            return;
        }
        Player carrier = Bukkit.getPlayer(this.ritual.carrier());
        double dist = carrier == null || !carrier.getWorld().equals(this.altar.getWorld()) ? 999
                : horizontal(carrier.getLocation(), this.altar.clone().add(0.5, 0, 0.5));
        double now = this.now(g);
        switch (this.ritual.tick(now, dist, carrier != null && this.heads.alive(carrier.getUniqueId()))) {
            case RUNNING -> {
                int left = (int) Math.ceil(this.ritual.length() * (1 - this.ritual.progress(now)));
                carrier.sendActionBar(g.msg().get("noche-ritual", "seconds", String.valueOf(left)));
                Location top = this.altar.clone().add(0.5, 1.6, 0.5);
                this.altar.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, top, 12, 0.3, 0.4, 0.3, 0.02);
                this.altar.getWorld().playSound(top, Sound.BLOCK_BEACON_AMBIENT, SoundCategory.BLOCKS, 1.2F, 0.6F);
                if (!this.ritualLured && g.director() != null) {
                    g.director().lureTo(this.altar);
                    this.ritualLured = true;
                }
            }
            case DONE -> {
                UUID owner = this.ritual.owner();
                if (!canReturn(g, owner)) {
                    // se ha ido durante el ritual: la cabeza no se gasta
                    g.msg().send(carrier, "noche-caldero-ausente", "player", this.nameOf(owner));
                    return;
                }
                removeHeads(carrier, List.of(owner));
                this.heads.revived(owner);
                g.revive(owner, this.besideAltar(), dev.two.slender.night.items.Passives.reviveBattery(
                        this.loadout(carrier.getUniqueId()), this.set.altar().battery(), this.items()));
                Player back = Bukkit.getPlayer(owner);
                dev.two.slender.night.items.Loadout bl = this.loadout(owner);
                if (back != null && bl != null) {
                    dev.two.slender.night.items.NightItems.layout(back, bl, g.msg(), this.props);
                }
                for (Player p : g.online()) {
                    g.msg().send(p, "noche-revivido", "player", this.nameOf(owner));
                }
            }
            default -> {
            }
        }
    }

    /** El dueño de la cabeza sigue conectado y en la fase (muerto), así que el caldero puede devolverlo. */
    private static boolean canReturn(Game g, UUID owner) {
        return Bukkit.getPlayer(owner) != null && g.stateOf(owner) != null;
    }

    private Location besideAltar() {
        return this.altar.clone().add(1.5, 0, 0.5);
    }

    private static double horizontal(Location a, Location b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    // ------------------------------------------------------------------ misión y Snitch

    private void spawnMission(Game g, World w) {
        Optional<BlockPos> spot = this.clearFloor(w, 20);
        if (spot.isEmpty()) {
            return;
        }
        BlockPos at = spot.get();
        Location loc = new Location(w, at.x() + 0.5, at.y(), at.z() + 0.5);
        switch (this.state.mission.type()) {
            case NORRIS -> this.cat = w.spawn(loc, Cat.class, c -> {
                c.setSitting(true);
                c.setAI(false);
                c.setInvulnerable(true);
                c.setSilent(true);
                c.setPersistent(false);
                c.getScoreboardTags().add(NightPowers.TAG);
                if (!this.props.pet().isEmpty()) {
                    c.customName(net.kyori.adventure.text.Component.text(this.props.pet()));
                    c.setCatType(Cat.Type.ALL_BLACK);
                    c.setTamed(true);
                    c.setCollarColor(org.bukkit.DyeColor.LIGHT_BLUE);
                }
            });
            case CROMOS -> this.card = w.dropItem(loc, HeadItems.card(this.props), i -> {
                i.setUnlimitedLifetime(true);
                i.setPersistent(false);
                i.setInvulnerable(true);
                i.setVelocity(new Vector());
                i.getScoreboardTags().add(NightPowers.TAG);
            });
            case BRASEROS -> {
                this.place(w, at, "minecraft:" + this.props.candleBase(this.state.mission.phases().indexOf(this.phase)));
                this.brazier = new BlockPos(at.x(), at.y() + 1, at.z());
                this.place(w, this.brazier, "minecraft:" + this.props.candle());
            }
        }
    }

    private MissionRules.Found missionFound(Game g, Player who) {
        MissionRules.Found f = MissionRules.find(this.state, this.heads, who.getUniqueId(), this.set.candlesMax());
        if (f == MissionRules.Found.REWARDED) {
            for (Player p : g.online()) {
                g.msg().send(p, "noche-mision-hecha");
            }
        }
        return f;
    }

    private void gainCandle() {
        Candles c = new Candles(this.state.candles, this.set.candlesMax());
        c.gain();
        this.state.candles = c.count();
    }

    private void spawnSnitch(Game g) {
        BlockPos at = this.floorAwayFromSpawns(15);
        Vec3 start = new Vec3(at.x() + 0.5, at.y() + 0.5, at.z() + 0.5);
        this.snitch = new SnitchMotion(start, this.random);
        this.snitchUntil = this.now(g) + this.set.snitch().duration();
        World w = g.world();
        this.snitchDisplay = w.spawn(new Location(w, start.x(), start.y(), start.z()), ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(this.props.light().item()));
            d.setGlowing(true);
            d.setPersistent(false);
            d.getScoreboardTags().add(NightPowers.TAG);
        });
    }

    private void tickSnitch(Game g) {
        World w = g.world();
        String mapId = g.map().id();
        Vec3 nearest = null;
        double best = Double.MAX_VALUE;
        for (Player p : g.aliveSurvivors()) {
            Vec3 v = SightService.vec(p.getLocation().add(0, 0.9, 0));
            double d = v.distance(this.snitch.pos());
            if (d < best) {
                best = d;
                nearest = v;
            }
            if (this.snitch.caught(v, this.set.snitch().catchDist())) {
                this.state.snitchCaught = true;
                this.gainCandle();
                for (Player o : g.online()) {
                    g.msg().send(o, "noche-snitch", "player", p.getName());
                    o.playSound(o.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.MASTER, 1F, 1.6F);
                }
                this.removeSnitch();
                this.snitchNextAt = Double.MAX_VALUE;
                return;
            }
        }
        this.snitch.step(0.1, nearest, this.set.snitch().flee(), this.set.snitch().speed(), (x, y, z) -> SpotRules.allows(mapId, x, y, z));
        Vec3 pos = this.snitch.pos();
        Location loc = new Location(w, pos.x(), pos.y(), pos.z());
        if (this.snitchDisplay != null && this.snitchDisplay.isValid()) {
            this.snitchDisplay.teleport(loc);
        }
        w.spawnParticle(this.props.light().trail(), loc, 2, 0.1, 0.1, 0.1, 0);
        if (g.tick() % 10 == 0) {
            w.playSound(loc, MapAmbience.named(this.props.light().hum()), SoundCategory.AMBIENT, 0.8F, (float) this.props.light().pitch());
        }
    }

    private void removeSnitch() {
        if (this.snitchDisplay != null) {
            this.snitchDisplay.remove();
            this.snitchDisplay = null;
        }
        this.snitch = null;
    }

    // ------------------------------------------------------------------ utilidades

    /**
     * Celda de suelo libre de verdad (aire a los pies y en la cabeza, algo sólido debajo): la mayoría de celdas de
     * suelo son escaleras, losas, alfombras, puertas o escalas, que no se pueden pisar con un brasero. Primero lejos
     * de los spawns; si no, en cualquier sitio.
     */
    private Optional<BlockPos> clearFloor(World w, double minDist) {
        List<BlockPos> spawns = this.section.spawnCellsWorld();
        java.util.function.Predicate<BlockPos> clear = c -> w.getBlockAt(c.x(), c.y(), c.z()).getType().isAir()
                && headFree(w.getBlockAt(c.x(), c.y() + 1, c.z()).getType())
                && w.getBlockAt(c.x(), c.y() - 1, c.z()).getType().isSolid();
        Optional<BlockPos> far = NightSpots.pick(this.section.floorCount(), this.section::floorWorld,
                c -> spawns.stream().allMatch(s -> Math.hypot(s.x() - c.x(), s.z() - c.z()) >= minDist) && clear.test(c),
                this.random, 300);
        return far.isPresent() ? far
                : NightSpots.pick(this.section.floorCount(), this.section::floorWorld, clear, this.random, 300);
    }

    private BlockPos floorAwayFromSpawns(double minDist) {
        List<BlockPos> spawns = this.section.spawnCellsWorld();
        BlockPos pick = this.section.floorWorld(this.random.nextInt(this.section.floorCount()));
        for (int i = 0; i < 60; i++) {
            BlockPos c = this.section.floorWorld(this.random.nextInt(this.section.floorCount()));
            boolean far = spawns.stream().allMatch(s -> Math.hypot(s.x() - c.x(), s.z() - c.z()) >= minDist);
            if (far) {
                return c;
            }
            pick = c;
        }
        return pick;
    }

    /** Pone un bloque y apunta lo que había, para dejarlo igual al acabar (escaleras, puertas, escalas…). */
    private void place(World w, BlockPos p, String state) {
        Block b = w.getBlockAt(p.x(), p.y(), p.z());
        this.placed.record(p, b.getBlockData().getAsString());
        this.journal.accept(this.placed);
        b.setBlockData(Bukkit.createBlockData(state), false);
    }

    private double now(Game g) {
        return g.tick() / 20.0;
    }

    private double between(double a, double b) {
        return a + this.random.nextDouble() * (b - a);
    }

    private String nameOf(UUID id) {
        String n = this.state.members.get(id);
        return n != null ? n : Optional.ofNullable(Bukkit.getOfflinePlayer(id).getName()).orElse("?");
    }

    private static World w(Game g) {
        return g.world();
    }
}
