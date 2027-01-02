package dev.two.slender.night;

import dev.two.slender.game.Director;
import dev.two.slender.game.Game;
import dev.two.slender.game.Hud;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** El timbre en una fase: lo que se oye y lo que hace él según {@link BellRule}. */
final class NightBell {
    /** Sus pasos al pasar: por dónde empieza y a cuánto le queda del lado más cercano (bloques), y cada cuánto pisa (ticks). */
    private static final double FAR = 15;
    private static final double ASIDE = 5;
    private static final int STRIDE = 12;

    private final BellRule.Settings set;
    private final double lure;
    private final BellRule rule;
    private final Random random;
    /** Por dónde le pasa a cada uno. */
    private final Map<UUID, Walk> walks = new HashMap<>();
    private boolean ringing;
    private long listening;

    private record Walk(Location near, Vector along) {
        Location at(double k) {
            return this.near.clone().add(this.along.clone().multiply(FAR * (2 * k - 1)));
        }
    }

    /** @param lure a cuánto sale del que ha oído (como con quien corre de más) */
    NightBell(BellRule.Settings set, double lure, double now, Random random) {
        this.set = set;
        this.lure = lure;
        this.rule = new BellRule(set, now, random);
        this.random = random;
    }

    /** Cada 2 ticks. */
    void tick(Game g, BooleanSupplier wait) {
        List<Player> alive = g.aliveSurvivors();
        Map<UUID, BellRule.Spot> spots = new HashMap<>();
        if (this.rule.busy()) {
            alive.forEach(p -> spots.put(p.getUniqueId(), new BellRule.Spot(p.getX(), p.getY(), p.getZ(), p.isSneaking())));
        }
        BellRule.Step s = this.rule.step(g.tick() / 20.0, wait, spots);
        switch (s.cue()) {
            case RING -> this.ring(g, alive);
            case LISTEN -> this.listen(g, alive);
            case CALM -> {
                this.quiet();
                if (g.director() != null) {
                    g.director().banish(g.tick() + Math.round(this.set.calm() * 20));
                }
                alive.forEach(p -> g.msg().send(p, "timbre-calma"));
            }
            case END, DROPPED -> this.quiet();
            case NONE -> {
            }
        }
        s.heard().forEach(id -> this.heard(g, id));
        if (this.ringing) {
            for (Player p : alive) {
                p.playSound(p.getLocation(), Sound.BLOCK_BELL_USE, SoundCategory.MASTER, 0.55F, g.tick() % 4 == 0 ? 1.95F : 1.8F);
            }
        } else if (this.rule.busy() && (g.tick() - this.listening) % STRIDE == 0) {
            alive.forEach(p -> this.step(p, (g.tick() - this.listening) / (this.set.listens() * 20)));
        }
    }

    /** Mientras suena y escucha no aparece: está pasando por el pasillo. */
    private void ring(Game g, List<Player> alive) {
        this.ringing = true;
        Director d = g.director();
        if (d != null) {
            d.banish(g.tick() + Math.round((this.set.rings() + this.set.listens()) * 20));
        }
        Component title = g.msg().get("timbre-suena");
        for (Player p : alive) {
            Hud.title(p, title, g.msg().get("timbre-aviso"), 2, (int) Math.round(this.set.rings() * 20), 20);
        }
    }

    private void listen(Game g, List<Player> alive) {
        this.ringing = false;
        this.listening = g.tick();
        for (Player p : alive) {
            double a = this.random.nextDouble() * Math.PI * 2;
            this.walks.put(p.getUniqueId(), new Walk(p.getLocation().add(Math.cos(a) * ASIDE, 0, Math.sin(a) * ASIDE), new Vector(-Math.sin(a), 0, Math.cos(a))));
        }
    }

    private void step(Player p, double k) {
        Walk w = this.walks.get(p.getUniqueId());
        if (w != null && w.near().getWorld() == p.getWorld()) {
            p.playSound(w.at(k), Sound.ENTITY_IRON_GOLEM_STEP, SoundCategory.HOSTILE, 1F, 0.5F);
            p.playSound(w.at(k), Sound.ENTITY_HOGLIN_STEP, SoundCategory.HOSTILE, 0.8F, 0.6F);
        }
    }

    /** Se para en seco, y lo próximo que haga será ir a por él. */
    private void heard(Game g, UUID id) {
        this.walks.remove(id);
        if (g.director() != null) {
            g.director().lurePlayer(id, this.lure);
        }
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            g.msg().send(p, "timbre-oido");
            p.playSound(p.getLocation(), Sound.ENTITY_WARDEN_NEARBY_CLOSER, SoundCategory.HOSTILE, 0.8F, 0.7F);
        }
    }

    private void quiet() {
        this.ringing = false;
        this.walks.clear();
    }
}
