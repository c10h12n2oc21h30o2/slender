package dev.two.slender.game;

import dev.two.slender.logic.LightDiff;
import dev.two.slender.logic.Loudness;
import dev.two.slender.logic.Stage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/** Lo que comparten los sustos, los de siempre y los propios de cada mapa (1.19): lo que oye y lo que ve un solo jugador. */
final class ScareKit {
    /** El golpe de sonido al tenerlo cerca: dos capas, y no siempre las mismas. */
    enum Sting {
        CURSE("golpe.1", Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1F, 1F, Sound.BLOCK_END_PORTAL_SPAWN, 0.8F, 1.3F),
        SHRIEK("golpe.2", Sound.ENTITY_ENDERMAN_DEATH, 1F, 0.5F, Sound.ITEM_TRIDENT_THUNDER, 0.8F, 0.7F),
        WAIL("golpe.3", Sound.ENTITY_GHAST_HURT, 1F, 0.5F, Sound.ENTITY_WITHER_SPAWN, 0.3F, 1.6F),
        FACE("golpe.cara", Sound.ENTITY_GHAST_SCREAM, 1F, 0.6F, Sound.ENTITY_ENDERMAN_SCREAM, 1F, 0.5F);

        /** El del paquete propio (1.20). */
        final String own;
        final Sound high;
        final float highVolume;
        final float highPitch;
        final Sound low;
        final float lowVolume;
        final float lowPitch;

        Sting(String own, Sound high, float highVolume, float highPitch, Sound low, float lowVolume, float lowPitch) {
            this.own = own;
            this.high = high;
            this.highVolume = highVolume;
            this.highPitch = highPitch;
            this.low = low;
            this.lowVolume = lowVolume;
            this.lowPitch = lowPitch;
        }

        private void play(Player p, Location at) {
            p.playSound(at, this.high, SoundCategory.HOSTILE, this.highVolume, this.highPitch);
            p.playSound(at, this.low, SoundCategory.HOSTILE, this.lowVolume, this.lowPitch);
        }
    }

    /** El falso no sube la estática por encima de esto: asusta, no mata. */
    private static final double STATIC_CAP = 55;
    private static final double SHOULDER = 0.45;

    final Plugin plugin;
    final SightService sight;
    final Flashlights flashlights;
    final Voices voices;
    /** Los sitios andables alrededor de un punto: {x, y, z} de los pies. */
    final Function<Location, List<double[]>> floor;
    private final PageManager pages;
    private final Function<UUID, SurvivorState> states;
    private final List<BukkitTask> tasks = new ArrayList<>();
    /** Bloques que solo existen en la pantalla de alguien: la linterna no puede poner ahí su luz, o les haría un agujero. */
    private final Set<Long> painted = new HashSet<>();

    ScareKit(Plugin plugin, Voices voices, SightService sight, Flashlights flashlights, PageManager pages,
            Function<UUID, SurvivorState> states, Function<Location, List<double[]>> floor) {
        this.plugin = plugin;
        this.voices = voices;
        this.sight = sight;
        this.flashlights = flashlights;
        this.pages = pages;
        this.states = states;
        this.floor = floor;
    }

    // ---- lo que se oye ----

    void play(Player p, Location at, Sound sound, double volume, double pitch) {
        p.playSound(at, sound, SoundCategory.HOSTILE, (float) volume, (float) pitch);
    }

    void later(Player p, long ticks, Runnable r) {
        this.tasks.add(Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            if (p.isOnline()) {
                r.run();
            }
        }, ticks));
    }

    /** Un punto a su espalda, a la altura de los oídos. */
    static Location behind(Player p, double blocks) {
        Vector back = p.getEyeLocation().getDirection().setY(0);
        back = back.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : back.normalize();
        return p.getEyeLocation().subtract(back.multiply(blocks));
    }

    /** Alguien pisa ahí, en el mismo suelo que él. */
    static void step(Player p, Location at, float pitch) {
        NamespacedKey floor = Registry.SOUNDS.getKey(
                p.getLocation().subtract(0, 0.2, 0).getBlock().getBlockData().getSoundGroup().getStepSound());
        Loudness.Placing how = Loudness.step(floor == null ? "BLOCK_GRASS_STEP" : floor.getKey().toUpperCase(Locale.ROOT).replace('.', '_'));
        Sound sound = MapAmbience.named(how.sound());
        if (sound != null) {
            p.playSound(at, sound, SoundCategory.HOSTILE, (float) how.volume(), pitch);
        }
    }

    /** Un paso a su espalda: el del suelo de verdad y, por debajo, el peso. */
    void tread(Player p, double back) {
        Location at = behind(p, back).subtract(0, 1.4, 0);
        step(p, at, 0.75F);
        this.play(p, at, Sound.ENTITY_HOGLIN_STEP, 0.35, 0.6);
    }

    /** Pasos detrás que se acercan. */
    void steps(Player p, double from, double to, int howMany, int every) {
        for (int i = 0; i < howMany; i++) {
            double back = from + (to - from) * i / Math.max(1, howMany - 1);
            this.later(p, (long) i * every, () -> this.tread(p, back));
        }
    }

    /** El golpe de sonido al verlo; si alguien le estaba hablando, se corta ahí. */
    void sting(Player p, Location at, Sting sting) {
        this.voices.hush(p);
        if (!this.voices.play(p, at, sting.own, Voices.FULL)) {
            sting.play(p, at);
        }
    }

    /** Aspira, espera y suelta, en su nuca. */
    void breath(Player p) {
        if (this.voices.play(p, behind(p, 0.8), "respira", -20)) {
            return;
        }
        this.play(p, behind(p, 1), Sound.ENTITY_PLAYER_BREATH, 1, 0.6);
        this.later(p, 16, () -> this.play(p, behind(p, 0.7), Sound.ENTITY_PLAYER_BREATH, 1, 0.5));
    }

    // ---- lo que se ve ----

    /** Mide 2,7: hacen falta casi tres bloques libres y secos. */
    static boolean fits(World w, double[] c) {
        for (double up : new double[]{0.1, 1.1, 2.1, 2.65}) {
            Block b = w.getBlockAt((int) Math.floor(c[0]), (int) Math.floor(c[1] + up), (int) Math.floor(c[2]));
            if (!b.isPassable() || b.isLiquid()) {
                return false;
            }
        }
        return true;
    }

    /** Se le ven la cara y el pecho. */
    boolean visible(Location eye, double[] c) {
        return this.sight.lineOfSight(eye, new Location(eye.getWorld(), c[0], c[1] + 2.35, c[2]))
                && this.sight.lineOfSight(eye, new Location(eye.getWorld(), c[0], c[1] + 1.5, c[2]));
    }

    /** Se le ve entero: los dos hombros, no medio cuerpo detrás de una columna. */
    boolean whole(Location eye, double[] c) {
        double dx = c[0] - eye.getX();
        double dz = c[2] - eye.getZ();
        double side = SHOULDER / Math.max(1, Math.hypot(dx, dz));
        return this.visible(eye, c)
                && this.sight.lineOfSight(eye, new Location(eye.getWorld(), c[0] - dz * side, c[1] + 1.4, c[2] + dx * side))
                && this.sight.lineOfSight(eye, new Location(eye.getWorld(), c[0] + dz * side, c[1] + 1.4, c[2] - dx * side));
    }

    /** Justo delante de él, donde quepa y se le vea la cara. */
    Optional<Location> ahead(Player p, Random rnd) {
        Location eye = p.getEyeLocation();
        return Stage.pick(this.floor.apply(p.getLocation()), eye.getX(), p.getLocation().getY(), eye.getZ(), eye.getYaw(), Stage.BLACKOUT, rnd).stream()
                .filter(c -> fits(eye.getWorld(), c) && this.visible(eye, c)).findFirst()
                .map(c -> new Location(eye.getWorld(), c[0], c[1], c[2]));
    }

    /** Una luz tenue que solo ve él; dónde ha quedado, o null si ahí no se puede. */
    Location light(Player p, Location at, int level) {
        Block b = at.getBlock();
        if (!b.getType().isAir() && b.getType() != Material.LIGHT || this.reserved().contains(LightDiff.pack(b.getX(), b.getY(), b.getZ()))) {
            return null;
        }
        Levelled light = (Levelled) Material.LIGHT.createBlockData();
        light.setLevel(level);
        p.sendBlockChange(b.getLocation(), light);
        return b.getLocation();
    }

    void dark(Player p, Location lamp) {
        if (lamp != null) {
            p.sendBlockChange(lamp, lamp.getBlock().getBlockData());
        }
    }

    /** Donde nadie más puede poner una luz: los marcos de las páginas y los bloques que no están de verdad. */
    Set<Long> reserved() {
        Set<Long> out = new HashSet<>(this.pages.framePositions());
        out.addAll(this.painted);
        return out;
    }

    void paint(Set<Long> cells) {
        this.painted.addAll(cells);
    }

    void unpaint(Set<Long> cells) {
        this.painted.removeAll(cells);
    }

    /** El chispazo de estática al verlo. */
    void jolt(Player p, long tick) {
        if (!this.voices.with(p, SoundCategory.HOSTILE, "chispazo", -23)) {
            p.playSound(p.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, 0.6F, 0.9F);
        }
        SurvivorState st = this.states.apply(p.getUniqueId());
        if (st != null) {
            st.glitchUntil = tick + 16;
            if (st.stat.value() < STATIC_CAP) {
                st.stat.bump(6);
            }
        }
    }

    /** Un corte de señal a oscuras y ya no está (la ceguera solo tapa de verdad mientras le quedan más de 20 ticks). */
    void blink(Player p, long tick) {
        SurvivorState st = this.states.apply(p.getUniqueId());
        if (st != null) {
            st.cutUntil = tick + 6;
        }
        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 26, 0, false, false, false));
        this.flashlights.flicker(p.getUniqueId(), 8);
        if (!this.voices.with(p, SoundCategory.HOSTILE, "corte", -18)) {
            p.playSound(p.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, SoundCategory.HOSTILE, 0.5F, 0.6F);
        }
    }

    // ---- recoger ----

    void tidy() {
        this.tasks.removeIf(t -> t.isCancelled() || !Bukkit.getScheduler().isQueued(t.getTaskId()));
    }

    void clear() {
        this.tasks.forEach(BukkitTask::cancel);
        this.tasks.clear();
        this.painted.clear();
    }
}
