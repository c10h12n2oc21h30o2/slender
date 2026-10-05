package dev.two.slender.night.items;

import java.util.List;

/** Huecos de la barra en la noche: 0 linterna, 1 kit, 2–3 encontrados; 7 "Recompensa" en la sala. */
public final class Hotbar {
    public static final int FLASHLIGHT = 0;
    public static final int KIT = 1;
    public static final int REWARD = 7;

    private Hotbar() {
    }

    public static int foundSlot(int index) {
        return 2 + index;
    }

    /** Donde pueden ir las cabezas y lo demás que se coja: nunca en los huecos de los objetos. */
    public static List<Integer> freeForHeads() {
        return List.of(4, 5, 6, 7, 8);
    }
}
