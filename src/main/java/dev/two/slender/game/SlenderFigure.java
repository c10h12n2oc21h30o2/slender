package dev.two.slender.game;

import dev.two.slender.logic.FigureShape;
import dev.two.slender.logic.FigureShape.Part;
import dev.two.slender.logic.FigureShape.Pose;
import dev.two.slender.logic.FigureShape.Stuff;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * La figura de Slender en el mundo (1.18): un Display por pieza, todas con el origen en sus pies. Al moverla se mueven
 * todas; al cambiar de postura, solo las que cambian. Su forma, en {@link FigureShape}. Bedrock no ve estas entidades.
 */
final class SlenderFigure {
    /** La cara se dibuja aunque espere bajo el suelo, y así el cliente ya la tiene cuando sale; el cuerpo, no. */
    private static final float MASK_RANGE = 4F;
    private static final float BODY_RANGE = 1.2F;
    /** La cara y las manos, de un pálido frío que se distingue en lo oscuro. */
    private static final Display.Brightness PALE = new Display.Brightness(6, 15);
    /** Ticks en los que el cliente dibuja seguido cada movimiento. */
    private static final int GLIDE = 2;
    /** Desde aquí es un salto; de más de 64, el cliente ya lo pone en su sitio de golpe. */
    private static final double LEAP = 4;
    private static final double SNAP = 64;
    private final Plugin plugin;
    private final double scale;
    private final ItemStack mask;
    private final Consumer<Display> common;
    private final List<Display> pieces = new ArrayList<>();
    private List<Part> parts;
    private Location feet;
    /** Dónde sale en el tick siguiente, mientras da un salto. */
    private Location landing;

    /** Solo la máscara; el resto, con {@link #grow}. */
    SlenderFigure(Plugin plugin, double scale, ItemStack mask, Location feet, Pose pose, Consumer<Display> common) {
        this.plugin = plugin;
        this.scale = scale;
        this.mask = mask;
        this.common = common;
        this.feet = flat(feet);
        this.parts = FigureShape.parts(pose, scale);
        this.pieces.add(this.piece(this.parts.get(0)));
    }

    List<Display> pieces() {
        return List.copyOf(this.pieces);
    }

    /** Le pone el cuerpo; devuelve las piezas nuevas. */
    List<Display> grow() {
        int had = this.pieces.size();
        for (Part p : this.parts.subList(had, this.parts.size())) {
            this.pieces.add(this.piece(p));
        }
        return List.copyOf(this.pieces.subList(had, this.pieces.size()));
    }

    /** Vuelve a quedarse en la máscara. */
    void shrink() {
        List<Display> body = this.pieces.subList(1, this.pieces.size());
        body.forEach(Display::remove);
        body.clear();
    }

    /** Pasa a esa postura en esos ticks; el cliente dibuja el camino. */
    void pose(Pose pose, int ticks) {
        List<Part> next = FigureShape.parts(pose, this.scale);
        for (int i = 0; i < this.pieces.size(); i++) {
            if (!next.get(i).equals(this.parts.get(i))) {
                Display d = this.pieces.get(i);
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(ticks);
                d.setTransformation(shape(next.get(i)));
            }
        }
        this.parts = next;
    }

    /**
     * Un salto corto pasa un tick por debajo del suelo: si no, el cliente lo dibujaría cruzando volando. Con el plugin
     * apagándose va derecho: ya no se pueden pedir tareas.
     *
     * @return si ha sido un salto
     */
    boolean moveTo(Location to) {
        Location at = flat(to);
        double far = at.getWorld() == this.feet.getWorld() ? at.distance(this.feet) : SNAP;
        this.feet = at;
        if (this.landing != null) {
            this.landing = at;
        } else if (far > LEAP && far < SNAP && this.plugin.isEnabled()) {
            this.landing = at;
            this.teleport(at.clone().subtract(0, SlenderBody.BELOW, 0));
            // con runTask, desde dentro de otra tarea, saldría en este mismo tick y el cliente no vería el paso por debajo
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                Location there = this.landing;
                this.landing = null;
                if (there != null) {
                    this.teleport(there);
                }
            }, 1L);
        } else {
            this.teleport(at);
        }
        return far > LEAP;
    }

    void turn(float yaw) {
        Location at = this.feet.clone();
        at.setYaw(yaw);
        this.moveTo(at);
    }

    void remove() {
        this.landing = null;
        this.pieces.forEach(Display::remove);
        this.pieces.clear();
    }

    private void teleport(Location at) {
        this.pieces.forEach(d -> d.teleport(at));
    }

    private Display piece(Part p) {
        Class<? extends Display> type = p.stuff() == Stuff.MASK ? ItemDisplay.class : BlockDisplay.class;
        return this.feet.getWorld().spawn(this.feet, type, d -> {
            if (d instanceof ItemDisplay head) {
                head.setItemStack(this.mask);
            } else if (d instanceof BlockDisplay box) {
                box.setBlock(material(p.stuff()).createBlockData());
            }
            boolean pale = p.stuff() == Stuff.MASK || p.stuff() == Stuff.BONE;
            d.setBrightness(pale ? PALE : null);
            d.setViewRange(p.stuff() == Stuff.MASK ? MASK_RANGE : BODY_RANGE);
            d.setTeleportDuration(GLIDE);
            d.setTransformation(shape(p));
            this.common.accept(d);
        });
    }

    private static Material material(Stuff s) {
        return switch (s) {
            case COAL -> Material.COAL_BLOCK;
            case BONE -> Material.BONE_BLOCK;
            default -> Material.BLACK_WOOL;
        };
    }

    private static Transformation shape(Part p) {
        return new Transformation(p.at(), p.turn(), p.size(), new Quaternionf());
    }

    /** Un Display con inclinación tumbaría la figura entera. */
    private static Location flat(Location l) {
        Location out = l.clone();
        out.setPitch(0F);
        return out;
    }
}
