package dev.two.slender.game;

import dev.two.slender.logic.LightDiff;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Una luz que solo ve un jugador, que puede cambiar de sitio y que su linterna no puede pisar (1.21). */
final class PrivateLight {
    private final ScareKit kit;
    private final Player p;
    private final int level;
    private Location at;
    private int sentAt;
    private Set<Long> cell = Set.of();

    PrivateLight(ScareKit kit, Player p, int level) {
        this.kit = kit;
        this.p = p;
        this.level = level;
    }

    /**
     * Ahí o, si está ocupado, un bloque más arriba. Se le puede pedir a cada paso: en el mismo sitio la repone una vez por
     * segundo, que un trozo de mapa que llegue la puede apagar.
     */
    void put(Location where) {
        int now = Bukkit.getCurrentTick();
        if (where.getBlock().getLocation().equals(this.at) && now - this.sentAt < 20) {
            return;
        }
        this.sentAt = now;
        Location before = this.at;
        this.free();
        this.at = this.kit.light(this.p, where, this.level);
        if (this.at == null) {
            this.at = this.kit.light(this.p, where.clone().add(0, 1, 0), this.level);
        }
        if (before != null && !before.equals(this.at)) {
            this.kit.dark(this.p, before);
        }
        if (this.at != null) {
            this.cell = Set.of(LightDiff.pack(this.at.getBlockX(), this.at.getBlockY(), this.at.getBlockZ()));
            this.kit.paint(this.cell);
        }
    }

    void off() {
        this.free();
        this.kit.dark(this.p, this.at);
        this.at = null;
    }

    private void free() {
        this.kit.unpaint(this.cell);
        this.cell = Set.of();
    }
}
