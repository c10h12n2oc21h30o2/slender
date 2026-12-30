package dev.two.slender.game;

import dev.two.slender.logic.FigureShape.Pose;
import dev.two.slender.logic.Mark;
import dev.two.slender.logic.PhonePose;
import io.papermc.paper.math.Rotations;
import java.util.LinkedHashSet;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * La figura en los móviles (1.20): un soporte de armadura que la extensión de Geyser cambia por la del paquete de Bedrock. La
 * postura va en los grados de su cabeza y de su cuerpo ({@link PhonePose}); el camino de una a otra y el vaivén los pone el
 * móvil. Solo existe si hay alguien a quien enseñársela.
 */
final class PhoneFigure {
    private final Plugin plugin;
    private final double scale;
    private final Set<Player> audience = new LinkedHashSet<>();
    private Pose pose;
    /** Dónde está; null mientras espera a que la pongan en algún sitio. */
    private Location feet;
    private ArmorStand stand;

    PhoneFigure(Plugin plugin, double scale, Pose pose) {
        this.plugin = plugin;
        this.scale = scale;
        this.pose = pose;
    }

    void showTo(Player p) {
        this.audience.add(p);
        if (this.stand == null) {
            this.appear();
        } else {
            p.showEntity(this.plugin, this.stand);
        }
    }

    /** ¿La veía? */
    boolean hideFrom(Player p) {
        boolean saw = this.audience.remove(p);
        if (saw && this.stand != null) {
            p.hideEntity(this.plugin, this.stand);
        }
        return saw;
    }

    /** Pasa a esa postura en esos ticks. */
    void pose(Pose p, int ticks) {
        this.pose = p;
        if (this.stand != null) {
            write(this.stand, p, ticks);
        }
    }

    /** En un salto es otro soporte: con el mismo, el móvil la dibujaría cruzando. */
    void moveTo(Location to) {
        Location at = to.clone();
        at.setPitch(0F);
        boolean leap = this.feet == null || at.getWorld() != this.feet.getWorld() || at.distance(this.feet) > SlenderFigure.LEAP;
        this.feet = at;
        if (leap || this.stand == null) {
            this.appear();
        } else {
            this.stand.teleport(at);
        }
    }

    void turn(float yaw) {
        if (this.feet != null) {
            this.feet.setYaw(yaw);
        }
        if (this.stand != null) {
            this.stand.setRotation(yaw, 0F);
        }
    }

    /** Desaparece hasta que la vuelvan a poner en algún sitio. */
    void leave() {
        this.feet = null;
        this.drop();
    }

    void remove() {
        this.audience.clear();
        this.drop();
    }

    private void drop() {
        if (this.stand != null) {
            this.stand.remove();
            this.stand = null;
        }
    }

    private void appear() {
        this.drop();
        this.audience.removeIf(p -> !p.isConnected());
        if (this.feet == null || this.audience.isEmpty() || !this.plugin.isEnabled()) {
            return;
        }
        this.stand = Phones.stand(this.feet, new Mark(Mark.Kind.FIGURE, 0), a -> {
            AttributeInstance size = a.getAttribute(Attribute.SCALE);
            if (size != null) {
                size.setBaseValue(this.scale);
            }
            write(a, this.pose, 0);
        });
        this.audience.forEach(p -> p.showEntity(this.plugin, this.stand));
    }

    private static void write(ArmorStand a, Pose p, int ticks) {
        a.setHeadRotations(degrees(PhonePose.head(p)));
        a.setBodyRotations(degrees(PhonePose.body(p, ticks)));
    }

    private static Rotations degrees(PhonePose.Angles a) {
        return Rotations.ofDegrees(a.x(), a.y(), a.z());
    }
}
