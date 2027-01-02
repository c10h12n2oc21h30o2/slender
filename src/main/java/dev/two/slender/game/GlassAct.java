package dev.two.slender.game;

import dev.two.slender.logic.AtTheGlass;
import dev.two.slender.logic.Panes;
import dev.two.slender.logic.Panes.Pane;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Light;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;

/**
 * «Por la ventana ya no se ve el patio. Se ve agua. Y alguien de pie»: el conserje, con su farol, al otro lado del cristal. Al acercarse ya no está;
 * queda el cristal empañado y mojado, y los pasos, que ahora suenan dentro.
 */
final class GlassAct implements OwnAct {
    private static final ImpostorAct.Guise WHO = ImpostorAct.Guise.KEEPER;
    /** Lo que tarda su cliente en cargarle la piel; lo que falla la linterna al irse; cuándo suenan los pasos, cuándo respira y cuándo se acaba (ticks). */
    private static final int LOAD = 10;
    private static final int DARK = 4;
    private static final int STEPS = 40;
    private static final int BREATH = 84;
    private static final int END = 120;
    private static final int GLOW = 15;

    private final ScareKit kit;
    private final Player p;
    private final Pane pane;
    private final Location inside;
    private final Location feet;
    private Doll doll;
    private long start = -1;
    private AtTheGlass mind;
    private long gone = -1;
    /** Lo que solo ve él: el hueco en el agua y el cristal empañado. */
    private final List<Location> shown = new ArrayList<>();

    private GlassAct(ScareKit kit, Player p, Pane pane) {
        this.kit = kit;
        this.p = p;
        this.pane = pane;
        this.inside = at(p.getWorld(), pane.inside());
        this.feet = at(p.getWorld(), pane.feet());
    }

    private static Location at(World w, double[] c) {
        return new Location(w, c[0], c[1], c[2]);
    }

    static Optional<OwnAct> open(ScareKit kit, Player p) {
        World w = p.getWorld();
        Location here = p.getLocation();
        List<Pane> panes = Panes.around((x, y, z) -> {
            Block b = w.getBlockAt(x, y, z);
            return Panes.kind(b.getType().getKey().getKey(), b.isPassable());
        }, here.getX(), here.getY(), here.getZ(), Panes.LEAST, Panes.MOST);
        return panes.stream().filter(n -> kit.sight.lineOfSight(p.getEyeLocation(), at(w, n.inside()))).findFirst().map(n -> new GlassAct(kit, p, n));
    }

    @Override
    public boolean step(long tick) {
        if (this.start < 0) {
            this.start = tick;
            this.doll = new Doll(this.kit.plugin, this.p, WHO.profile(), WHO.scale, Pose.STANDING, WHO::dress);
            this.kit.flashlights.flicker(this.p.getUniqueId(), LOAD + 4);
        }
        if (tick - this.start < LOAD) {
            return true;
        }
        if (this.gone >= 0) {
            return this.after(tick - this.gone);
        }
        if (this.mind == null) {
            this.mind = new AtTheGlass(tick);
            this.glow();
        }
        this.feet.setDirection(this.p.getLocation().toVector().subtract(this.feet.toVector()).setY(0));
        this.doll.put(this.feet);
        // el cristal corta la vista del juego: se mira hasta la cara de dentro
        boolean watched = this.kit.sight.looksAt(this.p, 32, 20, this.inside);
        switch (this.mind.step(tick, watched, this.inside.distance(this.p.getEyeLocation()))) {
            case TAP -> this.kit.play(this.p, Atmosphere.towards(this.p, this.inside, 6), Sound.BLOCK_GLASS_HIT, 1, 0.5);
            case SEEN -> this.kit.jolt(this.p, tick);
            case GONE -> {
                this.gone = tick;
                this.kit.flashlights.flicker(this.p.getUniqueId(), DARK + 6);
                this.kit.play(this.p, this.inside, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.7, 0.5);
            }
            case LEAVE -> {
                return false;
            }
            case WAIT -> {
            }
        }
        return true;
    }

    /** Que se le vea: su hueco, sin agua y con luz. El agua que quedara entre él y el cristal lo tapaba, por mucha luz que se pusiera. */
    private void glow() {
        Light light = (Light) Material.LIGHT.createBlockData();
        light.setLevel(GLOW);
        for (int[] c : this.pane.hollow()) {
            this.show(new Location(this.p.getWorld(), c[0], c[1], c[2]), light);
        }
    }

    private void show(Location cell, BlockData data) {
        this.p.sendBlockChange(cell, data);
        this.shown.add(cell);
    }

    /** Ya no está: el cristal, empañado a la altura de la cara y chorreando; y los pasos, a su espalda. */
    private boolean after(long t) {
        if (t == DARK) {
            this.clean();
            Location upper = new Location(this.p.getWorld(), this.pane.x(), this.pane.y() + 1, this.pane.z());
            BlockData glass = upper.getBlock().getBlockData();
            this.show(upper, glass.getMaterial() == Material.GLASS ? Material.WHITE_STAINED_GLASS.createBlockData()
                    : org.bukkit.Bukkit.createBlockData(glass.getAsString().replace("glass_pane", "white_stained_glass_pane")));
        }
        if (t >= DARK && t % 4 == 0) {
            this.p.spawnParticle(Particle.FALLING_WATER, this.inside.clone().add(0, 0.4, 0), 5, 0.35 * Math.abs(this.pane.dz()), 0.45, 0.35 * Math.abs(this.pane.dx()), 0);
        }
        if (t >= DARK && t % 14 == 0) {
            this.kit.play(this.p, this.inside, Sound.BLOCK_POINTED_DRIPSTONE_DRIP_WATER, 1, 0.8);
        }
        if (t == STEPS) {
            this.kit.steps(this.p, 7, 1.8, 5, 8);
        } else if (t == BREATH) {
            this.kit.breath(this.p);
        }
        return t < END;
    }

    private void clean() {
        this.doll.remove();
        this.shown.forEach(c -> this.kit.dark(this.p, c));
        this.shown.clear();
    }

    @Override
    public boolean noticed() {
        return this.mind != null && this.mind.noticed();
    }

    @Override
    public void stop() {
        if (this.doll != null) {
            this.clean();
        }
    }
}
