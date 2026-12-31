package dev.two.slender.game;

import dev.two.slender.logic.Knock;
import dev.two.slender.map.BlockPos;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** «Nadie llamó a la puerta» (1.22): golpes en una de verdad; al mirarla se abre sola, no hay nadie, y ya ha entrado. */
final class KnockAct implements OwnAct {
    private static final double CLOSEST = 3.5;
    private static final double FARTHEST = 13;
    private static final int BLACK = 22;

    private final ScareKit kit;
    private final MapDoors doors;
    private final Player p;
    private final SlenderBody body;
    private final BlockPos door;
    /** La cara de la puerta que da hacia él, y el suelo de delante. */
    private final Location front;
    private final Random rnd;
    private Knock mind;
    private Reveal reveal;

    private KnockAct(ScareKit kit, MapDoors doors, Player p, SlenderBody body, BlockPos door, Random rnd) {
        this.kit = kit;
        this.doors = doors;
        this.p = p;
        this.body = body;
        this.door = door;
        this.front = doors.front(door, p.getLocation());
        this.rnd = rnd;
    }

    /** Si tiene una cerca, a la vista y no de canto, aunque ahora no la mire. */
    static Optional<OwnAct> open(ScareKit kit, MapDoors doors, Player p, SlenderBody body, Random rnd) {
        return doors.around(p, CLOSEST, FARTHEST).stream()
                .filter(d -> doors.faces(d, p.getLocation()) && kit.sight.lineOfSight(p.getEyeLocation(), doors.front(d, p.getLocation()).add(0, 1.2, 0)))
                .findFirst().map(d -> new KnockAct(kit, doors, p, body, d, rnd));
    }

    @Override
    public boolean step(long tick) {
        if (this.reveal != null) {
            return this.reveal.step(tick);
        }
        if (this.mind == null) {
            // si estaba abierta, se cierra de golpe antes de llamar
            boolean slammed = this.doors.swing(this.door, false, this.p.getWorld().getPlayers());
            this.mind = new Knock(tick + (slammed ? 40 : 0));
        }
        Location ear = Atmosphere.towards(this.p, this.front.clone().add(0, 1.2, 0), 7);
        boolean watched = this.kit.sight.looksAt(this.p, 34, 18, this.front.clone().add(0, 1.2, 0), this.front.clone().add(0, 0.5, 0));
        switch (this.mind.step(tick, watched, this.front.distance(this.p.getLocation()))) {
            case KNOCK -> this.kit.play(this.p, ear, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 0.5, 0.6);
            case OPEN -> {
                if (!this.doors.swing(this.door, true, this.p.getWorld().getPlayers())) {
                    this.kit.play(this.p, ear, Sound.BLOCK_CHEST_LOCKED, 1, 0.6);
                }
                this.kit.jolt(this.p, tick);
            }
            case DARK -> {
                this.kit.flashlights.disable(this.p.getUniqueId(), tick + BLACK);
                this.kit.play(this.p, this.p.getLocation(), Sound.BLOCK_REDSTONE_TORCH_BURNOUT, 1, 0.6);
                this.comeIn();
            }
            case REVEAL -> {
                return this.show(tick);
            }
            case LEAVE -> {
                return false;
            }
            case WAIT -> {
            }
        }
        return true;
    }

    /** A oscuras, tres pisadas de la puerta a él. */
    private void comeIn() {
        for (int i = 1; i <= 3; i++) {
            double k = i / 4.0;
            this.kit.later(this.p, 5L * i, () -> {
                Location at = this.front.clone().add(this.p.getLocation().subtract(this.front).toVector().multiply(k));
                ScareKit.step(this.p, at, 0.6F);
                this.kit.play(this.p, at, Sound.ENTITY_HOGLIN_STEP, 0.4, 0.6);
            });
        }
    }

    private boolean show(long tick) {
        double[] c = {this.front.getX(), this.front.getY(), this.front.getZ()};
        Location at = this.kit.ahead(this.p, this.rnd).orElse(ScareKit.fits(this.front.getWorld(), c)
                && this.kit.visible(this.p.getEyeLocation(), c) && this.front.distance(this.p.getLocation()) > 2 ? this.front : null);
        if (at == null) {
            this.kit.breath(this.p);
            return false;
        }
        this.reveal = new Reveal(this.kit, this.p, this.body, at, ScareKit.Sting.WAIL, tick);
        return true;
    }

    @Override
    public boolean noticed() {
        return this.mind != null && this.mind.noticed();
    }

    @Override
    public void stop() {
        if (this.reveal != null) {
            this.reveal.stop();
        }
    }
}
