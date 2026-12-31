package dev.two.slender.night;

import dev.two.slender.game.Game;
import dev.two.slender.game.GameState;
import dev.two.slender.game.SurvivorState;
import dev.two.slender.game.TwinBody;
import dev.two.slender.logic.Trail;
import dev.two.slender.logic.Twin;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Suplantar, contra quien juega solo (1.21): de vez en cuando, alguien con su nombre y su linterna repite el camino que acaba
 * de hacer. Alumbrado se deshace; si lo alcanza, es él. Mientras está, Slender no ronda y los sustos de siempre esperan.
 */
final class Doppelganger {
    /** Cada cuánto se apunta por dónde va (segundos). */
    private static final double EVERY = 0.1;
    /** Hasta cuándo se aparta a Slender, cada segundo (ticks): lo que sobra al irse es el respiro. */
    private static final int AWAY = 100;
    private static final int QUIET = 30;
    /** Cada cuánto le dice que se dé la vuelta, si no lo ha visto (segundos). */
    private static final double WHISPERS = 8;

    private final NightSettings.Lookalike set;
    private final double frequency;
    private final Trail trail;
    private Twin twin;
    private TwinBody body;
    private int breaks;
    private double readyAt = -1;
    private double whisperAt;
    /** El primero que ve se le explica: sin título, que lo taparía. */
    private boolean told;
    private boolean telling;

    /** @param frequency cuántas veces más a menudo que al estrenarse */
    Doppelganger(NightSettings.Lookalike set, double frequency) {
        this.set = set;
        this.frequency = frequency;
        this.trail = Twin.trail(set.behind(), set.speed(), set.duration(), EVERY);
    }

    /** Cada 2 ticks. */
    void tick(Game g, Player p) {
        Location l = p.getLocation();
        this.trail.add(new Trail.Step(l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch(), p.isSneaking()));
        if (this.twin == null) {
            return;
        }
        if (g.state() == GameState.ESCAPE || this.trail.breaks() != this.breaks) {
            this.stop(g);
            return;
        }
        if (!this.told && this.body.seen()) {
            this.told = true;
            this.telling = true;
            g.msg().send(p, "noche-doble");
        }
        switch (this.twin.step(now(g), this.body.lit(), this.body.away())) {
            case WALK -> this.body.walk(this.trail.at(this.twin.along()));
            case LIT -> this.body.tremble(this.twin.fading());
            case FADE, GONE -> {
                this.body.fade();
                this.stop(g);
            }
            case TOUCH -> {
                this.stop(g);
                g.scares().jumpscare(p, g.tick(), g.random());
                SurvivorState st = g.stateOf(p.getUniqueId());
                st.stat.bump(Twin.bump(st.stat.value(), this.set.staticBump()) - st.stat.value());
            }
        }
    }

    /** Cada segundo: si está, los demás se apartan; si no, puede que venga. */
    void second(Game g, Player p) {
        double now = now(g);
        if (this.readyAt < 0) {
            this.readyAt = now + this.set.cooldown() / 2;
        }
        if (this.twin == null && now >= this.readyAt && this.mayCome(g, p)
                && AbilityClock.roll(this.set.chance(), this.frequency, 1, g.random().nextDouble())) {
            this.come(g, p, now);
        }
        if (this.twin != null) {
            g.director().banish(g.tick() + AWAY);
            g.scares().hold(p, g.tick(), g.tick() + QUIET);
            if (now >= this.whisperAt && !g.spokenTo(p) && !this.body.seen()) {
                this.whisperAt = now + WHISPERS;
                this.body.whisper();
            }
        }
    }

    /** Ni huyendo, ni con Slender o un susto delante, ni si aún no ha andado bastante. */
    private boolean mayCome(Game g, Player p) {
        return g.state() == GameState.PLAYING && g.director() != null && !g.director().suspended() && !g.director().observed(List.of(p))
                && !g.scares().showing(p.getUniqueId()) && this.trail.end() - this.trail.start() >= this.set.behind();
    }

    private void come(Game g, Player p, double now) {
        double from = this.trail.end() - this.set.behind();
        g.twin(p, this.trail.at(from)).ifPresent(b -> {
            this.body = b;
            this.twin = new Twin(from, this.set.speed(), this.set.light(), this.set.duration(), now);
            this.breaks = this.trail.breaks();
            this.whisperAt = now + 2;
        });
    }

    boolean on() {
        return this.twin != null;
    }

    /** Qué hacer con él, junto a la batería, la primera vez; null, nada. */
    Component status(Game g) {
        return this.telling ? g.msg().get("noche-doble-barra") : null;
    }

    void stop(Game g) {
        if (this.twin != null) {
            this.body.remove();
            this.body = null;
            this.twin = null;
            this.telling = false;
            this.readyAt = now(g) + this.set.cooldown();
        }
    }

    private static double now(Game g) {
        return g.tick() / 20.0;
    }
}
