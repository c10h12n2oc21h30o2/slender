package dev.two.slender.game;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/** Quién puede ser objetivo de Slender (LA NOCHE ENTERA: Capa, Poción y nube de polvo lo impiden). */
public final class Targeting {
    private Targeting() {
    }

    public static List<UUID> filterIds(List<UUID> alive, Predicate<UUID> targetable) {
        return alive.stream().filter(targetable).toList();
    }

    public static List<Player> filter(List<Player> alive, Predicate<UUID> targetable) {
        return alive.stream().filter(p -> targetable.test(p.getUniqueId())).toList();
    }
}
