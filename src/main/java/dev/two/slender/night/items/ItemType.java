package dev.two.slender.night.items;

import java.util.Locale;

/** Los objetos de la noche: los 4 kits de casa y los 2 raros (spec B §5). */
public enum ItemType {
    VARITA(false),
    MAPA(false),
    CHOCOLATE(false),
    POLVO(false),
    CAPA(true),
    POCION(true);

    private final boolean rare;

    ItemType(boolean rare) {
        this.rare = rare;
    }

    public boolean rare() {
        return this.rare;
    }

    /** La casa de la que es kit, o null si es raro. */
    public House house() {
        for (House h : House.values()) {
            if (h.kit() == this) {
                return h;
            }
        }
        return null;
    }

    /** Para las claves de mensajes (objeto-&lt;key&gt;). */
    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
