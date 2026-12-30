package dev.two.slender.game;

import dev.two.slender.logic.Speech;
import dev.two.slender.logic.Tones;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Los sonidos del paquete propio (1.20). Le suenan a quien lo tiene; a quien no, nada, y lo dice, para que se le ponga el del
 * juego como siempre. Los volúmenes van en los dB con los que llegan ({@link dev.two.slender.logic.Loudness}). De las voces, a
 * cada uno le habla una sola: la que empieza calla a la que estuviera hablando.
 */
public final class Voices {
    /** A todo lo que dé. */
    static final double FULL = 0;
    /** De los pies, donde suena lo que va con él, a los oídos. */
    private static final double EARS = 1.6;

    private final Predicate<Player> has;
    /** false: ni susurros ni páginas leídas, solo los ruidos. */
    private final boolean talk;
    private final Speech speech = new Speech();

    public Voices(Predicate<Player> has, boolean talk) {
        this.has = has;
        this.talk = talk;
    }

    boolean has(Player p) {
        return this.has.test(p);
    }

    /** ¿Oye las voces? */
    boolean talks(Player p) {
        return this.talk && this.has(p);
    }

    /** Desde ahí; false si no tiene el paquete. */
    boolean play(Player p, Location at, SoundCategory category, String tone, double wanted) {
        return this.tone(p, tone).map(t -> {
            p.playSound(at, id(tone), category, (float) t.volume(wanted, at.distance(p.getEyeLocation())), 1F);
            return true;
        }).orElse(false);
    }

    boolean play(Player p, Location at, String tone, double wanted) {
        return this.play(p, at, SoundCategory.HOSTILE, tone, wanted);
    }

    /** Va con él, ande por donde ande. */
    boolean with(Player p, SoundCategory category, String tone, double wanted) {
        return this.tone(p, tone).map(t -> {
            p.playSound(p, id(tone), category, (float) t.volume(wanted, EARS), 1F);
            return true;
        }).orElse(false);
    }

    /** Con el volumen del juego: por encima de 1, no suena más fuerte, sino más lejos. */
    boolean far(Player p, Location at, SoundCategory category, String tone, double volume) {
        return this.tone(p, tone).map(t -> {
            p.playSound(at, id(tone), category, (float) volume, 1F);
            return true;
        }).orElse(false);
    }

    /** Lo que se tarda en decirle eso (ticks); 0 si no lo va a oír, por no tener el paquete o por haber quitado las voces. */
    long takes(Player p, String line) {
        return this.talk ? this.tone(p, line).map(Tones.Tone::saying).orElse(0L) : 0;
    }

    /** Alguien le dice algo desde ahí. Devuelve lo que tarda, como {@link #takes}: hasta entonces no hay que ponerle nada encima. */
    long say(Player p, Location at, String line, double wanted) {
        long takes = this.begin(p, line);
        if (takes > 0) {
            this.play(p, at, SoundCategory.HOSTILE, line, wanted);
        }
        return takes;
    }

    /** Lo mismo, dentro de su cabeza. */
    long tell(Player p, String line, double wanted) {
        long takes = this.begin(p, line);
        if (takes > 0) {
            this.with(p, SoundCategory.MASTER, line, wanted);
        }
        return takes;
    }

    private long begin(Player p, String line) {
        long takes = this.takes(p, line);
        if (takes > 0) {
            this.speech.begin(p.getUniqueId(), line, Bukkit.getCurrentTick(), takes).ifPresent(before -> p.stopSound(id(before)));
        }
        return takes;
    }

    /** ¿Le está hablando alguien ahora mismo? */
    boolean speaking(Player p) {
        return this.speech.busy(p.getUniqueId(), Bukkit.getCurrentTick());
    }

    /** Que se calle quien le esté hablando. */
    void hush(Player p) {
        this.speech.end(p.getUniqueId(), Bukkit.getCurrentTick()).ifPresent(line -> p.stopSound(id(line)));
    }

    void stop(Player p, String tone, SoundCategory category) {
        if (this.has(p)) {
            p.stopSound(id(tone), category);
        }
    }

    private Optional<Tones.Tone> tone(Player p, String name) {
        return this.has(p) ? Tones.PACK.get(name) : Optional.empty();
    }

    private static String id(String tone) {
        return "slender:" + tone;
    }
}
