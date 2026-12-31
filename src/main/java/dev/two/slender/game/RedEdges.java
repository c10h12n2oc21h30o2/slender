package dev.two.slender.game;

import org.bukkit.Bukkit;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;

/**
 * Los bordes rojos de la pantalla (1.17): el aviso de un límite del mundo que solo tiene ese jugador y que no está en
 * ninguna parte. En un teléfono son una bruma roja, puesta o quitada.
 */
final class RedEdges {
    /** A cuánto le queda el límite. El juego pinta 1 menos esa distancia entre la de aviso. */
    static final double HALF = 5_000;
    private static final double MOST = 0.995;

    private final Player p;
    private WorldBorder border;
    private int warning;

    RedEdges(Player p) {
        this.p = p;
    }

    static int warning(double strength) {
        return (int) Math.round(HALF / (1 - Math.max(0, Math.min(MOST, strength))));
    }

    /** De 0 (nada) a 1. */
    void show(double strength) {
        if (strength <= 0) {
            this.clear();
            return;
        }
        int wanted = warning(strength);
        if (this.border == null) {
            this.border = Bukkit.createWorldBorder();
            this.border.setCenter(this.p.getLocation());
            this.border.setSize(2 * HALF);
            this.border.setWarningDistance(wanted);
            this.p.setWorldBorder(this.border);
        } else if (wanted != this.warning) {
            this.border.setWarningDistance(wanted);
        }
        this.warning = wanted;
    }

    void clear() {
        if (this.border != null) {
            this.border = null;
            this.p.setWorldBorder(null);
        }
    }
}
