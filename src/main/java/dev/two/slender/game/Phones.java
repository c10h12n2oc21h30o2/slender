package dev.two.slender.game;

import dev.two.slender.logic.Mark;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Lo que se les dice a los móviles (1.20): soportes de armadura que solo ve cada uno, con una {@link Mark marca} en el
 * identificador que entiende la extensión de Geyser.
 */
final class Phones {
    /** Lo que se deja a la vista una que solo es un aviso (ticks). */
    private static final long LASTS = 3;

    private Phones() {
    }

    /** Un soporte que no se ve ni molesta a nadie, con esa marca. Hay que enseñárselo a quien toque. */
    static ArmorStand stand(Location at, Mark mark, Consumer<ArmorStand> more) {
        return at.getWorld().spawn(at, ArmorStand.class, a -> {
            name(a, mark.id(ThreadLocalRandom.current().nextLong()));
            a.setVisibleByDefault(false);
            a.setPersistent(false);
            a.setMarker(true);
            a.setGravity(false);
            a.setSilent(true);
            a.setInvulnerable(true);
            a.getScoreboardTags().add(SlenderBody.TAG);
            more.accept(a);
        });
    }

    /** Un aviso: la extensión lo lee y lo quita antes de que llegue al móvil; si no hay extensión, tampoco se ve. */
    static void tell(Plugin plugin, Player p, Mark mark) {
        if (!plugin.isEnabled() || !p.isOnline()) {
            return;
        }
        ArmorStand a = stand(p.getLocation(), mark, s -> s.setInvisible(true));
        p.showEntity(plugin, a);
        Bukkit.getScheduler().runTaskLater(plugin, a::remove, LASTS);
    }

    /** Bukkit no deja elegir el identificador de una entidad; el servidor, antes de ponerla en el mundo, sí. */
    private static void name(Entity e, UUID id) {
        try {
            Object handle = e.getClass().getMethod("getHandle").invoke(e);
            handle.getClass().getMethod("setUUID", UUID.class).invoke(handle, id);
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException("Este servidor no deja poner identificadores propios", x);
        }
    }
}
