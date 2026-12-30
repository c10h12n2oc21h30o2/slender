package dev.two.slender.logic;

/** Las ambientaciones largas (1.17): suena una cada vez, y todas llegan al mismo volumen. Puro. */
public enum Drone {
    CAVE("AMBIENT_CAVE", -14.6, 11.2, 0.8, 6, 0),
    WASTES("AMBIENT_NETHER_WASTES_MOOD", -21.2, 13.9, 0.6, 0, 0),
    CRIMSON("AMBIENT_CRIMSON_FOREST_MOOD", -25.1, 12.9, 0.6, 0, 0),
    WARPED("AMBIENT_WARPED_FOREST_MOOD", -21.2, 4.6, 0.5, 0, 0),
    SOULS("AMBIENT_SOUL_SAND_VALLEY_MOOD", -21.3, 13.4, 0.6, 0, 0.2),
    DEEP("AMBIENT_UNDERWATER_LOOP_ADDITIONS_ULTRA_RARE", -25.7, 16.5, 0.6, 0, 0.2),
    PULSE("BLOCK_CONDUIT_AMBIENT", -18.6, 4.3, 0.5, 0, 0.35),
    HORN("ITEM_GOAT_HORN_SOUND_6", -13.6, 5.4, 0.5, 10, 0.45),
    SHRIEK("BLOCK_SCULK_SHRIEKER_SHRIEK", -16.2, 3.6, 0.5, 8, 0.5),
    CLOSER("ENTITY_WARDEN_NEARBY_CLOSEST", -16.5, 3.1, 0.5, 0, 0.6),
    ANGER("ENTITY_WARDEN_ANGRY", -19.5, 3.3, 0.5, 6, 0.7),
    EARTH("ENTITY_WARDEN_EMERGE", -7.5, 6.2, 0.5, 0, 0.75),
    /** Los del paquete propio (1.20), solo para quien lo tiene. */
    OWN_DEEP("fondo.hondo", 0, 0), OWN_METAL("fondo.metal", 8, 0.1), OWN_MACHINE("fondo.maquina", 9, 0.2), OWN_CHOIR("fondo.coro", 9, 0.3),
    OWN_CROWD("fondo.multitud", 7, 0.4), OWN_STRINGS("fondo.cuerdas", 0, 0.55);

    /** A cuánto llegan todas (dB). */
    public static final double LEVEL = -27;

    public final String sound;
    /** Lo fuerte que lo trae el juego (dB) y lo que dura el más largo de los suyos. */
    public final double level;
    public final double seconds;
    public final double pitch;
    /** A cuántos bloques, en una dirección cualquiera; 0 = alrededor. */
    public final double blocks;
    /** Desde qué tensión (0 a 1). */
    public final double from;
    private final boolean own;

    /** Uno del paquete: lo que dura y lo fuerte que está lo dice su lista. */
    Drone(String tone, double blocks, double from) {
        Tones.Tone t = Tones.PACK.get(tone).orElseThrow(() -> new IllegalStateException("falta " + tone));
        this.sound = tone;
        this.level = t.level();
        this.seconds = t.seconds();
        this.pitch = 1;
        this.blocks = blocks;
        this.from = from;
        this.own = true;
    }

    Drone(String sound, double level, double seconds, double pitch, double blocks, double from) {
        this.sound = sound;
        this.level = level;
        this.seconds = seconds;
        this.pitch = pitch;
        this.blocks = blocks;
        this.from = from;
        this.own = false;
    }

    /** ¿Es del paquete propio? */
    public boolean own() {
        return this.own;
    }

    public double volume() {
        return Loudness.volume(this.level, LEVEL, this.blocks);
    }

    /** Lo que ocupa de verdad: más grave es más lento. */
    public long ticks() {
        return (long) Math.ceil(this.seconds / this.pitch * 20);
    }
}
