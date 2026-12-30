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

    public SurvivorEffects(Msg var1, Voices voices) {
        this.msg = var1;
        this.voices = voices;
    }

    public void applyStamina(Player var1, SurvivorState var2, boolean var3, double var4) {
        var2.stamina.update(var4, var3);
        var1.setExp((float)Math.min(0.999, var2.stamina.fraction()));
        if (!var2.stamina.canSprint()) {
            if (var1.getFoodLevel() != 6) {
                var1.setFoodLevel(6);
            }

            if (var1.isSprinting()) {
                var1.setSprinting(false);
            }
        } else if (var1.getFoodLevel() != 20) {
            var1.setFoodLevel(20);
        }

    }

    /** looking: está mirando al de verdad. */
    public void applyStatic(Player var1, SurvivorState var2, boolean looking, long var3, Random rnd) {
        int var5 = var2.stat.level();
        if (var5 >= 2) {
            var1.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 80, 0, false, false, false));
        }

        if (var5 >= 3 && var3 % 40L == 0L) {
            var1.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 25, 0, false, false, false));
        }

        if (this.voices.has(var1)) {
            this.television(var1, var2, looking, var3, rnd);
            return;
        }
        // un siseo de tele sin señal que sube y baja con ella (1.17): el fuego al apagarse es ruido blanco puro
        double hiss = var2.stat.hiss();
        if (hiss > 0 && var3 % 8L == 0L) {
            var1.playSound(var1.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, (float)hiss, 0.9F + 0.05F * (float)(var3 / 8L % 5L));
        }

        // la mirada va creciendo durante 14 s: una sola vez (antes se ponía otra encima cada segundo), y se corta al apartar la vista
        if (var5 >= 2 && var3 >= var2.stareUntil) {
            var1.playSound(var1.getLocation(), Sound.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE, 1.0F, STARE_PITCH);
            var2.stareUntil = var3 + STARE;
        } else if (var5 < 2 && var2.stareUntil > var3) {
            var1.stopSound(Sound.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE);
            var2.stareUntil = 0L;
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
    public Component actionBar(SurvivorState var1, double var2, boolean var4, boolean glitch, Random var5) {
        int var6 = Math.max(var1.stat.level(), glitch ? 2 : 0);
        if (var6 < 1) {
            return this.msg.get("actionbar-survivor", "battery", bar(var2, var4 ? "yellow" : "gray"), "stamina", bar(var1.stamina.value(), "aqua"));
        } else {
            StringBuilder var7 = new StringBuilder();

            for(int var8 = 0; var8 < 6 + var6 * 6; ++var8) {
                var7.append("|/\\#@%&$!?".charAt(var5.nextInt("|/\\#@%&$!?".length())));
            }

            return this.msg.get("static-glitch", "noise", var7.toString());
        }
    }

    static String bar(double var0, String var2) {
        int var3 = (int)Math.max(0L, Math.min(10L, Math.round(var0 / 10.0)));
        return "<" + var2 + ">" + "|".repeat(var3) + "</" + var2 + "><dark_gray>" + "|".repeat(10 - var3) + "</dark_gray>";
    }
}
