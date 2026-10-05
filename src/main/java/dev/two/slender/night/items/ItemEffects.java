package dev.two.slender.night.items;

import dev.two.slender.config.Msg;
import dev.two.slender.game.Game;
import dev.two.slender.game.SightService;
import dev.two.slender.game.SlenderBody;
import dev.two.slender.game.SurvivorState;
import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    private final ItemCounters counters;
    private final Map<UUID, MapView> maps = new HashMap<>();
    private final List<Cloud> clouds = new ArrayList<>();

    private record MapView(int level, double until, double total, BossBar bar) {
    }

    private record Cloud(Location center, double radius, double until, UUID owner, boolean protectsOwner) {
    }

    public ItemEffects(ItemSettings s, Msg msg) {
        this.s = s;
        this.msg = msg;
        this.counters = new ItemCounters(s.lumosWard(), s.dustSeparation(), s.dustMemory());
    }

    private static double now(Game g) {
        return g.tick() / 20.0;
    }

    /** Usa un objeto: true si se ha gastado; false si no ha podido (y ya ha avisado). */
    public boolean use(Game g, Player p, ItemType type, int level) {
        return switch (type) {
            case VARITA -> this.lumos(g, p, level);
            case MAPA -> this.map(g, p, level);
            case CHOCOLATE -> this.chocolate(g, p, level);
            case POLVO -> this.dust(g, p, level);
            default -> false;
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
        at.getWorld().spawnParticle(Particle.FLASH, at, 2, 0, 0, 0, 0);
        at.getWorld().spawnParticle(Particle.END_ROD, at, 60, 0.6, 1.0, 0.6, 0.15);
        at.getWorld().playSound(p.getLocation(), Sound.ENTITY_ILLUSIONER_CAST_SPELL, SoundCategory.PLAYERS, 1.2F, 1.4F);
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
        if (g.remainingPageSpots().isEmpty()) {
            this.msg.send(p, "objeto-mapa-vacio");
            return false;
        }
        this.forget(p.getUniqueId());
        double secs = this.s.mapSeconds(level);
        BossBar bar = BossBar.bossBar(Component.empty(), 1F, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        p.showBossBar(bar);
        this.maps.put(p.getUniqueId(), new MapView(level, now(g) + secs, secs, bar));
        p.playSound(p.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1F, 1F);
        return true;
    }

    private void tickMap(Game g, Player p, MapView v, double now) {
        Location at = p.getLocation();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos b : g.remainingPageSpots()) {
            double d = Math.hypot(b.x() + 0.5 - at.getX(), b.z() + 0.5 - at.getZ());
            if (d < bd) {
                bd = d;
                best = b;
            }
        }
        Component line = best == null ? this.msg.get("objeto-mapa-vacio")
                : this.msg.get("objeto-mapa-pagina", "distance", String.valueOf((int) Math.round(bd)),
                        "arrow", MapArrow.arrow(at.getYaw(), best.x() + 0.5 - at.getX(), best.z() + 0.5 - at.getZ()));
        SlenderBody body = g.body();
        if (v.level() >= 3 && body != null && body.alive() && body.location().getWorld().equals(at.getWorld())) {
            Location b = body.location();
            line = line.append(Component.text("  ")).append(this.msg.get("objeto-mapa-slender",
                    "distance", String.valueOf((int) Math.round(Math.hypot(b.getX() - at.getX(), b.getZ() - at.getZ()))),
                    "arrow", MapArrow.arrow(at.getYaw(), b.getX() - at.getX(), b.getZ() - at.getZ())));
        }
        v.bar().name(line);
        v.bar().progress((float) Math.max(0, Math.min(1, (v.until() - now) / v.total())));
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
                q.playSound(q.getLocation(), Sound.ENTITY_GENERIC_EAT, SoundCategory.PLAYERS, 0.8F, 1.2F);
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
        at.getWorld().playSound(at, Sound.ENTITY_SQUID_SQUIRT, SoundCategory.PLAYERS, 1.2F, 0.6F);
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

    // ---------------------------------------------------------------- cada tick y enganches

    /** Cada vez que la fase hace onTick: barra del mapa, nubes y caducidades. */
    public void tick(Game g) {
        double now = now(g);
        for (var e : new ArrayList<>(this.maps.entrySet())) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null || now >= e.getValue().until()) {
                this.forget(e.getKey());
            } else if (g.tick() % 4 == 0) {
                this.tickMap(g, p, e.getValue(), now);
            }
        }
        this.clouds.removeIf(c -> c.until() <= now);
        if (g.tick() % 4 == 0) {
            for (Cloud c : this.clouds) {
                c.center().getWorld().spawnParticle(Particle.LARGE_SMOKE, c.center().clone().add(0, 1, 0), 25,
                        c.radius() * 0.5, 0.8, c.radius() * 0.5, 0.01);
                c.center().getWorld().spawnParticle(Particle.SQUID_INK, c.center().clone().add(0, 1, 0), 10,
                        c.radius() * 0.5, 0.8, c.radius() * 0.5, 0.01);
            }
        }
    }

    /** ¿Puede Slender elegirlo? No dentro de una nube de polvo. */
    public boolean targetable(Game g, UUID id) {
        Player p = Bukkit.getPlayer(id);
        return p == null || !this.inCloud(p, now(g));
    }

    /** Factor de estática por objetos: el mapa abierto la sube. */
    public double staticRate(UUID id) {
        return this.maps.containsKey(id) ? this.s.mapStatic() : 1.0;
    }

    public void forget(UUID id) {
        MapView v = this.maps.remove(id);
        Player p = Bukkit.getPlayer(id);
        if (v != null && p != null) {
            p.hideBossBar(v.bar());
        }
    }

    public void cleanup(Game g) {
        for (UUID id : new ArrayList<>(this.maps.keySet())) {
            this.forget(id);
        }
        this.clouds.clear();
        this.counters.clear();
    }
}
