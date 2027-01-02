package dev.two.slender.game;

import dev.two.slender.logic.Loudness;
import dev.two.slender.map.Ambience;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.MapLight;
import dev.two.slender.map.SoundZone;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class MapAmbience {
    private final Plugin plugin;
    private final World world;
    private final Ambience amb;
    private final Map<String, Sound> sounds = new HashMap<>();
    private final Map<BlockPos, Boolean> lit = new HashMap<>();
    private final LightSuppression off = new LightSuppression();

    MapAmbience(Plugin plugin, World world, Ambience amb) {
        this.plugin = plugin;
        this.world = world;
        this.amb = amb;
    }

    void second(List<Player> players, Random random) {
        if (!this.amb.sounds().isEmpty()) {
            for (Player p : players) {
                Location at2 = p.getLocation();
                List<SoundZone> sounds = this.amb.sounds();
                double x = at2.getX();
                double z = at2.getZ();
                Objects.requireNonNull(random);
                for (SoundZone soundZone : SoundZone.due(sounds, x, z, random::nextDouble)) {
                    Location at = new Location(this.world, soundZone.center().x() + 0.5, soundZone.center().y() + 0.5, soundZone.center().z() + 0.5);
                    boolean fixed = soundZone.radius() <= 10;
                    // la mitad llegaba tan floja que no se oía: más fuerte, más cerca u otro parecido (1.17)
                    Loudness.Placing how = Loudness.audible(soundZone.sound(), soundZone.volume(),
                            fixed ? at.distance(p.getEyeLocation()) : 4.0 + random.nextDouble() * 6.0);
                    Sound sound = this.sound(how.sound());
                    if (sound != null) {
                        p.playSound(fixed ? Atmosphere.towards(p, at, how.blocks()) : Atmosphere.around(p, random, how.blocks()),
                                sound, SoundCategory.AMBIENT, (float) how.volume(), soundZone.pitch());
                    }
                }
            }

        }
    }

    void lights(long tick, Random random) {
        for (MapLight mapLight : this.amb.lights()) {
            boolean ok = mapLight.litAt(tick, random.nextDouble()) && !this.off.suppressed(mapLight.pos(), tick);
            if (!Boolean.valueOf(ok).equals(this.lit.get(mapLight.pos())) && this.apply(mapLight.pos(), ok)) {
                this.lit.put(mapLight.pos(), ok);
            }
        }

    }

    void reset() {
        for (BlockPos pos : this.lit.keySet()) {
            this.apply(pos, true);
        }

        this.lit.clear();
        this.off.clear();
    }

    /** Apaga hasta untilTick las luces del mapa a ≤ radius de center (siguen apagadas aunque toque encenderlas). */
    void suppress(Location center, double radius, long untilTick) {
        for (MapLight l : this.amb.lights()) {
            BlockPos p = l.pos();
            double dx = p.x() + 0.5 - center.getX();
            double dy = p.y() + 0.5 - center.getY();
            double dz = p.z() + 0.5 - center.getZ();
            if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                this.off.suppress(p, untilTick);
                if (this.apply(p, false)) {
                    this.lit.put(p, false);
                }
            }
        }
    }

    private boolean apply(BlockPos pos, boolean ok) {
        Block blockAt = this.world.getBlockAt(pos.x(), pos.y(), pos.z());
        if (!LightSuppression.toggles(blockAt.getType()) || !(blockAt.getBlockData() instanceof Lightable)) {
            return false;
        } else {
            Lightable blockData = (Lightable)blockAt.getBlockData();
            if (blockData.isLit() != ok) {
                blockData.setLit(ok);
                blockAt.setBlockData(blockData, false);
            }

            return true;
        }
    }

    private Sound sound(String constant) {
        if (this.sounds.containsKey(constant)) {
            return this.sounds.get(constant);
        } else {
            Sound named = named(constant);
            if (named == null) {
                this.plugin.getLogger().warning("Sonido desconocido en el mapa: " + constant);
            }

            this.sounds.put(constant, named);
            return named;
        }
    }

    /** El sonido de esa constante de Bukkit, o null. */
    public static Sound named(String constant) {
        try {
            return (Sound) Sound.class.getField(constant).get(null);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
