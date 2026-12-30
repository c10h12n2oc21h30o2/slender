package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.logic.Loudness;
import java.util.Random;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/** Ala Este: «el gramófono suena sin disco; he oído mi nombre entre la música» (1.19). */
final class GramophoneAct implements OwnAct {
    private static final Sound RECORD = Sound.MUSIC_DISC_MELLOHI;
    private static final String OWN_RECORD = "musica.gramofono";
    /** Lo fuerte que lo trae el juego y a cuánto le llega (dB), y a cuántos bloques está. */
    private static final double SOURCE = -10;
    private static final double LEVEL = -23;
    private static final double AWAY = 7;
    /** Cuándo se para de golpe, cuándo lo llaman, cuándo se cierra la puerta y cuándo se acaba (ticks). */
    private static final int STOP = 190;
    private static final int NAME = 226;
    private static final int DOOR = 280;
    private static final int END = 300;

    private final ScareKit kit;
    private final Msg msg;
    private final MapDoors doors;
    private final Player p;
    private final Location where;
    private long start = -1;
    private long t;

    GramophoneAct(ScareKit kit, Msg msg, MapDoors doors, Player p, Random rnd) {
        this.kit = kit;
        this.msg = msg;
        this.doors = doors;
        this.p = p;
        this.where = Atmosphere.around(p, rnd, AWAY);
    }

    @Override
    public boolean step(long tick) {
        if (this.start < 0) {
            this.start = tick;
            if (!this.kit.voices.play(this.p, this.where, OWN_RECORD, LEVEL)) {
                this.kit.play(this.p, this.where, RECORD, Loudness.volume(SOURCE, LEVEL, AWAY), 0.56);
            }
        }
        this.t = tick - this.start;
        if (this.t == STOP) {
            this.stop();
            this.kit.play(this.p, this.where, Sound.ITEM_AXE_SCRAPE, 1, 0.6);
            this.kit.flashlights.flicker(this.p.getUniqueId(), 10);
        } else if (this.t == NAME) {
            if (this.kit.voices.say(this.p, ScareKit.behind(this.p, 0.8), "voz.gramophone", -17) == 0) {
                this.kit.play(this.p, ScareKit.behind(this.p, 0.8), Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 0.6, 0.6);
            }
            Hud.title(this.p, Component.empty(), this.msg.get("su-nombre", "nombre", this.p.getName()), 12, 26, 20);
            this.kit.jolt(this.p, tick);
        } else if (this.t == DOOR && !this.doors.stir(this.p, this.p.getWorld().getPlayers())) {
            this.kit.play(this.p, this.where, Sound.BLOCK_WOODEN_DOOR_CLOSE, 1, 0.6);
        }
        return this.t < END;
    }

    @Override
    public boolean noticed() {
        return this.t >= NAME;
    }

    @Override
    public void stop() {
        this.p.stopSound(RECORD, SoundCategory.HOSTILE);
        this.kit.voices.stop(this.p, OWN_RECORD, SoundCategory.HOSTILE);
    }
}
