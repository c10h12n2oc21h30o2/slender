package dev.two.slender.game;

import dev.two.slender.logic.Loudness;
import dev.two.slender.map.Ambience;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.MapLight;
import dev.two.slender.map.SoundZone;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

final class MapAmbience {
    private final Plugin plugin;
    private final World world;
    private final Ambience amb;
    private final Map<String, Sound> sounds = new HashMap();
    private final Map<BlockPos, Boolean> lit = new HashMap();
    private final LightSuppression off = new LightSuppression();

    MapAmbience(Plugin var1, World var2, Ambience var3) {
        this.plugin = var1;
        this.world = var2;
        this.amb = var3;
    }

    void second(List<Player> var1, Random var2) {
        if (!this.amb.sounds().isEmpty()) {
            Iterator var3 = var1.iterator();

            while(var3.hasNext()) {
                Player var4 = (Player)var3.next();
                Location var5 = var4.getLocation();
                List var10000 = this.amb.sounds();
                double var10001 = var5.getX();
                double var10002 = var5.getZ();
                Objects.requireNonNull(var2);
                Iterator var6 = SoundZone.due(var10000, var10001, var10002, var2::nextDouble).iterator();

                while(var6.hasNext()) {
                    SoundZone var7 = (SoundZone)var6.next();
                    Location at = new Location(this.world, var7.center().x() + 0.5, var7.center().y() + 0.5, var7.center().z() + 0.5);
                    boolean fixed = var7.radius() <= 10;
                    // la mitad llegaba tan floja que no se oía: más fuerte, más cerca u otro parecido (1.17)
                    Loudness.Placing how = Loudness.audible(var7.sound(), var7.volume(),
                            fixed ? at.distance(var4.getEyeLocation()) : 4.0 + var2.nextDouble() * 6.0);
                    Sound var8 = this.sound(how.sound());
                    if (var8 != null) {
                        var4.playSound(fixed ? Atmosphere.towards(var4, at, how.blocks()) : Atmosphere.around(var4, var2, how.blocks()),
                                var8, SoundCategory.AMBIENT, (float) how.volume(), var7.pitch());
                    }
                }
            }

        }
    }

    void lights(long var1, Random var3) {
        Iterator var4 = this.amb.lights().iterator();

        while(var4.hasNext()) {
            MapLight var5 = (MapLight)var4.next();
            boolean var6 = var5.litAt(var1, var3.nextDouble()) && !this.off.suppressed(var5.pos(), var1);
            if (!Boolean.valueOf(var6).equals(this.lit.get(var5.pos())) && this.apply(var5.pos(), var6)) {
                this.lit.put(var5.pos(), var6);
            }
        }

    }

    void reset() {
        Iterator var1 = this.lit.keySet().iterator();

        while(var1.hasNext()) {
            BlockPos var2 = (BlockPos)var1.next();
            this.apply(var2, true);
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

    private boolean apply(BlockPos var1, boolean var2) {
        Block var3 = this.world.getBlockAt(var1.x(), var1.y(), var1.z());
        if (!LightSuppression.toggles(var3.getType()) || !(var3.getBlockData() instanceof Lightable)) {
            return false;
        } else {
            Lightable var4 = (Lightable)var3.getBlockData();
            if (var4.isLit() != var2) {
                var4.setLit(var2);
                var3.setBlockData(var4, false);
            }

            return true;
        }
    }

    private Sound sound(String var1) {
        if (this.sounds.containsKey(var1)) {
            return (Sound)this.sounds.get(var1);
        } else {
            Sound var2 = named(var1);
            if (var2 == null) {
                this.plugin.getLogger().warning("Sonido desconocido en el mapa: " + var1);
            }

            this.sounds.put(var1, var2);
            return var2;
        }
    }

    /** El sonido de esa constante de Bukkit, o null. */
    static Sound named(String constant) {
        try {
            return (Sound) Sound.class.getField(constant).get(null);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
