package dev.two.slender.night.items;

import java.util.Locale;

/** Las 4 casas de LA NOCHE ENTERA: cada una con su kit y su pasiva (spec B §4). */
public enum House {
    GRYFFINDOR(ItemType.VARITA, "red"),
    RAVENCLAW(ItemType.MAPA, "blue"),
    HUFFLEPUFF(ItemType.CHOCOLATE, "yellow"),
    SLYTHERIN(ItemType.POLVO, "green");

    private final ItemType kit;
    private final String color;

    House(ItemType kit, String color) {
        this.kit = kit;
        this.color = color;
    }

    public ItemType kit() {
        return this.kit;
    }

    /** Color MiniMessage de la casa. */
    public String color() {
        return this.color;
    }

    /** Para las claves de mensajes (objeto-casa-&lt;key&gt;, objeto-pasiva-&lt;key&gt;). */
    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
