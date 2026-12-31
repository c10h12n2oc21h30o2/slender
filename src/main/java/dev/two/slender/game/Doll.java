package dev.two.slender.game;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.plugin.Plugin;

/** Alguien que solo ve un jugador (1.19). Espera bajo el suelo hasta que su cliente le ha cargado la piel. */
final class Doll {
    private final Mannequin entity;

    Doll(Plugin plugin, Player p, ResolvableProfile skin, double scale, Pose pose, Consumer<Mannequin> dress) {
        this.entity = p.getWorld().spawn(p.getLocation().subtract(0, SlenderBody.BELOW, 0), Mannequin.class, m -> {
            m.setVisibleByDefault(false);
            m.setPersistent(false);
            m.setImmovable(true);
            m.setInvulnerable(true);
            m.setSilent(true);
            m.setGravity(false);
            m.setCollidable(false);
            m.setDescription(Component.empty());
            m.setProfile(skin);
            m.setPose(pose, true);
            m.getAttribute(Attribute.SCALE).setBaseValue(scale);
            m.getScoreboardTags().add(SlenderBody.TAG);
            dress.accept(m);
        });
        p.showEntity(plugin, this.entity);
    }

    void put(Location at) {
        this.entity.teleport(at);
    }

    void pose(Pose pose) {
        if (this.entity.getPose() != pose) {
            this.entity.setPose(pose, true);
        }
    }

    Location at() {
        return this.entity.getLocation();
    }

    void remove() {
        this.entity.remove();
    }
}
