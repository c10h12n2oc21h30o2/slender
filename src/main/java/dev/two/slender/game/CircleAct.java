package dev.two.slender.game;

import dev.two.slender.logic.Circling;
import dev.two.slender.logic.DeathShot;
import dev.two.slender.logic.FigureShape;
import dev.two.slender.logic.Stage;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** «Está en el círculo» (1.22): algo corre a su alrededor, cada vez más cerca; se le ve pasar un instante, y se para. */
final class CircleAct implements OwnAct {
    /** Donde se para: donde no mira; y si no cabe, a un lado. */
    private static final List<Stage.Zone> STOPS = List.of(new Stage.Zone(4.5, 8, 100, 180), new Stage.Zone(4.5, 8, 45, 100));
    /** Lo que se le ve al pasar, lo que hay entre una vez y otra (ticks), cuántas y a cuántos grados del centro. */
    private static final int GLIMPSE = 6;
    private static final int APART = 34;
    private static final int TIMES = 2;
    private static final double IN_VIEW = 32;

    private final ScareKit kit;
    private final Player p;
    private final SlenderBody body;
    /** Lo que levanta al pasar. */
    private final Material dust;
    private final Random rnd;
    private Circling mind;
    private int seen;
    private long hides = -1;
    private long nextGlimpse;
    private Location stop;
    private Location lamp;
    private Reveal reveal;

    CircleAct(ScareKit kit, Player p, SlenderBody body, Material dust, Random rnd) {
        this.kit = kit;
        this.p = p;
        this.body = body;
        this.dust = dust;
        this.rnd = rnd;
    }

    @Override
    public boolean step(long tick) {
        if (this.reveal != null) {
            return this.reveal.step(tick);
        }
        if (this.mind == null) {
            this.mind = new Circling(tick, this.rnd);
        }
        if (this.hides >= 0 && tick >= this.hides) {
            this.hides = -1;
            this.hide();
        }
        Circling.Event e = this.mind.step(tick);
        double a = Math.toRadians(e.angle());
        Location at = this.p.getLocation().add(Math.cos(a) * e.away(), 0, Math.sin(a) * e.away());
        switch (e.kind()) {
            case STEP -> this.run(at, tick);
            case STOP -> {
                return this.halt();
            }
            case LATE -> {
                return this.show(this.kit.ahead(this.p, this.rnd).orElse(this.stop), tick);
            }
            case NONE -> {
            }
        }
        if (this.stop != null && this.kit.sight.looksAt(this.p, 40, 24, this.body.head(), this.body.center())) {
            return this.show(this.stop, tick);
        }
        return true;
    }

    private void run(Location at, long tick) {
        ScareKit.step(this.p, at, 1.1F);
        this.kit.play(this.p, at, Sound.BLOCK_AZALEA_LEAVES_STEP, 1, 0.8);
        Location ground = SlenderBody.ground(at, 3, 4);
        this.p.spawnParticle(Particle.BLOCK, (ground == null ? at : ground).clone().add(0, 0.8, 0), 6, 0.3, 0.5, 0.3, this.dust.createBlockData());
        Location me = this.p.getLocation();
        double off = Math.abs(DeathShot.shortest(me.getYaw(), Math.toDegrees(Math.atan2(me.getX() - at.getX(), at.getZ() - me.getZ()))));
        if (ground == null || off > IN_VIEW || this.seen >= TIMES || tick < this.nextGlimpse) {
            return;
        }
        double[] c = {ground.getX(), ground.getY(), ground.getZ()};
        if (ScareKit.fits(ground.getWorld(), c) && this.kit.visible(this.p.getEyeLocation(), c)) {
            this.seen++;
            this.nextGlimpse = tick + APART;
            this.hides = tick + GLIMPSE;
            this.appear(ground, 7);
            this.kit.play(this.p, Atmosphere.towards(this.p, this.body.head(), 6), Sound.ENTITY_CREAKING_TWITCH, 1, 0.8);
        }
    }

    /** Deja de correr: un crujido donde no está mirando, y silencio. */
    private boolean halt() {
        this.hide();
        Location eye = this.p.getEyeLocation();
        List<double[]> cells = this.kit.floor.apply(this.p.getLocation());
        double[] c = STOPS.stream().flatMap(z -> Stage.pick(cells, eye.getX(), this.p.getLocation().getY(), eye.getZ(), eye.getYaw(), z, this.rnd).stream())
                .filter(s -> ScareKit.fits(eye.getWorld(), s) && this.kit.visible(eye, s)).findFirst().orElse(null);
        if (c == null) {
            this.kit.breath(this.p);
            return false;
        }
        this.stop = new Location(eye.getWorld(), c[0], c[1], c[2]);
        this.appear(this.stop, 9);
        this.kit.play(this.p, Atmosphere.towards(this.p, this.body.head(), 5), Sound.BLOCK_WOOD_BREAK, 1, 0.7);
        this.kit.play(this.p, Atmosphere.towards(this.p, this.body.head(), 5), Sound.ENTITY_CREAKING_SWAY, 1, 0.6);
        return true;
    }

    private boolean show(Location at, long tick) {
        this.kit.dark(this.p, this.lamp);
        this.lamp = null;
        this.reveal = new Reveal(this.kit, this.p, this.body, at, ScareKit.Sting.CURSE, tick);
        return true;
    }

    private void appear(Location at, int glow) {
        this.body.moveTo(at, this.p.getLocation());
        this.body.pose(new FigureShape.Pose(0.6, this.rnd.nextDouble(6), 24, 0.2, 0), 0);
        this.lamp = this.kit.light(this.p, at.clone().add(0, 2.3, 0), glow);
    }

    private void hide() {
        this.kit.dark(this.p, this.lamp);
        this.lamp = null;
        this.body.sink(this.p.getLocation());
    }

    @Override
    public boolean noticed() {
        return this.mind != null && this.mind.noticed();
    }

    @Override
    public void stop() {
        this.kit.dark(this.p, this.lamp);
        if (this.reveal != null) {
            this.reveal.stop();
        }
    }
}
