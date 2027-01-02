package dev.two.slender.logic;

import java.util.List;
import java.util.Locale;

/** Lo propio de cada mapa (1.19): su fondo sonoro, por debajo de todo lo demás, y sus sustos, tres desde 1.22. Puro. */
public enum Mood {
    BOSQUE(Loop.WIND, 0.5, Act.TREE, Act.CIRCLE, Act.BATS),
    MAIZAL(Loop.WIND, 0.75, Act.SCARECROW, Act.CIRCLE, Act.SCARECROWS),
    SANATORIO(Loop.HUM, 0.5, Act.LIGHTS, Act.KNOCK, Act.PATIENTS),
    INSTITUTO(Loop.HUM, 0.7, Act.LIGHTS, Act.KNOCK, Act.CLASS),
    HW_TERRENOS(Loop.WIND, 0.6, Act.FILCH, Act.PRINTS, Act.BATS),
    HW_COMEDOR(Loop.HOLLOW, 0.8, Act.TABLE, Act.PRINTS, Act.CLASS),
    HW_MAZMORRAS(Loop.RUMBLE, 0.6, Act.ECHO, Act.PRINTS, Act.KNOCK),
    HW_ALA_ESTE(Loop.MURMUR, 0.7, Act.GRAMOPHONE, Act.PRINTS, Act.KNOCK),
    HW_PATIO(Loop.WIND, 0.9, Act.ARMOR, Act.ARMORS, Act.BATS),
    HW_AULAS(Loop.WHISPER, 0.7, Act.PUPIL, Act.KNOCK, Act.CLASS),
    HW_TORRES(Loop.WIND, 1.1, Act.FALL, Act.PRINTS, Act.BATS),
    /** Las cinco fases de la Noche del instituto. */
    INS_PATIO(Loop.WIND, 0.7, Act.PRINTS, Act.LIGHTS, Act.ECHO),
    INS_B(Loop.HUM, 0.9, Act.KNOCK, Act.LIGHTS, Act.ECHO),
    INS_A(Loop.WHISPER, 0.55, Act.ROLL, Act.PUPIL, Act.CLASS),
    INS_C(Loop.RUMBLE, 0.8, Act.GLASS, Act.LIGHTS, Act.KNOCK),
    INS_ARRIBA(Loop.MURMUR, 0.55, Act.CLASS, Act.PRINTS, Act.PUPIL),
    /** Los mapas propios. */
    OTHER(Loop.HOLLOW, 0.6, Act.LIGHTS, Act.PRINTS, Act.KNOCK);

    /**
     * Los sustos propios: qué son los diez primeros, en docs/superpowers/specs/2026-12-30-ambiente-por-mapa-design.md; los demás,
     * en 2026-12-31-mas-sustos-por-mapa-design.md; los dos últimos, en 2027-01-01-noche-instituto-design.md.
     */
    public enum Act {
        TREE("árbol"), SCARECROW("espantapájaros"), ARMOR("armadura"), LIGHTS("luces"), TABLE("mesa"), ECHO("eco"),
        GRAMOPHONE("gramófono"), PUPIL("alumno"), FILCH("Filch"), FALL("caída"),
        PRINTS("huellas"), KNOCK("puerta"), CIRCLE("vueltas"), BATS("murciélagos"),
        CLASS("clase"), PATIENTS("pacientes"), ARMORS("armaduras"), SCARECROWS("corro"),
        ROLL("lista"), GLASS("cristal");

        /** Cómo sale en el registro. */
        public final String label;

        Act(String label) {
            this.label = label;
        }
    }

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
    /** El primero, el de su página del diario. */
    public final List<Act> acts;
    private final Loop loop;

    Mood(Loop loop, double pitch, Act... acts) {
        this.loop = loop;
        this.pitch = pitch;
        this.acts = List.of(acts);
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
