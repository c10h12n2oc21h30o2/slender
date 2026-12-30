package dev.two.slender.game;

import dev.two.slender.logic.FigureShape;
import dev.two.slender.logic.LampChain;
import dev.two.slender.logic.Stage;
import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * «No apaguéis las luces» (1.19): se van una a una hacia él, se queda a oscuras y, al volver la linterna, hay alguien. En el
 * Comedor, si ve la mesa de profesores, está sentado en ella: «alguien se sienta ahí; no tiene cara».
 */
final class LightsAct implements OwnAct {
    /** Lo que dura la oscuridad del todo, y lo que espera sentado a que lo vean y desde que lo ven (ticks). */
    private static final int BLACK = 26;
    private static final double FACE = 0.55;
    private static final int SITS = 200;
    private static final int SEEN = 30;

    private final ScareKit kit;
    private final MapLamps lamps;
    private final Player p;
    private final SlenderBody body;
    private final List<BlockPos> chain;
    /** Los pies del que está sentado, mirando al salón; null si este mapa no tiene mesa. */
    private final Location seat;
    private final Random rnd;
    private long start = -1;
    private int out;
    private long black = -1;
    private long sat = -1;
    private long seen = -1;
    private Location lamp;
    private Reveal reveal;

    private LightsAct(ScareKit kit, MapLamps lamps, Player p, SlenderBody body, List<BlockPos> chain, Location seat, Random rnd) {
        this.kit = kit;
        this.lamps = lamps;
        this.p = p;
        this.body = body;
        this.chain = chain;
        this.seat = seat;
        this.rnd = rnd;
    }

    static Optional<OwnAct> open(ScareKit kit, MapLamps lamps, Player p, SlenderBody body, Location seat, Random rnd) {
        Location at = p.getLocation();
        Location eye = p.getEyeLocation();
        // solo las que ve: una luz que se apaga detrás de una pared no asusta a nadie
        List<BlockPos> lit = lamps.lit().stream().filter(l -> LampChain.reaches(l, at.getX(), at.getY(), at.getZ()) && sees(kit, eye, l)).toList();
        List<BlockPos> chain = LampChain.pick(lit, at.getX(), at.getY(), at.getZ(), at.getYaw()).stream().map(lit::get).toList();
        return chain.isEmpty() ? Optional.empty() : Optional.of(new LightsAct(kit, lamps, p, body, chain, seat, rnd));
    }

    /** ¿Ve alguna de las caras que dan hacia él? El centro no vale: a las del techo se lo tapa el propio techo. */
    private static boolean sees(ScareKit kit, Location eye, BlockPos l) {
        Location mid = new Location(eye.getWorld(), l.x() + 0.5, l.y() + 0.5, l.z() + 0.5);
        return kit.sight.lineOfSight(eye, mid.clone().add(0, Math.copySign(FACE, eye.getY() - mid.getY()), 0))
                || kit.sight.lineOfSight(eye, mid.clone().add(Math.copySign(FACE, eye.getX() - mid.getX()), 0, 0))
                || kit.sight.lineOfSight(eye, mid.clone().add(0, 0, Math.copySign(FACE, eye.getZ() - mid.getZ())));
    }

    @Override
    public boolean step(long tick) {
        if (this.reveal != null) {
            return this.reveal.step(tick);
        }
        if (this.sat >= 0) {
            return this.seated(tick);
        }
        if (this.start < 0) {
            // la linterna falla desde el principio: que solo queden esas luces, y las vea venir
            this.start = tick;
            this.kit.flashlights.disable(this.p.getUniqueId(), tick + LampChain.at(this.chain.size() - 1, this.chain.size()) + BLACK);
            this.kit.play(this.p, this.p.getLocation(), Sound.BLOCK_REDSTONE_TORCH_BURNOUT, 1, 0.6);
        }
        this.goOut(tick - this.start);
        if (this.out < this.chain.size()) {
            return true;
        }
        if (this.black < 0) {
            this.black = tick;
            this.kit.play(this.p, this.p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.8, 0.6);
        }
        return tick - this.black < BLACK || this.back(tick);
    }

    private void goOut(long t) {
        List<BlockPos> now = new ArrayList<>();
        while (this.out < this.chain.size() && LampChain.at(this.out, this.chain.size()) <= t) {
            now.add(this.chain.get(this.out++));
        }
        if (!now.isEmpty()) {
            this.lamps.show(this.p, now, true);
            BlockPos l = now.getLast();
            Location at = Atmosphere.towards(this.p, new Location(this.p.getWorld(), l.x() + 0.5, l.y() + 0.5, l.z() + 0.5), 9);
            this.kit.play(this.p, at, Sound.BLOCK_FIRE_EXTINGUISH, 0.8, 0.8);
            this.kit.play(this.p, at, Sound.BLOCK_LEVER_CLICK, 1, 0.5);
        }
    }

    /** Vuelve la linterna: sentado a la mesa, si la ve; si no, delante. */
    private boolean back(long tick) {
        Location eye = this.p.getEyeLocation();
        if (this.seat != null) {
            Location face = this.seat.clone().add(0, this.body.faceHeight(), 0);
            double away = face.distance(eye);
            if (away > 6 && away < 36 && this.kit.sight.lineOfSight(eye, face)) {
                this.sat = tick;
                this.body.put(this.seat);
                this.body.pose(new FigureShape.Pose(0.35, 1, 10, 0, 0), 0);
                this.lamp = this.kit.light(this.p, face, 12);
                this.kit.play(this.p, Atmosphere.towards(this.p, face, 8), Sound.ENTITY_CREAKING_SWAY, 1, 0.5);
                return true;
            }
        }
        double[] c = Stage.pick(this.kit.floor.apply(this.p.getLocation()), eye.getX(), this.p.getLocation().getY(), eye.getZ(), eye.getYaw(), Stage.BLACKOUT,
                this.rnd).stream().filter(s -> ScareKit.fits(eye.getWorld(), s) && this.kit.visible(eye, s)).findFirst().orElse(null);
        if (c == null) {
            // no cabe delante: detrás, muy cerca, que lo oiga
            this.kit.breath(this.p);
            return false;
        }
        this.reveal = new Reveal(this.kit, this.p, this.body, new Location(eye.getWorld(), c[0], c[1], c[2]), ScareKit.Sting.WAIL, tick);
        return true;
    }

    private boolean seated(long tick) {
        if (this.seen < 0 && this.kit.sight.looksAt(this.p, 18, 48, this.body.head())) {
            this.seen = tick;
            this.body.pose(new FigureShape.Pose(1, 3, -24, 0, 0), 10);
            this.kit.play(this.p, Atmosphere.towards(this.p, this.body.head(), 2), Sound.EVENT_MOB_EFFECT_RAID_OMEN, 1, 0.8);
            this.kit.jolt(this.p, tick);
        }
        if (this.seen < 0 ? tick - this.sat < SITS : tick - this.seen < SEEN) {
            return true;
        }
        if (this.seen >= 0) {
            this.kit.blink(this.p, tick);
        }
        return false;
    }

    @Override
    public boolean noticed() {
        return this.black >= 0;
    }

    @Override
    public void stop() {
        this.lamps.show(this.p, this.chain, false);
        this.kit.dark(this.p, this.lamp);
        if (this.reveal != null) {
            this.reveal.stop();
        }
    }
}
