package dev.two.slender.game;

import dev.two.slender.logic.Crowd;
import dev.two.slender.logic.Stage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.IntFunction;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** «Los espantapájaros miran» (1.22): un grupo de espaldas que se gira a la vez. Se va la luz, y al volver solo queda uno. */
final class CrowdAct implements OwnAct {
    /** Quiénes: cuántos como mucho, lo juntos que están y a qué altura se les pone la luz. */
    enum Cast {
        CLASS(6, 3.6, 1.35, 1.1), PATIENTS(5, 3.6, 1.35, 1.1), ARMORS(5, 4.5, 1.6, 1.1), SCARECROWS(4, 7, 3.2, 3.1);

        final int most;
        final double within;
        final double elbows;
        final double glow;

        Cast(int most, double within, double elbows, double glow) {
            this.most = most;
            this.within = within;
            this.elbows = elbows;
            this.glow = glow;
        }

        private Prop make(ScareKit kit, Player p, int i) {
            return switch (this) {
                case CLASS -> new Prop.Person(kit, p, ImpostorAct.Guise.PUPIL, i);
                case PATIENTS -> new Prop.Person(kit, p, ImpostorAct.Guise.PATIENT, i);
                case ARMORS -> new Prop.Armor(kit, p);
                case SCARECROWS -> new Prop.Blocks(kit, p, Prop.Blocks.Shape.SCARECROW);
            };
        }
    }

    private static final Stage.Zone ASIDE = new Stage.Zone(8, 16, 30, 120);
    private static final Stage.Zone IN_VIEW = new Stage.Zone(8, 16, 0, 28);
    private static final int LEAST = 3;
    private static final double CLOSEST = 5;
    /** En cuántos sitios se prueba: en cada uno hay que mirar si caben y si se les ve. */
    private static final int TRIES = 6;
    /** Lo que tarda su cliente en cargarles la piel, lo que falla la linterna al ponérselos delante y lo que dura lo negro (ticks). */
    private static final int LOAD = 10;
    private static final int DARK = 8;
    private static final int BLACK = 24;

    private final ScareKit kit;
    private final Player p;
    private final SlenderBody body;
    private final Cast cast;
    private final Random rnd;
    private final List<Prop> props = new ArrayList<>();
    /** Dónde están, o antes de ponerlos dónde cabían. */
    private List<Location> where = List.of();
    private long start = -1;
    private Crowd mind;
    /** Dónde le van a salir delante, y cuándo. */
    private List<Location> inView;
    private long show;
    private Location lamp;
    private Reveal reveal;

    private CrowdAct(ScareKit kit, Player p, SlenderBody body, Cast cast, Random rnd) {
        this.kit = kit;
        this.p = p;
        this.body = body;
        this.cast = cast;
        this.rnd = rnd;
    }

    static Optional<OwnAct> open(ScareKit kit, Player p, SlenderBody body, List<double[]> cells, Cast cast, Random rnd) {
        CrowdAct act = new CrowdAct(kit, p, body, cast, rnd);
        act.where = act.group(cells, List.of(ASIDE, IN_VIEW));
        return act.where.isEmpty() ? Optional.empty() : Optional.of(act);
    }

    /** Un grupo de tres por lo menos, de espaldas a él; vacío si no caben. */
    private List<Location> group(List<double[]> cells, List<Stage.Zone> zones) {
        Location eye = this.p.getEyeLocation();
        World w = eye.getWorld();
        Prop one = this.props.isEmpty() ? this.cast.make(this.kit, this.p, -1) : this.props.getFirst();
        for (Stage.Zone zone : zones) {
            for (double[] middle : Stage.pick(cells, eye.getX(), this.p.getLocation().getY(), eye.getZ(), eye.getYaw(), zone, this.rnd).stream()
                    .filter(c -> one.fits(w, c) && this.kit.visible(eye, c)).limit(TRIES).toList()) {
                List<double[]> near = cells.stream().filter(c -> Math.hypot(c[0] - middle[0], c[2] - middle[2]) <= this.cast.within
                        && Math.abs(c[1] - middle[1]) < 0.1 && one.fits(w, c) && this.kit.visible(eye, c)).toList();
                List<double[]> all = Stage.group(near, middle, this.cast.most, this.cast.within, this.cast.elbows, this.rnd);
                if (all.size() >= LEAST) {
                    return all.stream().map(c -> new Location(w, c[0], c[1], c[2])).toList();
                }
            }
        }
        return List.of();
    }

    @Override
    public boolean step(long tick) {
        if (this.reveal != null) {
            return this.reveal.step(tick);
        }
        if (this.start < 0) {
            this.start = tick;
            for (int i = 0; i < this.cast.most; i++) {
                this.props.add(this.cast.make(this.kit, this.p, i));
            }
            this.kit.flashlights.flicker(this.p.getUniqueId(), LOAD + 4);
        }
        if (tick - this.start < LOAD) {
            return true;
        }
        if (this.mind == null) {
            List<Location> to = this.group(this.kit.floor.apply(this.p.getLocation()), List.of(ASIDE, IN_VIEW));
            if (to.isEmpty() && !this.stillInSight()) {
                return false;
            }
            this.stand(to.isEmpty() ? this.where : to);
            this.mind = new Crowd(tick);
        }
        if (this.inView != null && tick >= this.show) {
            this.stand(this.inView);
            this.inView = null;
        }
        Location nearest = Collections.min(this.where, (a, b) -> Double.compare(a.distanceSquared(this.p.getLocation()), b.distanceSquared(this.p.getLocation())));
        double away = nearest.distance(this.p.getLocation());
        Location[] heads = this.where.stream().limit(3).map(l -> l.clone().add(0, 1.5, 0)).toArray(Location[]::new);
        switch (this.mind.step(tick, this.kit.sight.looksAt(this.p, 40, 32, heads), away)) {
            case SOB -> this.props.getFirst().rustle(Atmosphere.towards(this.p, heads[0], Math.min(7, away)));
            case SHOW -> this.stepOut(tick);
            case TURN -> this.turn(tick, nearest);
            case DARK -> {
                this.kit.flashlights.disable(this.p.getUniqueId(), tick + BLACK);
                this.kit.play(this.p, this.p.getLocation(), Sound.BLOCK_REDSTONE_TORCH_BURNOUT, 1, 0.6);
                this.kit.steps(this.p, 7, 2.5, 4, 5);
                this.leave();
            }
            case REVEAL -> {
                Location at = this.kit.ahead(this.p, this.rnd).orElse(away > 2 ? nearest : null);
                if (at == null) {
                    this.kit.breath(this.p);
                    return false;
                }
                this.reveal = new Reveal(this.kit, this.p, this.body, at, ScareKit.Sting.SHRIEK, tick);
            }
            case LEAVE -> {
                return false;
            }
            case WAIT -> {
            }
        }
        return true;
    }

    /** Donde cabían al empezar: aún se les vería a todos, y no se ha acercado. */
    private boolean stillInSight() {
        Location eye = this.p.getEyeLocation();
        return this.where.stream().allMatch(l -> l.distance(this.p.getLocation()) > CLOSEST
                && this.kit.visible(eye, new double[]{l.getX(), l.getY(), l.getZ()}));
    }

    /** Todos a la vez, con un crujido, y uno habla. */
    private void turn(long tick, Location nearest) {
        this.place(true);
        Location at = Atmosphere.towards(this.p, nearest.clone().add(0, 1.6, 0), 4);
        this.kit.play(this.p, at, Sound.ENTITY_CREAKING_TWITCH, 1, 0.6);
        this.kit.play(this.p, at, Sound.EVENT_MOB_EFFECT_RAID_OMEN, 1, 0.8);
        this.props.getFirst().rustle(at);
        this.kit.voices.say(this.p, at, this.props.getFirst().line(), -17);
        this.kit.jolt(this.p, tick);
    }

    /** No se ha girado: delante, si caben, y que no los vea aparecer. */
    private void stepOut(long tick) {
        List<Location> to = this.group(this.kit.floor.apply(this.p.getLocation()), List.of(IN_VIEW));
        if (!to.isEmpty()) {
            this.inView = to;
            this.show = tick + DARK;
            this.mind.shown(this.show);
            this.kit.flashlights.flicker(this.p.getUniqueId(), DARK + 4);
        }
    }

    private void stand(List<Location> to) {
        this.kit.dark(this.p, this.lamp);
        this.where = to;
        this.place(false);
        this.lamp = this.kit.light(this.p, to.getFirst().clone().add(0, this.cast.glow, 0), 10);
    }

    /** @param facing de cara a él; si no, de espaldas */
    private void place(boolean facing) {
        IntFunction<Location> spot = i -> {
            Location at = this.where.get(i).clone();
            org.bukkit.util.Vector to = this.p.getLocation().toVector().subtract(at.toVector()).setY(0);
            return at.setDirection(facing ? to : to.multiply(-1));
        };
        for (int i = 0; i < this.props.size(); i++) {
            if (i < this.where.size()) {
                this.props.get(i).put(spot.apply(i));
            } else {
                this.props.get(i).remove();
            }
        }
    }

    private void leave() {
        this.props.forEach(Prop::remove);
        this.kit.dark(this.p, this.lamp);
        this.lamp = null;
    }

    @Override
    public boolean noticed() {
        return this.mind != null && this.mind.noticed();
    }

    @Override
    public void stop() {
        this.leave();
        if (this.reveal != null) {
            this.reveal.stop();
        }
    }
}
