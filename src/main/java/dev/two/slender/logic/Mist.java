package dev.two.slender.logic;

import java.util.Locale;

/** Cuánta niebla hay en una partida (1.19): hasta dónde se ve según las páginas y si hay bruma. Puro. */
public enum Mist {
    POCA(false, 8, 5, 4), NORMAL(true, 7, 4, 3), MUCHA(true, 5, 3, 3);

    private final boolean haze;
    private final int start;
    private final int least;
    private final int escape;

    Mist(boolean haze, int start, int least, int escape) {
        this.haze = haze;
        this.start = start;
        this.least = least;
        this.escape = escape;
    }

    public static Mist of(String word) {
        for (Mist m : values()) {
            if (word != null && m.name().equals(word.trim().toUpperCase(Locale.ROOT))) {
                return m;
            }
        }
        return NORMAL;
    }

    /** La bruma del cliente: empieza a 10 bloques, tapa del todo a 96 y toma el color del cielo. */
    public boolean haze() {
        return this.haze;
    }

    /** Distancia de visión, en trozos de mapa: se cierra con las páginas, pero nunca hasta no ver el mapa. */
    public int chunks(int pages, boolean escape) {
        return escape ? this.escape : Math.max(this.least, this.start - pages / 2);
    }
}
