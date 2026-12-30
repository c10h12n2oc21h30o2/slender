package dev.two.slender.game;

import dev.two.slender.logic.Deck;
import dev.two.slender.logic.Drone;
import dev.two.slender.logic.Loudness;
import java.util.Arrays;
import java.util.HashMap;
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
        Drone playing;
        /** Ya se ha callado todo: viene un susto. */
        boolean hushed;
        long next;
        long nextRoar;

        Track(boolean own, Random rnd) {
            this.deck = new Deck<>(Arrays.stream(Drone.values()).filter(d -> own || !d.own()).toList(), rnd);
        }
    }

    /** La de juguete (1.20): larga, así que se corta en seco como el fondo. */
    static final String MUSIC_BOX = "musica.caja";
    private static final String SIREN = "sirena";

    private final Voices voices;
    private final Map<UUID, Track> tracks = new HashMap<>();

    public Atmosphere(Voices voices) {
        this.voices = voices;
    }

    private Track track(Player p, Random rnd) {
        return this.tracks.computeIfAbsent(p.getUniqueId(), id -> new Track(this.voices.has(p), rnd));
    }

    /** Hasta dónde ve, en trozos de mapa (Mist). */
    public void applyFog(Player p, int chunks) {
        if (p.getViewDistance() != chunks) {
            p.setViewDistance(chunks);
        }
        if (p.getSendViewDistance() != chunks) {
            p.setSendViewDistance(chunks);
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
        Track t = this.track(p, rnd);
        if (tick % 100 == 0 && !bedrock(p)) {
            // la música del juego (pianos) rompe el miedo; en Bedrock esta orden callaría todo
            p.stopSound(SoundCategory.MUSIC);
        }
        if (quiet) {
            if (!t.hushed) {
                this.stop(p, t);
            }
            t.hushed = true;
            t.next = tick + 60;
        } else if (tick >= t.next) {
            t.hushed = false;
            t.deck.next(d -> d.from <= tension).ifPresent(d -> {
                t.playing = d;
                Location at = d.blocks == 0 ? p.getLocation() : around(p, rnd, d.blocks);
                if (d.own()) {
                    this.voices.play(p, at, SoundCategory.AMBIENT, d.sound, Drone.LEVEL);
                } else {
                    play(p, at, MapAmbience.named(d.sound), (float) d.volume(), (float) d.pitch);
                }
                t.next = tick + d.ticks() + Math.round((2 + rnd.nextDouble() * 8) * (1 - 0.6 * tension) * 20);
            });
        }
    }

    /** Huyendo: cada tanto ruge, y desde donde está de verdad. */
    public void roar(Player p, Location real, long tick, Random rnd) {
        Track t = this.track(p, rnd);
        if (t.nextRoar == 0) {
            t.nextRoar = tick + 160;
        } else if (tick >= t.nextRoar && real.getWorld() == p.getWorld() && real.distance(p.getLocation()) > 16) {
            t.nextRoar = tick + 20L * (12 + rnd.nextInt(14));
            if (rnd.nextBoolean() || !this.voices.play(p, towards(p, real, 5), "grito.lejos", -19)) {
                p.playSound(towards(p, real, 8), Sound.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE,
                        (float) Loudness.volume(-6.2, -19, 8), 0.5F);
            }
        }
    }

    private void stop(Player p, Track t) {
        this.voices.stop(p, MUSIC_BOX, SoundCategory.HOSTILE);
        if (t.playing != null) {
            if (t.playing.own()) {
                this.voices.stop(p, t.playing.sound, SoundCategory.AMBIENT);
            } else {
                p.stopSound(MapAmbience.named(t.playing.sound), SoundCategory.AMBIENT);
            }
            t.playing = null;
        }
    }

    /** Se va: que no se lleve los sonidos largos a la estación. */
    public void forget(Player p) {
        Track t = this.tracks.remove(p.getUniqueId());
        if (t != null) {
            this.stop(p, t);
            p.stopSound(Sound.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE);
            this.voices.stop(p, SurvivorEffects.STARE_TONE, SoundCategory.HOSTILE);
            this.voices.stop(p, SIREN, SoundCategory.MASTER);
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

    /** Se abre la salida: un cuerno (el de los asaltos, de antes, llegaba mudo); con el paquete, una sirena. */
    public void escapeHorn(Player p) {
        if (!this.voices.with(p, SoundCategory.MASTER, SIREN, -12)) {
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
