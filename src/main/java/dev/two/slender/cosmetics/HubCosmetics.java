package dev.two.slender.cosmetics;

import dev.two.slender.SlenderPlugin;
import dev.two.slender.game.Game;
import dev.two.slender.stats.MatchRecord;
import dev.two.slender.stats.PlayerResult;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Pinta los cosméticos equipados (los decide TwoEconomy) solo donde no molestan: en la estación, con el jugador fuera de
 * una partida en marcha, y al acabar una partida. Dentro de una partida no se pinta nada: una partícula delataría a
 * quien se esconde. Cada 10 ticks, con tope de partículas por jugador y de jugadores por pasada.
 */
public final class HubCosmetics {
    private static final long ARRIVAL_COOLDOWN_MS = 60_000L;
    private static final double MOVED_SQ = 0.15 * 0.15;

    private final SlenderPlugin plugin;
    private final EquippedClient client = new EquippedClient();
    private final Map<UUID, Location> last = new HashMap<>();
    private final Map<UUID, Long> arrivals = new HashMap<>();
    private BukkitTask task;

    public HubCosmetics(SlenderPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (this.task == null) {
            this.task = Bukkit.getScheduler().runTaskTimer(this.plugin, this::tick, 40L, 10L);
        }
    }

    public void shutdown() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
        this.last.clear();
        this.arrivals.clear();
        this.client.clear();
    }

    public void quit(UUID id) {
        this.last.remove(id);
        this.arrivals.remove(id);
        this.client.forget(id);
    }

    private boolean enabled() {
        return this.plugin.getConfig().getBoolean("integracion.cosmeticos.activo", true);
    }

    /**
     * Dónde se ven auras y estelas: en la estación, sin partida en marcha. Dentro de una partida solo si el admin lo
     * enciende ({@code en-partida-coop}) y solo en una partida suelta en coop, a los supervivientes vivos: en asim
     * delatarían a quien se esconde del jugador que hace de Slender, y en LA NOCHE ENTERA romperían la suplantación y la
     * poción multijugos (quien lleva aura no es Él).
     */
    private boolean inLobby(Player p) {
        if (!this.plugin.hub().inside(p.getUniqueId()) || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) {
            return false;
        }
        Optional<Game> g = this.plugin.games().gameOf(p.getUniqueId());
        if (g.isEmpty() || g.get().acceptingPlayers()) {
            return true;
        }
        return this.plugin.getConfig().getBoolean("integracion.cosmeticos.en-partida-coop", false)
                && inMatchAllowed(g.get().running(), g.get().mode() == dev.two.slender.game.Mode.COOP,
                        g.get().hooks() != null, g.get().isAliveSurvivor(p));
    }

    /** Auras en partida: solo en marcha, en coop, fuera de la noche y a un superviviente vivo. Puro. */
    static boolean inMatchAllowed(boolean running, boolean coop, boolean night, boolean aliveSurvivor) {
        return running && coop && !night && aliveSurvivor;
    }

    private void tick() {
        if (!enabled()) {
            return;
        }
        int budget = Math.max(1, Math.min(12, this.plugin.getConfig().getInt("integracion.cosmeticos.particulas-por-jugador", 4)));
        int maxPlayers = Math.max(1, Math.min(64, this.plugin.getConfig().getInt("integracion.cosmeticos.max-jugadores", 16)));
        int shown = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            if (!inLobby(p)) {
                this.last.remove(id);
                continue;
            }
            Map<String, String> slots = this.client.of(id);
            Location now = p.getLocation();
            Location before = this.last.put(id, now);
            if (slots.isEmpty()) {
                continue;
            }
            String aura = slots.get("aura");
            if (aura != null) {
                CosmeticEffects.aura(p, aura, budget);
            }
            String trail = slots.get("trail");
            if (trail != null && before != null && before.getWorld() == now.getWorld()
                    && before.distanceSquared(now) > MOVED_SQ) {
                CosmeticEffects.trail(p, trail, budget);
            }
            if (++shown >= maxPlayers) {
                break;
            }
        }
    }

    /** Al llegar a la estación: su efecto de entrada y, si lleva título, se anuncia (como mucho una vez por minuto). */
    public void entered(Player p) {
        if (!enabled()) {
            return;
        }
        try {
            long now = System.currentTimeMillis();
            Long before = this.arrivals.get(p.getUniqueId());
            if (before != null && now - before < ARRIVAL_COOLDOWN_MS) {
                return;
            }
            Map<String, String> slots = this.client.of(p.getUniqueId());
            if (slots.isEmpty()) {
                return;
            }
            this.arrivals.put(p.getUniqueId(), now);
            String entrance = slots.get("entrance");
            if (entrance != null) {
                CosmeticEffects.entrance(p, entrance);
            }
            String title = title(slots);
            if (title != null) {
                for (Player other : Bukkit.getOnlinePlayers()) {
                    if (other == p || inLobby(other)) {
                        this.plugin.msg().send(other, "cosmetico-llegada", "title", title, "player", p.getName());
                    }
                }
            }
        } catch (RuntimeException e) {
            this.plugin.getLogger().fine("Cosméticos (llegada): " + e);
        }
    }

    /** Nada más cruzar la salida: su efecto de escape, allí mismo (ya es espectador: no delata a nadie). */
    public void escaped(UUID id) {
        if (!enabled()) {
            return;
        }
        try {
            Player p = Bukkit.getPlayer(id);
            String victory = p == null ? null : this.client.of(id).get("victory");
            if (victory != null) {
                CosmeticEffects.victory(p, victory);
            }
        } catch (RuntimeException e) {
            this.plugin.getLogger().fine("Cosméticos (escape): " + e);
        }
    }

    /** Una partida acabada y ya apuntada: el título de los que escaparon, ante los de su partida. */
    public void matchEnded(MatchRecord r) {
        if (!enabled() || r.aborted() || MatchRecord.NIGHT_WON.equals(r.kind())) {
            return;
        }
        try {
            List<Player> audience = new ArrayList<>();
            for (PlayerResult pr : r.players()) {
                Player p = Bukkit.getPlayer(pr.id());
                if (p != null) {
                    audience.add(p);
                }
            }
            for (PlayerResult pr : r.players()) {
                Player p = Bukkit.getPlayer(pr.id());
                if (p == null || !pr.escaped()) {
                    continue;
                }
                String title = title(this.client.of(pr.id()));
                if (title != null) {
                    for (Player other : audience) {
                        this.plugin.msg().send(other, "cosmetico-escape", "title", title, "player", p.getName());
                    }
                }
            }
        } catch (RuntimeException e) {
            this.plugin.getLogger().fine("Cosméticos (final): " + e);
        }
    }

    /** El título equipado, sin etiquetas de MiniMessage dentro y como mucho 32 letras; {@code null} si no lleva. */
    private static String title(Map<String, String> slots) {
        String raw = slots.get("title");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String cut = raw.length() > 32 ? raw.substring(0, 32) : raw;
        return MiniMessage.miniMessage().escapeTags(cut);
    }
}
