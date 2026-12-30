package dev.two.slender.game;

import dev.two.slender.logic.Stage;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;

/** Torres: «si alguien lee esto, que no suba detrás de mí» (1.19). Alguien se cae delante de él, y es él. */
final class FallAct implements OwnAct {
    private static final Stage.Zone AHEAD = new Stage.Zone(4.5, 9.5, 0, 38);
    /** Los bloques libres que hacen falta por encima, y los que se aprovechan. */
    private static final int LEAST = 6;
    private static final int MOST = 13;
    /** Lo que tarda el cliente en cargarle la piel, lo que se queda ahí tirado y lo que aguanta si deja de mirarlo (ticks). */
    private static final int LOAD = 10;
    private static final int LIE = 170;
    private static final int GONE = 24;
    private static final double TOUCH = 3.4;

    private final ScareKit kit;
    private final Player p;
    private final double[] floor;
    private final int room;
    private final float yaw;
    private Doll doll;
    private Location lamp;
    private long start = -1;
    private long drop;
    private long landed = -1;
    private double y;
    private double speed;
    private int seen;
    private int unseen;

    private FallAct(ScareKit kit, Player p, double[] floor, int room, float yaw) {
        this.kit = kit;
        this.p = p;
        this.floor = floor;
        this.room = room;
        this.yaw = yaw;
    }

    /** Si delante tiene un sitio con altura de sobra y a la vista, de arriba abajo. */
    static Optional<OwnAct> open(ScareKit kit, Player p, List<double[]> cells, Random rnd) {
        Location eye = p.getEyeLocation();
        for (double[] c : Stage.pick(cells, eye.getX(), p.getLocation().getY(), eye.getZ(), eye.getYaw(), AHEAD, rnd)) {
            int room = room(eye.getWorld(), c);
            if (room >= LEAST && kit.visible(eye, c)
                    && kit.sight.lineOfSight(eye, new Location(eye.getWorld(), c[0], c[1] + Math.min(room, 8) - 1, c[2]))) {
                return Optional.of(new FallAct(kit, p, c, room, rnd.nextFloat() * 360));
            }
        }
        return Optional.empty();
    }

    private static int room(World w, double[] c) {
        int free = 0;
        while (free < MOST) {
            Block b = w.getBlockAt((int) Math.floor(c[0]), (int) Math.floor(c[1] + 0.1) + free, (int) Math.floor(c[2]));
            if (!b.isPassable() || b.isLiquid()) {
                break;
            }
            free++;
        }
        return free;
    }

    @Override
    public boolean step(long tick) {
        if (this.start < 0) {
            this.start = tick;
            this.y = this.floor[1] + this.room - 1;
            // se lo dice alguien desde arriba, y luego cae
            this.drop = tick + Math.max(LOAD, this.kit.voices.say(this.p, Atmosphere.towards(this.p, this.at(), 4), "voz.fall", -17));
            this.doll = new Doll(this.kit.plugin, this.p, ResolvableProfile.resolvableProfile(this.p.getPlayerProfile()), 1, Pose.SLEEPING,
                    m -> { });
        }
        if (tick < this.drop) {
            return true;
        }
        if (this.landed < 0) {
            if (this.speed == 0) {
                this.kit.play(this.p, Atmosphere.towards(this.p, this.at(), 5), Sound.ITEM_TRIDENT_THROW, 1, 0.5);
            }
            this.fall(tick);
        }
        boolean watched = this.kit.sight.looksAt(this.p, 50, 32, this.at().add(0, 0.4, 0));
        this.seen += watched ? 2 : 0;
        this.unseen = watched ? 0 : this.unseen + 2;
        if (this.landed < 0) {
            return true;
        }
        boolean near = this.at().distance(this.p.getLocation()) < TOUCH;
        if (!near && tick - this.landed < LIE && (this.seen == 0 || this.unseen < GONE)) {
            return true;
        }
        if (watched) {
            this.kit.blink(this.p, tick);
        }
        this.kit.breath(this.p);
        return false;
    }

    /** Dos ticks de caída, como cae cualquiera. */
    private void fall(long tick) {
        for (int i = 0; i < 2; i++) {
            this.speed = (this.speed + 0.08) * 0.98;
            this.y -= this.speed;
        }
        if (this.y <= this.floor[1]) {
            this.y = this.floor[1];
            this.landed = tick;
            Location at = Atmosphere.towards(this.p, this.at(), 4);
            this.kit.play(this.p, at, Sound.ENTITY_PLAYER_BIG_FALL, 1, 0.6);
            this.kit.play(this.p, at, Sound.ENTITY_HOSTILE_BIG_FALL, 1, 0.5);
            this.kit.play(this.p, at, Sound.ENTITY_TURTLE_EGG_BREAK, 1, 0.5);
            this.p.spawnParticle(Particle.BLOCK, this.at().add(0, 0.1, 0), 30, 0.5, 0.1, 0.5, this.at().subtract(0, 0.5, 0).getBlock().getBlockData());
            this.kit.jolt(this.p, tick);
            this.lamp = this.kit.light(this.p, this.at().add(0, 1.1, 0), 10);
        }
        this.doll.put(this.at());
    }

    private Location at() {
        return new Location(this.p.getWorld(), this.floor[0], this.y, this.floor[2], this.yaw, 0);
    }

    @Override
    public boolean noticed() {
        return this.seen >= 4;
    }

    @Override
    public void stop() {
        this.kit.dark(this.p, this.lamp);
        if (this.doll != null) {
            this.doll.remove();
        }
    }
}
