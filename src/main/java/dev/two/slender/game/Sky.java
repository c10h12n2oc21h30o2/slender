package dev.two.slender.game;

import dev.two.slender.logic.Dusk;
import java.util.List;
import org.bukkit.entity.Player;

/** La hora de una partida (1.19). La ve cada jugador en su pantalla: la del mundo, que es de todos los mapas, no se toca. */
final class Sky {
    private final boolean on;
    private long now;

    Sky(boolean on) {
        this.on = on;
    }

    /** @param done lo que se lleva hecho, de 0 a 1 */
    void start(List<Player> players, double done) {
        this.now = Dusk.target(done, false);
        this.show(players);
    }

    void second(List<Player> players, double done, boolean escape) {
        this.now = Dusk.towards(this.now, Dusk.target(done, escape), escape);
        this.show(players);
    }

    private void show(List<Player> players) {
        if (this.on) {
            players.forEach(p -> p.setPlayerTime(this.now, false));
        }
    }

    void leave(Player p) {
        if (this.on) {
            p.resetPlayerTime();
        }
    }
}
