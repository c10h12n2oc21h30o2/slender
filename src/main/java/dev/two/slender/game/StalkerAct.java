package dev.two.slender.game;

import dev.two.slender.logic.Stage;
import dev.two.slender.logic.Stalker;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** La armadura del Patio, el espantapájaros y el árbol seco (1.19): más cerca cada vez que deja de mirarlos. */
final class StalkerAct implements OwnAct {
    /** Donde no está mirando, pero lo verá si se gira; y si no se gira, delante, a un lado del camino. */
    private static final Stage.Zone FIRST = new Stage.Zone(9, 17, 60, 180);
    private static final Stage.Zone AHEAD = new Stage.Zone(9, 17, 8, 46);
    /** Lo que lleva fallando la linterna cuando le sale delante, para que no lo vea aparecer (ticks). */
    private static final int DARK = 8;
    /** Lo que avanza de cada vez, hasta dónde, y desde qué ángulo ya no puede verlo moverse. */
    private static final double STRIDE = 3.6;
    private static final double CLOSEST = 3.8;
    private static final double UNSEEN = 62;
    /** Desde aquí le habla, una vez. */
    private static final double SPEAKS = 8;

    private final ScareKit kit;
    private final Player p;
    private final SlenderBody body;
    private final Prop prop;
    private final Random rnd;
    private Location at;
    private Stalker mind;
    private Reveal reveal;
    private long nextCall;
    private boolean spoke;
    /** Cuándo acaba de decirlo: hasta entonces ni cruje ni se descubre. */
    private long said;
    /** Dónde le va a salir delante, y cuándo. */
    private Location ahead;
    private long show;

    private StalkerAct(ScareKit kit, Player p, SlenderBody body, Prop prop, Location at, Random rnd) {
        this.kit = kit;
        this.p = p;
        this.body = body;
        this.prop = prop;
        this.at = at;
        this.rnd = rnd;
    }

    static Optional<OwnAct> open(ScareKit kit, Player p, SlenderBody body, List<double[]> cells, Prop prop, Random rnd) {
        return spots(kit, p, cells, prop, FIRST, rnd).findFirst()
                .map(c -> new StalkerAct(kit, p, body, prop, new Location(p.getWorld(), c[0], c[1], c[2]), rnd));
    }

    private static Stream<double[]> spots(ScareKit kit, Player p, List<double[]> cells, Prop prop, Stage.Zone zone, Random rnd) {
        Location eye = p.getEyeLocation();
        return Stage.pick(cells, eye.getX(), p.getLocation().getY(), eye.getZ(), eye.getYaw(), zone, rnd).stream()
                .filter(c -> ScareKit.fits(eye.getWorld(), c) && prop.fits(eye.getWorld(), c) && kit.visible(eye, c));
    }

    @Override
    public boolean step(long tick) {
        if (this.reveal != null) {
            return this.reveal.step(tick);
        }
        if (this.mind == null) {
            this.mind = new Stalker(tick);
            this.stand(this.at);
            this.nextCall = tick + 50;
        }
        if (this.ahead != null && tick >= this.show) {
            this.stand(this.ahead);
            this.ahead = null;
        }
        double away = Math.hypot(this.at.getX() - this.p.getX(), this.at.getZ() - this.p.getZ());
        // de lejos cuenta hasta el borde de la pantalla, que no lo vea moverse; de cerca tiene que mirarlo de verdad
        boolean watched = this.kit.sight.looksAt(this.p, away <= Stalker.CLOSE ? 34 : 56, 40, this.at.clone().add(0, 2.2, 0),
                this.at.clone().add(0, 1.2, 0));
        switch (this.mind.step(tick, watched, away)) {
            case SHOW -> spots(this.kit, this.p, this.kit.floor.apply(this.p.getLocation()), this.prop, AHEAD, this.rnd)
                    .filter(c -> this.kit.whole(this.p.getEyeLocation(), c)).findFirst().ifPresent(c -> {
                        this.ahead = new Location(this.p.getWorld(), c[0], c[1], c[2]);
                        this.show = tick + DARK;
                        this.mind.shown(this.show);
                        this.kit.flashlights.flicker(this.p.getUniqueId(), DARK + 4);
                    });
            case CLOSER -> this.closer(tick, away);
            case REVEAL -> {
                if (tick >= this.said) {
                    this.prop.remove();
                    this.reveal = new Reveal(this.kit, this.p, this.body, this.at, ScareKit.Sting.CURSE, tick);
                }
            }
            case LEAVE -> {
                return false;
            }
            case WAIT -> {
                if (!watched && tick >= this.nextCall && !this.mind.noticed()) {
                    this.nextCall = tick + 70;
                    this.prop.rustle(Atmosphere.towards(this.p, this.at.clone().add(0, 1.2, 0), 6));
                }
            }
        }
        return true;
    }

    /** Un salto hacia él, a donde no esté mirando; de los sitios que hay, el más a mano. */
    private void closer(long tick, double away) {
        double to = Math.max(CLOSEST + 0.4, away - STRIDE);
        spots(this.kit, this.p, this.kit.floor.apply(this.p.getLocation()), this.prop, new Stage.Zone(Math.max(CLOSEST, to - 1), to + 1, UNSEEN, 180), this.rnd)
                .min(Comparator.comparingDouble(c -> Math.hypot(c[0] - this.at.getX(), c[2] - this.at.getZ())))
                .ifPresent(c -> {
                    this.stand(new Location(this.p.getWorld(), c[0], c[1], c[2]));
                    if (!this.speak(tick) && tick >= this.said) {
                        this.prop.rustle(Atmosphere.towards(this.p, this.at.clone().add(0, 1.2, 0), 7));
                    }
                });
    }

    /** Ya está cerca y a su espalda: se lo dice al oído. */
    private boolean speak(long tick) {
        if (this.spoke || this.at.distance(this.p.getLocation()) > SPEAKS) {
            return false;
        }
        long says = this.kit.voices.say(this.p, Atmosphere.towards(this.p, this.at.clone().add(0, 1.8, 0), 3), this.prop.line(), -17);
        this.spoke = says > 0;
        this.said = tick + says;
        return this.spoke;
    }

    private void stand(Location to) {
        this.at = to;
        this.prop.put(to.clone().setDirection(this.p.getLocation().toVector().subtract(to.toVector()).setY(0)));
    }

    @Override
    public boolean noticed() {
        return this.mind != null && this.mind.noticed();
    }

    @Override
    public void stop() {
        this.prop.remove();
        if (this.reveal != null) {
            this.reveal.stop();
        }
    }
}
