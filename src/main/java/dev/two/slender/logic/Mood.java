package dev.two.slender.logic;

import java.util.Locale;

/** Lo propio de cada mapa (1.19): su fondo sonoro, por debajo de todo lo demás, y su susto. Puro. */
public enum Mood {
    BOSQUE(Loop.WIND, 0.5, Act.TREE),
    MAIZAL(Loop.WIND, 0.75, Act.SCARECROW),
    SANATORIO(Loop.HUM, 0.5, Act.LIGHTS),
    INSTITUTO(Loop.HUM, 0.7, Act.LIGHTS),
    HW_TERRENOS(Loop.WIND, 0.6, Act.FILCH),
    HW_COMEDOR(Loop.HOLLOW, 0.8, Act.TABLE),
    HW_MAZMORRAS(Loop.RUMBLE, 0.6, Act.ECHO),
    HW_ALA_ESTE(Loop.MURMUR, 0.7, Act.GRAMOPHONE),
    HW_PATIO(Loop.WIND, 0.9, Act.ARMOR),
    HW_AULAS(Loop.WHISPER, 0.7, Act.PUPIL),
    HW_TORRES(Loop.WIND, 1.1, Act.FALL),
    /** Los mapas propios. */
    OTHER(Loop.HOLLOW, 0.6, Act.LIGHTS);

    /** El susto de cada uno: qué son, en docs/superpowers/specs/2026-12-30-ambiente-por-mapa-design.md. */
    public enum Act { TREE, SCARECROW, ARMOR, LIGHTS, TABLE, ECHO, GRAMOPHONE, PUPIL, FILCH, FALL }

    /** Los sonidos largos que valen de fondo: lo fuertes que los trae el juego (dB) y lo que duran. */
    private enum Loop {
        WIND("ITEM_ELYTRA_FLYING", -28.1, 10.2),
        HUM("BLOCK_BEACON_AMBIENT", -26.8, 5.6),
        HOLLOW("AMBIENT_NETHER_WASTES_LOOP", -38.4, 28.5),
        RUMBLE("AMBIENT_BASALT_DELTAS_LOOP", -35.0, 43.2),
        MURMUR("AMBIENT_WARPED_FOREST_LOOP", -41.1, 48.9),
        WHISPER("AMBIENT_CRIMSON_FOREST_LOOP", -37.2, 39.2);

        final String sound;
        final double level;
        final double seconds;

        Loop(String sound, double level, double seconds) {
            this.sound = sound;
            this.level = level;
            this.seconds = seconds;
        }
    }

    /** A cuánto llegan (dB): se nota en los silencios. */
    private static final double LEVEL = -34;
    /** De los pies, donde suena, a los oídos. */
    private static final double EARS = 1.6;
    /** Lo que sube uno flojo cada vez que se dobla (dB): el juego no deja pasar del volumen 1. */
    private static final double DOUBLED = 5;

    public final double pitch;
    public final Act act;
    private final Loop loop;

    Mood(Loop loop, double pitch, Act act) {
        this.loop = loop;
        this.pitch = pitch;
        this.act = act;
    }

    public static Mood of(String mapId) {
        for (Mood m : values()) {
            if (m != OTHER && m.name().equals(mapId.toUpperCase(Locale.ROOT))) {
                return m;
            }
        }
        return OTHER;
    }

    public String sound() {
        return this.loop.sound;
    }

    public double seconds() {
        return this.loop.seconds;
    }

    /** Cuántas veces a la vez hay que ponerlo. */
    public int copies() {
        int n = 1;
        while (n < 3 && this.together(n) < LEVEL - 1) {
            n++;
        }
        return n;
    }

    public double volume() {
        return Loudness.volume(this.together(this.copies()), LEVEL, EARS);
    }

    /** A cuánto llega al final (dB). */
    public double level() {
        return Loudness.reach(this.together(this.copies()), this.volume(), EARS);
    }

    private double together(int copies) {
        return this.loop.level + DOUBLED * Math.log(copies) / Math.log(2);
    }

    /** Cada cuánto se vuelve a poner: en segundos enteros y antes de que se acabe. */
    public long ticks() {
        return (long) Math.floor(this.loop.seconds / this.pitch) * 20;
    }
}
