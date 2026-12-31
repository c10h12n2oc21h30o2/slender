package dev.two.slender.night;

import dev.two.slender.game.Game;
import dev.two.slender.game.Hud;
import dev.two.slender.game.LostHead;
import dev.two.slender.logic.HeadRace;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Cazar cabezas, contra quien juega solo (1.21): la primera vez de la fase que va a morir, Slender le quita la suya y lo deja
 * volver a por ella. Hasta que él llega no ronda, y mientras le falta a su dueño, todo lo demás calla.
 */
final class HeadTheft {
    private enum Step { NOT_YET, FALLING, RACING, BACK, DONE }

    /** Hasta cuándo se le aparta, cada segundo (ticks): lo que sobra al acabar es el respiro. */
    private static final int AWAY = 60;
    private static final int QUIET = 30;
    /** Cada cuánto se le repite que así no puede (ticks). */
    private static final int NAG = 60;

    private final NightSettings.Headless set;
    private Step step = Step.NOT_YET;
    private Player p;
    private LostHead head;
    private HeadRace race;
    /** Cuándo llega él a por ella (segundos de partida). */
    private double comes;
    private long nagAt;

    HeadTheft(NightSettings.Headless set) {
        this.set = set;
    }

    /** Va a morir: true = esta vez no. Sin camino conocido o sin sitio donde despertar no hay carrera justa, y muere. */
    boolean caught(Game g, Player p) {
        if (this.step != Step.NOT_YET) {
            return false;
        }
        Optional<LostHead> lost = g.loseHead(p, this.set.near(), this.set.far());
        if (lost.isEmpty()) {
            return false;
        }
        this.step = Step.FALLING;
        this.p = p;
        this.head = lost.get();
        g.knockOut(p, this.head.wake(), () -> this.wake(g));
        this.second(g);
        return true;
    }

    private void wake(Game g) {
        if (this.step != Step.FALLING) {
            return;
        }
        this.step = Step.RACING;
        double now = now(g);
        this.comes = now + this.set.seconds();
        this.race = new HeadRace(this.set.seconds(), now);
        this.head.show();
        Hud.title(this.p, g.msg().get("noche-sin-cabeza"), 10, 50, 15);
    }

    /** Cada 2 ticks. */
    void tick(Game g) {
        if (this.step != Step.RACING) {
            return;
        }
        double now = now(g);
        this.head.feel(this.race, now);
        HeadRace.Event e = this.race.step(now, this.head.away(), this.head.hint().distance(), g.spokenTo(this.p));
        switch (e.kind()) {
            case CALL -> this.head.call(e.line());
            case FOUND -> {
                this.step = Step.BACK;
                this.head.take();
                Hud.title(this.p, g.msg().get("noche-cabeza-puesta"), 5, 40, 15);
            }
            case LOST -> {
                this.stop();
                g.kill(this.p, "caught");
            }
            case NOTHING -> {
            }
        }
    }

    /** Cada segundo: él, lejos; y cuando llega y no la encuentra, se le oye. */
    void second(Game g) {
        if (!this.on()) {
            return;
        }
        if (this.missing()) {
            g.scares().hold(this.p, g.tick(), g.tick() + QUIET);
        } else if (now(g) >= this.comes) {
            this.head.scream();
            g.msg().send(this.p, "noche-cabeza-tarde");
            this.stop();
            return;
        }
        if (g.director() != null) {
            g.director().banish(g.tick() + AWAY);
        }
    }

    /** ¿Está pasando? Desde que cae hasta que él se encuentra el sitio vacío. */
    boolean on() {
        return this.missing() || this.step == Step.BACK;
    }

    /** ¿Le falta la cabeza? */
    boolean missing() {
        return this.step == Step.FALLING || this.step == Step.RACING;
    }

    /** Sin ella, ni páginas ni salida. Se le recuerda, pero no a cada paso. */
    boolean whole(Game g, Player p) {
        if (!this.missing() || !p.equals(this.p)) {
            return true;
        }
        if (g.tick() >= this.nagAt) {
            this.nagAt = g.tick() + NAG;
            g.msg().send(p, "noche-sin-cabeza-no");
        }
        return false;
    }

    /** Hacia dónde está y lo que queda; null si no le falta. */
    Component status(Game g) {
        return this.step != Step.RACING ? null : Hud.hint(g.msg(), "noche-sin-cabeza-rastro", this.head.hint(),
                "seconds", String.valueOf(this.race.left(now(g))));
    }

    void stop() {
        if (this.head != null) {
            this.head.remove();
            this.head = null;
        }
        this.step = Step.DONE;
    }

    private static double now(Game g) {
        return g.tick() / 20.0;
    }
}
