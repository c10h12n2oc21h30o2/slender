package dev.two.slender.night;

import dev.two.slender.game.Game;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** Los poderes contra quien empieza la fase solo (1.21), en vez de los que necesitan a otro jugador. */
final class SoloPowers {
    /** ¿Los tiene ya, y encendidos? Si la fase la empieza un grupo, ninguno. */
    private final boolean steals;
    private final boolean copies;
    private final HeadTheft theft;
    private final Doppelganger twin;

    SoloPowers(NightPlan plan, int phase, boolean alone) {
        NightSettings set = plan.settings();
        this.steals = alone && set.headless().on() && plan.abilities(phase).contains(Ability.HEADS);
        this.copies = alone && set.lookalike().on() && plan.abilities(phase).contains(Ability.MIMIC);
        this.theft = new HeadTheft(set.headless());
        this.twin = new Doppelganger(set.lookalike(), plan.frequency(Ability.MIMIC, phase));
    }

    /** Lo atrapan o le puede la estática: true = esta vez no muere. */
    boolean caught(Game g, Player p) {
        if (!this.steals || !this.theft.caught(g, p)) {
            return false;
        }
        this.twin.stop(g);
        return true;
    }

    /** Cada 2 ticks. */
    void tick(Game g) {
        this.theft.tick(g);
        if (this.copies) {
            List<Player> alive = g.aliveSurvivors();
            if (alive.size() == 1) {
                this.twin.tick(g, alive.getFirst());
            } else {
                this.twin.stop(g); // han vuelto a por él, o ya no está
            }
        }
    }

    void second(Game g) {
        this.theft.second(g);
        if (this.copies && !this.theft.on()) {
            List<Player> alive = g.aliveSurvivors();
            if (alive.size() == 1) {
                this.twin.second(g, alive.getFirst());
            }
        }
    }

    /** Mientras pasa algo de esto, los demás poderes esperan. */
    boolean busy() {
        return this.theft.on() || this.twin.on();
    }

    /** ¿Puede coger páginas y salir? */
    boolean whole(Game g, Player p) {
        return this.theft.whole(g, p);
    }

    /** Lo que va junto a la batería; null, nada. */
    Component status(Game g) {
        return this.theft.on() ? this.theft.status(g) : this.twin.status(g);
    }

    /** Mientras le falta la cabeza no corre el reloj: si no, en la huida no le daría tiempo a salir. */
    boolean clockStopped() {
        return this.theft.missing();
    }

    void stop(Game g) {
        this.theft.stop();
        this.twin.stop(g);
    }
}
