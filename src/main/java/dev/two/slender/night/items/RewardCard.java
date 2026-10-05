package dev.two.slender.night.items;

import java.util.Locale;

/** Cartas de recompensa al ganar una fase (spec B §7.3), en el orden en que se ofrecen. */
public enum RewardCard {
    UPGRADE_ITEM, UPGRADE_PASSIVE, RARE, OTHER_ITEM, FROGS;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
