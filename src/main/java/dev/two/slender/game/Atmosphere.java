package dev.two.slender.game;

import dev.two.slender.logic.Deck;
import dev.two.slender.logic.Drone;
import dev.two.slender.logic.Loudness;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class Atmosphere {
    /** Lo que le suena a cada uno. */
    private static final class Track {
        final Deck<Drone> deck;
        Sound playing;
        long next;
        long nextRoar;

        Track(Random rnd) {
            this.deck = new Deck<>(List.of(Drone.values()), rnd);
        }
    }

    private final Map<UUID, Track> tracks = new HashMap<>();

    /** Trozos que se ven: la niebla se cierra con las páginas, sin llegar a tapar el mapa. */
    public static int viewDistance(int pages, boolean escape) {
        return escape ? 3 : Math.max(4, 7 - pages / 2);
    }

    public void applyFog(Player var1, int var2, boolean var3) {
        int var4 = viewDistance(var2, var3);
        if (var1.getViewDistance() != var4) {
            var1.setViewDistance(var4);
        }

        if (var1.getSendViewDistance() != var4) {
            var1.setSendViewDistance(var4);
        }

    }

    public void darkness(Player var1) {
        var1.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 300, 0, false, false, false));
    }

    /**
     * Cada segundo (1.17): una ambientación larga cada vez, sin repetir y con un silencio entre una y otra, más corto
     * cuantas más páginas. Con quiet, ninguna: viene un susto y tiene que oírse el silencio.
     */
    public void ambient(Player p, double tension, boolean quiet, long tick, Random rnd) {
        Track t = this.tracks.computeIfAbsent(p.getUniqueId(), id -> new Track(rnd));
        if (tick % 100 == 0 && !bedrock(p)) {
            // la música del juego (pianos) rompe el miedo; en Bedrock esta orden callaría todo
            p.stopSound(SoundCategory.MUSIC);
        }
        if (quiet) {
            this.stop(p, t);
            t.next = tick + 60;
        } else if (tick >= t.next) {
            t.deck.next(d -> d.from <= tension).ifPresent(d -> {
                t.playing = MapAmbience.named(d.sound);
                play(p, d.blocks == 0 ? p.getLocation() : around(p, rnd, d.blocks), t.playing, (float) d.volume(), (float) d.pitch);
                t.next = tick + d.ticks() + Math.round((2 + rnd.nextDouble() * 8) * (1 - 0.6 * tension) * 20);
            });
        }
    }

    /** Huyendo: cada tanto ruge, y desde donde está de verdad. */
    public void roar(Player p, Location real, long tick, Random rnd) {
        Track t = this.tracks.computeIfAbsent(p.getUniqueId(), id -> new Track(rnd));
        if (t.nextRoar == 0) {
            t.nextRoar = tick + 160;
        } else if (tick >= t.nextRoar && real.getWorld() == p.getWorld() && real.distance(p.getLocation()) > 16) {
            t.nextRoar = tick + 20L * (12 + rnd.nextInt(14));
            p.playSound(towards(p, real, 8), Sound.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE,
                    (float) Loudness.volume(-6.2, -19, 8), 0.5F);
        }
    }

    private void stop(Player p, Track t) {
        if (t.playing != null) {
            p.stopSound(t.playing, SoundCategory.AMBIENT);
            t.playing = null;
        }
    }

    /** Se va: que no se lleve los sonidos largos a la estación. */
    public void forget(Player p) {
        Track t = this.tracks.remove(p.getUniqueId());
        if (t != null) {
            this.stop(p, t);
            p.stopSound(Sound.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE);
        }
    }

    public void clear() {
        this.tracks.clear();
    }

    static boolean bedrock(Player p) {
        String brand = p.getClientBrandName();
        return brand != null && brand.contains("Geyser");
    }

    public void heartbeat(Player var1, SurvivorState var2, double var3, long var5) {
        if (!(var3 > 15.0) && var5 >= var2.nextHeartbeatTick) {
            play(var1, var1.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1.0F, 1.0F);
            var2.nextHeartbeatTick = var5 + Math.round(8.0 + var3 / 15.0 * 32.0);
        }
    }

    /** Se abre la salida: un cuerno que oye todo el mundo (el de los asaltos, de antes, llegaba mudo). */
    public void escapeHorn(Collection<Player> players) {
        for (Player p : players) {
            p.playSound(p.getLocation(), Sound.ITEM_GOAT_HORN_SOUND_3, SoundCategory.MASTER, 1F, 0.6F);
        }
    }

    /** Cada página: un golpe hondo que oyen todos. Se ha enfadado. */
    public void pageTaken(Player p) {
        p.playSound(p.getLocation(), Sound.BLOCK_CONDUIT_DEACTIVATE, SoundCategory.MASTER, 0.6F, 0.5F);
    }

    /** Hacia allí, pero a max bloques como mucho: se oye de qué lado viene sin perderse por el camino. */
    static Location towards(Player p, Location source, double max) {
        Location eye = p.getEyeLocation();
        Vector to = source.toVector().subtract(eye.toVector());
        double d = to.length();
        return d < 0.1 ? eye : eye.add(to.multiply(Math.min(max, d) / d));
    }

    static Location around(Player var0, Random var1, double var2) {
        double var4 = var1.nextDouble() * Math.PI * 2.0;
        return var0.getLocation().add(Math.cos(var4) * var2, 1.0, Math.sin(var4) * var2);
    }

    static void play(Player var0, Location var1, Sound var2, float var3, float var4) {
        var0.playSound(var1, var2, SoundCategory.AMBIENT, var3, var4);
    }
}
