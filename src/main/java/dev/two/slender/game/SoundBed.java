package dev.two.slender.game;

import dev.two.slender.logic.Mood;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** El fondo sonoro del mapa, que va con cada jugador y se corta en seco cuando viene un susto (1.19). */
final class SoundBed {
    /** Lo que tarda en volver después de un silencio. */
    private static final long BACK = 60;

    private final Mood mood;
    /** null: quitado en el config. */
    private final Sound sound;
    private final Map<UUID, Long> next = new HashMap<>();
    private final Set<UUID> playing = new HashSet<>();

    SoundBed(Mood mood, boolean on) {
        this.mood = mood;
        this.sound = on ? MapAmbience.named(mood.sound()) : null;
    }

    /** Cada segundo. */
    void second(Player p, boolean quiet, long tick) {
        if (this.sound == null) {
            return;
        }
        if (quiet) {
            this.stop(p);
            this.next.put(p.getUniqueId(), tick + BACK);
        } else if (tick >= this.next.getOrDefault(p.getUniqueId(), 0L)) {
            for (int i = 0; i < this.mood.copies(); i++) {
                p.playSound(p, this.sound, SoundCategory.AMBIENT, (float) this.mood.volume(), (float) this.mood.pitch);
            }
            this.playing.add(p.getUniqueId());
            this.next.put(p.getUniqueId(), tick + this.mood.ticks());
        }
    }

    void stop(Player p) {
        this.next.remove(p.getUniqueId());
        if (this.playing.remove(p.getUniqueId())) {
            p.stopSound(this.sound, SoundCategory.AMBIENT);
        }
    }

    void clear() {
        this.next.clear();
        this.playing.clear();
    }
}
