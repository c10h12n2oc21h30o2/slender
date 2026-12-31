package dev.two.slender.game;

import dev.two.slender.logic.Trail;
import dev.two.slender.logic.Twin;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.ItemStack;

/**
 * El doble de un jugador (1.21): su nombre encima, su linterna en la mano y su luz. Solo lo ve él. Por dónde anda lo dice
 * {@link Trail} y qué le pasa, {@link Twin}.
 */
public final class TwinBody {
    private static final double HEAD = 1.62;
    private static final double CHEST = 1;
    private static final int LIGHT = 10;
    /** A cuántos grados del centro lo está alumbrando, y a cuántos, solo viendo. */
    private static final double BEAM = 20;
    private static final double VIEW = 50;
    private static final double SEES = 32;
    /** Cada cuántos pasos de los suyos se le oye pisar (0,1 s cada uno), y desde dónde como mucho: más allá no llega. */
    private static final int TREAD = 4;
    private static final double HEARD = 10;
    private static final String WHISPER = "susurro.7";

    private final ScareKit kit;
    private final Player p;
    private final double range;
    private final Doll doll;
    private final PrivateLight light;
    private Location at;
    private int steps;

    private TwinBody(ScareKit kit, Player p, double range, ItemStack lamp, Location at) {
        this.kit = kit;
        this.p = p;
        this.range = range;
        this.at = at;
        this.light = new PrivateLight(kit, p, LIGHT);
        this.doll = new Doll(kit.plugin, p, ResolvableProfile.resolvableProfile(p.getPlayerProfile()), 1, Pose.STANDING, m -> {
            m.customName(Component.text(p.getName()));
            m.setCustomNameVisible(true);
            m.getEquipment().setItemInMainHand(lamp);
        });
    }

    /** @return null si ahora mismo lo vería aparecer */
    static TwinBody open(ScareKit kit, Player p, double range, ItemStack lamp, Trail.Step where) {
        Location at = place(p, where);
        return kit.sight.looksAt(p, VIEW, 64, up(at, HEAD), up(at, CHEST)) ? null : new TwinBody(kit, p, range, lamp, at);
    }

    private static Location place(Player p, Trail.Step s) {
        return new Location(p.getWorld(), s.x(), s.y(), s.z(), s.yaw(), s.pitch());
    }

    private static Location up(Location at, double y) {
        return at.clone().add(0, y, 0);
    }

    /** Un paso más por donde pasó él. */
    public void walk(Trail.Step s) {
        this.at = place(this.p, s);
        this.doll.pose(s.crouched() ? Pose.SNEAKING : Pose.STANDING);
        this.doll.put(this.at);
        this.light.put(up(this.at, CHEST));
        if (++this.steps % TREAD == 0) {
            ScareKit.step(this.p, Atmosphere.towards(this.p, this.at, HEARD), 0.85F);
        }
    }

    /** Alumbrado: quieto, vuelto hacia él, y temblando cada vez más. */
    public void tremble(double fading) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        double much = 0.03 + 0.09 * fading;
        Location l = this.at.clone().add(rnd.nextDouble(-much, much), 0, rnd.nextDouble(-much, much));
        l.setDirection(this.p.getEyeLocation().toVector().subtract(up(this.at, HEAD).toVector()));
        l.setYaw(l.getYaw() + (float) rnd.nextDouble(-90 * much, 90 * much));
        this.doll.put(l);
        this.p.spawnParticle(Particle.SMOKE, up(this.at, CHEST), 1 + (int) (8 * fading), 0.25, 0.6, 0.25, 0.01);
        if (++this.steps % TREAD == 0) {
            this.p.playSound(Atmosphere.towards(this.p, up(this.at, HEAD), 5), Sound.ENTITY_CREAKING_TWITCH, SoundCategory.HOSTILE, 1F,
                    0.8F + (float) fading * 0.6F);
        }
    }

    /** ¿Le da de lleno con la linterna? */
    public boolean lit() {
        return this.kit.flashlights.isOn(this.p.getUniqueId())
                && this.kit.sight.looksAt(this.p, BEAM, this.range, up(this.at, HEAD), up(this.at, CHEST));
    }

    /** ¿Lo tiene a la vista? */
    public boolean seen() {
        return this.kit.sight.looksAt(this.p, VIEW, SEES, up(this.at, HEAD), up(this.at, CHEST));
    }

    /** Lo que le separa de él, en línea recta. */
    public double away() {
        return this.p.getWorld() == this.at.getWorld() ? this.p.getLocation().distance(this.at) : Double.MAX_VALUE;
    }

    /** «Date la vuelta», desde donde viene; sin el paquete, un susurro del juego. */
    public void whisper() {
        Location from = Atmosphere.towards(this.p, up(this.at, HEAD), 3);
        if (this.kit.voices.say(this.p, from, WHISPER, -18) == 0) {
            this.kit.play(this.p, from, Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 0.5, 0.6);
        }
    }

    /** Se deshace en humo, y se le va la luz. */
    public void fade() {
        this.p.spawnParticle(Particle.LARGE_SMOKE, up(this.at, CHEST), 40, 0.25, 0.7, 0.25, 0.02);
        this.kit.flashlights.flicker(this.p.getUniqueId(), 8);
        if (!this.kit.voices.with(this.p, SoundCategory.HOSTILE, "corte", -18)) {
            this.kit.play(this.p, this.p.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 0.5, 0.6);
        }
        this.remove();
    }

    public void remove() {
        // solo se calla él: puede que le estén leyendo una página
        this.kit.voices.stop(this.p, WHISPER, SoundCategory.HOSTILE);
        this.doll.remove();
        this.light.off();
    }
}
