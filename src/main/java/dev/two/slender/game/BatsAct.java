package dev.two.slender.game;

import dev.two.slender.logic.FigureShape;
import dev.two.slender.logic.Stage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** «Lo vi en el puente» (1.22): una bandada sale huyendo hacia él. Donde estaba, hay alguien. */
final class BatsAct implements OwnAct {
    private static final Stage.Zone FROM = new Stage.Zone(9, 17, 0, 32);
    private static final int BATS = 9;
    private static final double SPEED = 0.62;
    /** Lo que vuelan, cuándo falla la linterna, cuándo está él y lo que espera a que lo mire (ticks). */
    private static final int FLIGHT = 64;
    private static final int FLICKER = 34;
    private static final int THERE = 42;
    private static final int WAITS = 140;

    private final ScareKit kit;
    private final Player p;
    private final SlenderBody body;
    private final Location from;
    private final Random rnd;
    private final List<Bat> bats = new ArrayList<>();
    private final List<Vector> to = new ArrayList<>();
    private long start = -1;
    private long t;
    private boolean standing;
    private Location lamp;
    private Reveal reveal;

    private BatsAct(ScareKit kit, Player p, SlenderBody body, Location from, Random rnd) {
        this.kit = kit;
        this.p = p;
        this.body = body;
        this.from = from;
        this.rnd = rnd;
    }

    static Optional<OwnAct> open(ScareKit kit, Player p, SlenderBody body, List<double[]> cells, Random rnd) {
        return place(kit, p, cells, rnd).map(at -> new BatsAct(kit, p, body, at, rnd));
    }

    private static Optional<Location> place(ScareKit kit, Player p, List<double[]> cells, Random rnd) {
        Location eye = p.getEyeLocation();
        return Stage.pick(cells, eye.getX(), p.getLocation().getY(), eye.getZ(), eye.getYaw(), FROM, rnd).stream()
                .filter(c -> ScareKit.fits(eye.getWorld(), c) && kit.visible(eye, c)).findFirst()
                .map(c -> new Location(eye.getWorld(), c[0], c[1], c[2]));
    }

    @Override
    public boolean step(long tick) {
        if (this.reveal != null) {
            this.fly();
            return this.reveal.step(tick);
        }
        if (this.start < 0) {
            this.start = tick;
            this.release();
        }
        this.t = tick - this.start;
        this.fly();
        if (this.t == FLICKER) {
            this.kit.flashlights.flicker(this.p.getUniqueId(), THERE - FLICKER + 4);
        }
        if (this.t < THERE) {
            return true;
        }
        if (!this.standing) {
            this.standing = true;
            this.body.moveTo(this.from, this.p.getLocation());
            this.body.pose(new FigureShape.Pose(0.35, this.rnd.nextDouble(6), 24, 0, 0), 0);
            this.lamp = this.kit.light(this.p, this.from.clone().add(0, 2.3, 0), 10);
        }
        if (this.kit.sight.looksAt(this.p, 26, 32, this.body.head(), this.body.center())) {
            this.kit.dark(this.p, this.lamp);
            this.lamp = null;
            this.reveal = new Reveal(this.kit, this.p, this.body, this.from, ScareKit.Sting.WAIL, tick);
            return true;
        }
        return this.t < THERE + WAITS;
    }

    private void release() {
        Location mid = this.from.clone().add(0, 1.8, 0);
        Vector dir = this.p.getEyeLocation().toVector().subtract(mid.toVector()).normalize();
        for (int i = 0; i < BATS; i++) {
            Location at = mid.clone().add(this.rnd.nextDouble() - 0.5, (this.rnd.nextDouble() - 0.5) * 0.6, this.rnd.nextDouble() - 0.5);
            Bat bat = at.getWorld().spawn(at, Bat.class, b -> {
                b.setVisibleByDefault(false);
                b.setPersistent(false);
                b.setInvulnerable(true);
                b.setCollidable(false);
                b.setAwake(true);
                b.getScoreboardTags().add(SlenderBody.TAG);
            });
            this.p.showEntity(this.kit.plugin, bat);
            this.bats.add(bat);
            // cada uno le pasa por un lado, y sigue de largo hacia arriba
            this.to.add(this.p.getEyeLocation().toVector().add(dir.clone().multiply(14)).add(new Vector(this.rnd.nextDouble() * 6 - 3,
                    1.5 + this.rnd.nextDouble() * 4, this.rnd.nextDouble() * 6 - 3)));
        }
        Location ear = Atmosphere.towards(this.p, mid, 6);
        for (int i = 0; i < 5; i++) {
            double pitch = 0.7 + 0.1 * i;
            this.kit.later(this.p, 3L * i, () -> {
                this.kit.play(this.p, ear, Sound.ENTITY_BAT_TAKEOFF, 0.8, pitch);
                this.kit.play(this.p, ear, Sound.ENTITY_BAT_HURT, 0.5, pitch);
            });
        }
    }

    private void fly() {
        if (this.bats.isEmpty()) {
            return;
        }
        if (this.t >= FLIGHT) {
            this.gone();
            return;
        }
        for (int i = 0; i < this.bats.size(); i++) {
            Bat bat = this.bats.get(i);
            Vector way = this.to.get(i).clone().subtract(bat.getLocation().toVector());
            if (way.lengthSquared() > 1) {
                bat.setVelocity(way.normalize().multiply(SPEED));
            }
        }
    }

    private void gone() {
        this.bats.forEach(Bat::remove);
        this.bats.clear();
    }

    @Override
    public boolean noticed() {
        return this.t >= FLICKER;
    }

    @Override
    public void stop() {
        this.gone();
        this.kit.dark(this.p, this.lamp);
        if (this.reveal != null) {
            this.reveal.stop();
        }
    }
}
