package dev.two.slender.night.items;

import dev.two.slender.config.Msg;
import dev.two.slender.game.ExitHint;
import dev.two.slender.game.Game;
import dev.two.slender.game.Hud;
import dev.two.slender.game.MapAmbience;
import dev.two.slender.game.SightService;
import dev.two.slender.game.SlenderBody;
import dev.two.slender.game.SurvivorState;
import dev.two.slender.logic.WayOut;
import dev.two.slender.night.Props;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** Efectos de los objetos de la noche en una fase, con sus contras (spec B §5). */
public final class ItemEffects {
    private final ItemSettings s;
    private final Msg msg;
    /** Cómo suena y qué pinta tiene en esta noche. */
    private final Props props;
    private final ItemCounters counters;
    private final Map<UUID, MapView> maps = new HashMap<>();
    private final List<Cloud> clouds = new ArrayList<>();
    private final dev.two.slender.config.SlenderConfig cfg;
    /** Capa activa: jugador → hasta cuándo. */
    private final Map<UUID, Double> capes = new HashMap<>();
    /** Poción activa: jugador → disfraz (un cuerpo de Slender que le sigue) y hasta cuándo. */
    private final Map<UUID, Disguise> potions = new HashMap<>();

    private record Disguise(SlenderBody body, double until) {
    }

    private record MapView(int level, double until, double total, BossBar bar) {
    }

    private record Cloud(Location center, double radius, double until, UUID owner, boolean protectsOwner) {
    }

    public ItemEffects(ItemSettings s, Msg msg, Props props, dev.two.slender.config.SlenderConfig cfg) {
        this.props = props;
        this.cfg = cfg;
        this.s = s;
        this.msg = msg;
        this.counters = new ItemCounters(s.lumosWard(), s.dustSeparation(), s.dustMemory());
    }

    private Sound sound(ItemType t) {
        return MapAmbience.named(this.props.sound(t));
    }

    private static double now(Game g) {
        return g.tick() / 20.0;
    }

    /** Capa y Poción comparten la invisibilidad: con una activa, la otra (u otra igual) no se puede usar. */
    public static boolean rareBlocked(ItemType type, boolean capeActive, boolean potionActive) {
        return type.rare() && (capeActive || potionActive);
    }

    /** Usa un objeto: true si se ha gastado; false si no ha podido (y ya ha avisado). */
    public boolean use(Game g, Player p, ItemType type, int level) {
        if (rareBlocked(type, this.capes.containsKey(p.getUniqueId()), this.potions.containsKey(p.getUniqueId()))) {
            this.msg.send(p, "objeto-ya-activo");
            return false;
        }
        return switch (type) {
            case VARITA -> this.lumos(g, p, level);
            case MAPA -> this.map(g, p, level);
            case CHOCOLATE -> this.chocolate(g, p, level);
            case POLVO -> this.dust(g, p, level);
            case CAPA -> this.cape(g, p);
            case POCION -> this.potion(g, p);
        };
    }

    // ---------------------------------------------------------------- Varita · Lumos Máxima

    private boolean lumos(Game g, Player p, int level) {
        SlenderBody body = g.body();
        double now = now(g);
        if (body == null || !body.alive() || !body.location().getWorld().equals(p.getWorld())
                || body.location().distance(p.getLocation()) > this.s.lumosRange(level)
                || !g.sight().staticLook(p, body.center(), body.head())) {
            this.msg.send(p, "objeto-lumos-lejos");
            return false;
        }
        if (!this.counters.lumosReady(now)) {
            this.msg.send(p, "objeto-lumos-resiste");
            return false;
        }
        Location at = body.center();
        Particles.spawn(at, Particle.FLASH, 1, 0, 0, 0, 0);
        at.getWorld().spawnParticle(Particle.END_ROD, at, 60, 0.6, 1.0, 0.6, 0.15);
        at.getWorld().playSound(p.getLocation(), this.sound(ItemType.VARITA), SoundCategory.PLAYERS, 1.2F, 1.4F);
        if (g.director() != null) {
            g.director().banish(g.tick() + (long) (this.s.lumosAbsence(level) * 20));
        }
        this.counters.lumosUsed(now);
        SurvivorState st = g.stateOf(p.getUniqueId());
        if (st != null) {
            st.stat.relieve(this.s.lumosStatic());
        }
        this.msg.send(p, "objeto-lumos");
        return true;
    }

    // ---------------------------------------------------------------- Mapa del Merodeador

    private boolean map(Game g, Player p, int level) {
        if (g.remainingPages().isEmpty()) {
            this.msg.send(p, "objeto-mapa-vacio");
            return false;
        }
        this.forgetMap(p.getUniqueId());
        double secs = this.s.mapSeconds(level);
        BossBar bar = BossBar.bossBar(Component.empty(), 1F, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        p.showBossBar(bar);
        this.maps.put(p.getUniqueId(), new MapView(level, now(g) + secs, secs, bar));
        p.playSound(p.getLocation(), this.sound(ItemType.MAPA), SoundCategory.PLAYERS, 1F, 1F);
        return true;
    }

    private void tickMap(Game g, Player p, MapView v, double now) {
        Location at = p.getLocation();
        Component line = this.toPage(g, at).map(h -> Hud.hint(this.msg, "objeto-mapa-pagina", h))
                .orElseGet(() -> this.msg.get("objeto-mapa-vacio"));
        SlenderBody body = g.body();
        if (v.level() >= 3 && body != null && body.alive() && body.location().getWorld().equals(at.getWorld())) {
            Location b = body.location();
            line = line.append(Component.text("  ")).append(Hud.hint(this.msg, "objeto-mapa-slender",
                    ExitHint.from(at.getX(), at.getY(), at.getZ(), at.getYaw(), new double[]{b.getX(), b.getY(), b.getZ()})));
        }
        v.bar().name(line);
        v.bar().progress((float) Math.max(0, Math.min(1, (v.until() - now) / v.total())));
    }

    /** La página más cercana andando y por dónde se va; en línea recta si no se conoce el camino (1.22). Vacío si no quedan. */
    private Optional<ExitHint> toPage(Game g, Location at) {
        double x = at.getX();
        double y = at.getY();
        double z = at.getZ();
        Optional<WayOut.Approach> way = g.wayToPages();
        return way.flatMap(w -> w.place(x, y, z)).map(p -> ExitHint.to(x, y, z, at.getYaw(), p, way.get().from(x, y, z)))
                .or(() -> MapArrow.nearest(g.remainingPages(), x, y, z).map(p -> ExitHint.from(x, y, z, at.getYaw(), p)));
    }

    // ---------------------------------------------------------------- Chocolate

    private boolean chocolate(Game g, Player p, int level) {
        double r = this.s.chocolateRadius(level);
        for (Player q : g.aliveSurvivors()) {
            if (q.equals(p) || q.getWorld().equals(p.getWorld()) && q.getLocation().distance(p.getLocation()) <= r) {
                SurvivorState st = g.stateOf(q.getUniqueId());
                if (st != null) {
                    st.stat.relieve(this.s.chocolateRelief(level));
                }
                q.playSound(q.getLocation(), this.sound(ItemType.CHOCOLATE), SoundCategory.PLAYERS, 0.8F, 1.2F);
                this.msg.send(q, "objeto-chocolate-usado");
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- Polvo peruano

    private boolean dust(Game g, Player p, int level) {
        double now = now(g);
        Location at = p.getLocation();
        if (!this.counters.dustAllowed(SightService.vec(at), now)) {
            this.msg.send(p, "objeto-polvo-disperso");
            return false;
        }
        SlenderBody body = g.body();
        boolean tooClose = body != null && body.alive() && body.location().getWorld().equals(at.getWorld())
                && body.location().distance(at) <= this.s.dustTooClose();
        this.counters.dustUsed(SightService.vec(at), now);
        this.clouds.add(new Cloud(at.clone(), this.s.dustRadius(level), now + this.s.dustSeconds(level), p.getUniqueId(),
                !tooClose));
        at.getWorld().playSound(at, this.sound(ItemType.POLVO), SoundCategory.PLAYERS, 1.2F, 0.6F);
        this.msg.send(p, "objeto-polvo-usado");
        return true;
    }

    private boolean inCloud(Player p, double now) {
        for (Cloud c : this.clouds) {
            if (c.until() > now && c.center().getWorld().equals(p.getWorld())
                    && c.center().distance(p.getLocation()) <= c.radius()
                    && (c.protectsOwner() || !c.owner().equals(p.getUniqueId()))) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Capa de invisibilidad

    private static void invisible(Player p, double seconds) {
        p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY,
                (int) (seconds * 20), 0, false, false, true));
    }

    private boolean cape(Game g, Player p) {
        this.capes.put(p.getUniqueId(), now(g) + this.s.capeSeconds());
        invisible(p, this.s.capeSeconds());
        p.playSound(p.getLocation(), this.sound(ItemType.CAPA), SoundCategory.PLAYERS, 1F, 1.2F);
        this.msg.send(p, "objeto-capa-usada");
        return true;
    }

    private void endCape(UUID id, boolean broken) {
        if (this.capes.remove(id) == null) {
            return;
        }
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY);
            if (broken) {
                this.msg.send(p, "objeto-capa-rota");
            }
        }
    }

    // ---------------------------------------------------------------- Poción multijugos

    private boolean potion(Game g, Player p) {
        SlenderBody fake = new SlenderBody(org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(ItemEffects.class), this.cfg, g.voices());
        fake.spawn(p.getLocation(), true);
        fake.entities().forEach(e -> e.getScoreboardTags().add(dev.two.slender.night.NightPowers.TAG));
        fake.hideFrom(p);
        this.potions.put(p.getUniqueId(), new Disguise(fake, now(g) + this.s.potionSeconds()));
        invisible(p, this.s.potionSeconds());
        p.playSound(p.getLocation(), this.sound(ItemType.POCION), SoundCategory.PLAYERS, 1F, 0.8F);
        this.msg.send(p, "objeto-pocion-usada");
        return true;
    }

    private void endPotion(Game g, UUID id, boolean smelled) {
        Disguise d = this.potions.remove(id);
        if (d == null) {
            return;
        }
        d.body().remove();
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            p.removePotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY);
            if (smelled) {
                this.msg.send(p, "objeto-pocion-acaba");
            }
        }
        if (smelled && g != null && g.director() != null) {
            // al acabarse, Slender le ha olido: es su siguiente objetivo
            g.director().lurePlayer(id, 1.0);
        }
    }

    private void tickRares(Game g, double now) {
        SlenderBody body = g.body();
        boolean bodyAlive = body != null && body.alive();
        for (var e : new ArrayList<>(this.capes.entrySet())) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null || now >= e.getValue()) {
                this.endCape(e.getKey(), false);
            } else if (bodyAlive && p.isSprinting() && body.location().getWorld().equals(p.getWorld())
                    && body.location().distance(p.getLocation()) <= this.s.capeBreak()) {
                this.endCape(e.getKey(), true);
            }
        }
        for (var e : new ArrayList<>(this.potions.entrySet())) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null) {
                this.endPotion(g, e.getKey(), false);
                continue;
            }
            boolean near = bodyAlive && body.location().getWorld().equals(p.getWorld())
                    && body.location().distance(p.getLocation()) <= this.s.potionEnd();
            if (now >= e.getValue().until() || near) {
                this.endPotion(g, e.getKey(), true);
            } else if (e.getValue().body().alive()) {
                SlenderBody fake = e.getValue().body();
                fake.moveTo(p.getLocation(), null);
                List<Player> others = new ArrayList<>(g.aliveSurvivors());
                others.remove(p);
                fake.animate(g.sight().observedByAny(others, fake.center(), fake.head()), g.tick());
            }
        }
    }

    // ---------------------------------------------------------------- cada tick y enganches

    /** Cada vez que la fase hace onTick: barra del mapa, nubes y caducidades. */
    public void tick(Game g) {
        double now = now(g);
        for (var e : new ArrayList<>(this.maps.entrySet())) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null || now >= e.getValue().until()) {
                this.forgetMap(e.getKey());
            } else if (g.tick() % 4 == 0) {
                this.tickMap(g, p, e.getValue(), now);
            }
        }
        this.clouds.removeIf(c -> c.until() <= now);
        this.tickRares(g, now);
        if (g.tick() % 4 == 0) {
            for (Cloud c : this.clouds) {
                int n = 25;
                for (Particle dust : this.props.cloud()) {
                    c.center().getWorld().spawnParticle(dust, c.center().clone().add(0, 1, 0), n, c.radius() * 0.5, 0.8, c.radius() * 0.5, 0.01);
                    n = 10;
                }
            }
        }
    }

    /** ¿Puede Slender elegirlo? No con la Capa, con la Poción ni dentro de una nube de polvo. */
    public boolean targetable(Game g, UUID id) {
        if (this.capes.containsKey(id) || this.potions.containsKey(id)) {
            return false;
        }
        Player p = Bukkit.getPlayer(id);
        return p == null || !this.inCloud(p, now(g));
    }

    /** Factor de estática por objetos: el mapa abierto la sube. */
    public double staticRate(UUID id) {
        return this.maps.containsKey(id) ? this.s.mapStatic() : 1.0;
    }

    public void forget(UUID id) {
        this.endCape(id, false);
        this.endPotion(null, id, false);
        this.forgetMap(id);
    }

    /** Se ha ido de la partida: tampoco queda su nube de polvo. */
    public void left(UUID id) {
        this.forget(id);
        this.clouds.removeIf(c -> c.owner().equals(id));
    }

    private void forgetMap(UUID id) {
        MapView v = this.maps.remove(id);
        Player p = Bukkit.getPlayer(id);
        if (v != null && p != null) {
            p.hideBossBar(v.bar());
        }
    }

    public void cleanup(Game g) {
        for (UUID id : new ArrayList<>(this.maps.keySet())) {
            this.forgetMap(id);
        }
        for (UUID id : new ArrayList<>(this.capes.keySet())) {
            this.endCape(id, false);
        }
        for (UUID id : new ArrayList<>(this.potions.keySet())) {
            this.endPotion(null, id, false);
        }
        this.clouds.clear();
        this.counters.clear();
    }
}
