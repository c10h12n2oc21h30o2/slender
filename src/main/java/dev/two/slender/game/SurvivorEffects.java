package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.logic.Tones;
import java.util.Random;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class SurvivorEffects {
    private static final String NOISE = "|/\\#@%&$!?";
    /** Lo que dura la mirada del Enderman (14,4 s) a ese tono. */
    private static final float STARE_PITCH = 0.7F;
    private static final long STARE = Math.round(14.4 / STARE_PITCH * 20);
    /** Las del paquete (1.20): la nota que sube mientras lo mira, y cuánto aguanta si aparta la vista un momento (ticks). */
    static final String STARE_TONE = "mirada";
    private static final int GLANCE = 6;
    /** Cada trozo de estática dura 20 ticks y se funde con el siguiente en 4. */
    private static final long PIECE = 16;
    /** A cuánto llega con la estática a tope (dB): como el siseo de siempre. */
    private static final double HISS = -18;
    /** Desde aquí, de vez en cuando, hay alguien debajo del ruido. */
    private static final double RADIO = 45;
    private final Msg msg;
    private final Voices voices;

    public SurvivorEffects(Msg msg, Voices voices) {
        this.msg = msg;
        this.voices = voices;
    }

    public void applyStamina(Player p, SurvivorState state, boolean sprinting, double seconds) {
        state.stamina.update(seconds, sprinting);
        p.setExp((float)Math.min(0.999, state.stamina.fraction()));
        if (!state.stamina.canSprint()) {
            if (p.getFoodLevel() != 6) {
                p.setFoodLevel(6);
            }

            if (p.isSprinting()) {
                p.setSprinting(false);
            }
        } else if (p.getFoodLevel() != 20) {
            p.setFoodLevel(20);
        }

    }

    /** looking: está mirando al de verdad. */
    public void applyStatic(Player p, SurvivorState st, boolean looking, long tick, Random rnd) {
        int level = st.stat.level();
        if (level >= 2) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 80, 0, false, false, false));
        }

        if (level >= 3 && tick % 40L == 0L) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 25, 0, false, false, false));
        }

        if (this.voices.has(p)) {
            this.television(p, st, looking, tick, rnd);
            return;
        }
        // un siseo de tele sin señal que sube y baja con ella (1.17): el fuego al apagarse es ruido blanco puro
        double hiss = st.stat.hiss();
        if (hiss > 0 && tick % 8L == 0L) {
            p.playSound(p.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, (float)hiss, 0.9F + 0.05F * (float)(tick / 8L % 5L));
        }

        // la mirada va creciendo durante 14 s: una sola vez (antes se ponía otra encima cada segundo), y se corta al apartar la vista
        if (level >= 2 && tick >= st.stareUntil) {
            p.playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE, 1.0F, STARE_PITCH);
            st.stareUntil = tick + STARE;
        } else if (level < 2 && st.stareUntil > tick) {
            p.stopSound(Sound.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE);
            st.stareUntil = 0L;
        }

    }

    /** Con el paquete (1.20): ruido de tele cada vez más fuerte, alguien debajo y una nota que no deja de subir mientras lo mira. */
    private void television(Player p, SurvivorState st, boolean looking, long tick, Random rnd) {
        double value = st.stat.value();
        if (st.stat.hiss() > 0 && tick >= st.nextNoise) {
            st.nextNoise = tick + PIECE;
            this.voices.with(p, SoundCategory.HOSTILE, "estatica." + Math.max(1, Math.min(4, st.stat.level() + 1)), HISS + 20 * Math.log10(st.stat.hiss()));
        }
        if (value < RADIO) {
            st.nextVoice = 0;
        } else if (st.nextVoice == 0) {
            st.nextVoice = tick + 30;
        } else if (tick >= st.nextVoice && !this.voices.speaking(p)) {
            st.nextVoice = tick + 130 + rnd.nextInt(150);
            st.radio.next(v -> true).ifPresent(v -> this.voices.tell(p, v, HISS + 3));
        }
        if (looking) {
            st.lookedAt = tick;
            if (tick >= st.stareUntil && this.voices.with(p, SoundCategory.HOSTILE, STARE_TONE, -14)) {
                st.stareUntil = tick + Tones.PACK.get(STARE_TONE).orElseThrow().ticks();
            }
        } else if (st.stareUntil > tick && tick - st.lookedAt > GLANCE) {
            this.voices.stop(p, STARE_TONE, SoundCategory.HOSTILE);
            st.stareUntil = 0;
        }
    }

    /** glitch: un chispazo de estática aunque no la tenga (acaba de ver a uno). */
    public Component actionBar(SurvivorState state, double battery, boolean lit, boolean glitch, Random random) {
        int level = Math.max(state.stat.level(), glitch ? 2 : 0);
        if (level < 1) {
            return this.msg.get("actionbar-survivor", "battery", bar(battery, lit ? "yellow" : "gray"), "stamina", bar(state.stamina.value(), "aqua"));
        } else {
            StringBuilder out = new StringBuilder();

            for(int i = 0; i < 6 + level * 6; ++i) {
                out.append("|/\\#@%&$!?".charAt(random.nextInt("|/\\#@%&$!?".length())));
            }

            return this.msg.get("static-glitch", "noise", out.toString());
        }
    }

    static String bar(double value, String color) {
        int n = (int)Math.max(0L, Math.min(10L, Math.round(value / 10.0)));
        return "<" + color + ">" + "|".repeat(n) + "</" + color + "><dark_gray>" + "|".repeat(10 - n) + "</dark_gray>";
    }
}
