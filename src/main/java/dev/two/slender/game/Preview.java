package dev.two.slender.game;

import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.Showcase;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/**
 * Para mirarla con calma, sin jugar (1.20): la figura delante de uno, en todas sus posturas, y luego la estática. Solo la ve
 * él. El guion, en {@link Showcase}.
 */
public final class Preview {
    /** Lo que espera bajo el suelo a que le carguen la cara (ticks). */
    private static final int LOADS = 6;
    private final Plugin plugin;
    private final Map<UUID, Run> runs = new HashMap<>();

    public Preview(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Con qué la va a ver; vacío si delante de él no hay suelo donde ponerla. */
    public Optional<String> play(Player p, SlenderConfig cfg, Voices voices) {
        Run r = new Run(p, cfg, voices);
        if (r.feet == null) {
            return Optional.empty();
        }
        this.stop(p.getUniqueId());
        this.runs.put(p.getUniqueId(), r);
        r.task = Bukkit.getScheduler().runTaskTimer(this.plugin, r::tick, 1, 1);
        r.open();
        return Optional.of(r.body.seenBy(p));
    }

    private void stop(UUID id) {
        Run r = this.runs.remove(id);
        if (r != null) {
            r.close();
        }
    }

    private final class Run {
        final Player p;
        final Voices voices;
        final SlenderBody body;
        final SnowScreen snow;
        final Location from;
        final Vector ahead;
        /** Donde se pone ahora; null si no ha encontrado suelo. */
        Location feet;
        BukkitTask task;
        int t;

        Run(Player p, SlenderConfig cfg, Voices voices) {
            this.p = p;
            this.voices = voices;
            this.body = new SlenderBody(Preview.this.plugin, cfg, voices);
            this.snow = new SnowScreen(Preview.this.plugin, cfg, voices);
            this.from = p.getLocation();
            double yaw = Math.toRadians(this.from.getYaw());
            this.ahead = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
            this.step();
        }

        /** Al suelo que haya a la distancia que toca; si no lo hay, se queda donde estaba. */
        void step() {
            Location at = SlenderBody.ground(this.from.clone().add(this.ahead.clone().multiply(Showcase.distance(this.t))), 3, 4);
            if (at != null) {
                Location exact = this.from.clone().add(this.ahead.clone().multiply(Showcase.distance(this.t)));
                exact.setY(at.getY());
                exact.setDirection(this.ahead.clone().multiply(-1));
                this.feet = exact;
            }
        }

        void open() {
            this.body.prepare(this.feet, false);
            this.body.showTo(this.p);
            this.body.grow();
        }

        void tick() {
            if (!this.p.isOnline() || this.p.getWorld() != this.from.getWorld() || this.t >= Showcase.END) {
                Preview.this.stop(this.p.getUniqueId());
                return;
            }
            if (this.t >= LOADS && this.t < Showcase.GONE) {
                Location before = this.feet;
                this.step();
                if (this.t == LOADS || before.distanceSquared(this.feet) > 0) {
                    this.body.put(this.feet);
                }
                Showcase.pose(this.t).ifPresent(s -> this.body.pose(s.pose(), s.ticks()));
            } else if (this.t == Showcase.GONE) {
                this.body.remove();
                this.voices.with(this.p, SoundCategory.MASTER, "corte", Voices.FULL);
            }
            if (this.t % 2 == 0 && this.voices.has(this.p)) {
                this.snow.show(this.p, Showcase.frame(this.t));
            }
            this.t++;
        }

        void close() {
            this.task.cancel();
            this.body.remove();
            if (this.p.isOnline()) {
                this.snow.clear(this.p);
            }
        }
    }
}
