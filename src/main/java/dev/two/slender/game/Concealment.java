package dev.two.slender.game;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class Concealment {
    private final Plugin plugin;
    private final Map<UUID, Player> hiddenFrom = new HashMap<>();

    public Concealment(Plugin plugin) {
        this.plugin = plugin;
    }

    public void hide(Player p, Collection<Player> players) {
        for (Player p2 : players) {
            p2.hidePlayer(this.plugin, p);
            this.hiddenFrom.put(p2.getUniqueId(), p2);
        }

    }

    public void revealTo(Player p, Player p2) {
        if (this.hiddenFrom.remove(p.getUniqueId()) != null && p.isOnline()) {
            p.showPlayer(this.plugin, p2);
        }

    }

    public void reveal(Player p) {
        for (Player p2 : this.hiddenFrom.values()) {
            if (p2.isOnline()) {
                p2.showPlayer(this.plugin, p);
            }
        }

        this.hiddenFrom.clear();
    }
}
