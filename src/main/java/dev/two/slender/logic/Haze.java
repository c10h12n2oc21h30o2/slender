package dev.two.slender.logic;

import java.util.Optional;

/**
 * La estática en un móvil (1.20), que no puede tapar la pantalla con una imagen: bruma gris y temblor, según la fuerza del
 * fotograma que vería uno de Java ({@link Signal}). Aquí, cuándo hay que decírsela. Puro.
 */
public final class Haze {
    /** Por debajo solo se ensucian los bordes: en el móvil, nada. */
    static final int FAINT = 2;
    /** Desde esta tiembla, y el temblor se acaba solo: cada tantos ticks se vuelve a pedir. */
    private static final int SHAKES = 3;
    private static final int AGAIN = 10;
    private int told;
    private long when;

    /** La fuerza, si hay que decírsela ahora: 0 es que se le quita. */
    public Optional<Integer> next(String frame, long tick) {
        int strength = Signal.strength(frame);
        int now = strength < FAINT ? 0 : strength;
        if (now == this.told && (now < SHAKES || tick - this.when < AGAIN)) {
            return Optional.empty();
        }
        this.told = now;
        this.when = tick;
        return Optional.of(now);
    }

    /** Se acabó: ¿hay algo que quitarle? */
    public boolean gone() {
        boolean was = this.told != 0;
        this.told = 0;
        return was;
    }
}
