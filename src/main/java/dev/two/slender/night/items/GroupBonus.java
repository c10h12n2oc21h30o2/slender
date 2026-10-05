package dev.two.slender.night.items;

import java.util.Locale;

/** Recompensas de grupo que se votan en la sala; valen para la fase siguiente (spec B §7.3). */
public enum GroupBonus {
    EXTRA_CHEST, SLOWER_SLENDER, KIT_CHARGE, SPARKLES;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
