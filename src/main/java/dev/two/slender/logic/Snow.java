package dev.two.slender.logic;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** La nieve de tele (1.18): qué capas tapan la pantalla según lo que lleve de estática. Puro. */
public final class Snow {
    /** Texturas que ya trae el juego y que, estiradas a toda la pantalla, parecen una tele sin señal. */
    public enum Layer {
        /** Motas sueltas: el 1 % de la pantalla. */
        SPECKS("environment/snow", false),
        /** Líneas de cinta de vídeo, nieve y cuadros: estas sí la aclaran entera. */
        LINES("entity/end_crystal/end_crystal_beam", true),
        NOISE("environment/clouds", true),
        BLOCKS("entity/guardian/guardian_beam", true);

        private final String texture;
        private final boolean bright;

        Layer(String texture, boolean bright) {
            this.texture = texture;
            this.bright = bright;
        }

        public String texture() {
            return this.texture;
        }

        public boolean bright() {
            return this.bright;
        }
    }

    /**
     * Ticks que se queda como mínimo cada cambio fuerte de brillo: más de tres destellos por segundo pueden dar un ataque
     * a quien tenga epilepsia fotosensible.
     */
    public static final int CALM = 8;
    private static final double SOFT = 20;
    private static final double BURSTS = 45;
    private static final double OFTEN = 70;
    private static final double ALWAYS = 85;
    private static final List<Set<Layer>> FULL = List.of(EnumSet.of(Layer.NOISE), EnumSet.of(Layer.LINES),
            EnumSet.of(Layer.NOISE, Layer.LINES), EnumSet.of(Layer.NOISE, Layer.BLOCKS), EnumSet.of(Layer.LINES, Layer.BLOCKS));
    private Set<Layer> strong = EnumSet.noneOf(Layer.class);
    private long changed = -CALM;

    /**
     * Cada 2 ticks.
     *
     * @param level la estática, de 0 a 100
     * @param seen  está viendo a uno falso: motas, que no lo tapan
     * @param cut   acaba de desaparecer: un golpe de nieve aunque no tenga estática
     */
    public Set<Layer> next(double level, boolean seen, boolean cut, long tick, Random rnd) {
        if (tick - this.changed >= CALM) {
            Set<Layer> want = cut && this.strong.isEmpty() ? EnumSet.of(Layer.LINES) : this.pick(level, rnd);
            if (!want.equals(this.strong)) {
                this.strong = want;
                this.changed = tick;
            }
        }
        double specks = level < SOFT ? 0 : level < BURSTS ? 0.5 : level < OFTEN ? 0.8 : 1;
        Set<Layer> out = EnumSet.noneOf(Layer.class);
        out.addAll(this.strong);
        if (seen || rnd.nextDouble() < specks) {
            out.add(Layer.SPECKS);
        }
        return Collections.unmodifiableSet(out);
    }

    private Set<Layer> pick(double level, Random rnd) {
        if (level >= ALWAYS) {
            return FULL.get(rnd.nextInt(FULL.size()));
        }
        boolean on = !this.strong.isEmpty();
        double chance = level < BURSTS ? 0
                : level < OFTEN ? on ? 0 : 0.03 + 0.07 * (level - BURSTS) / (OFTEN - BURSTS)
                : on ? 0.5 : 0.2;
        return rnd.nextDouble() < chance ? EnumSet.of(rnd.nextBoolean() ? Layer.LINES : Layer.NOISE) : EnumSet.noneOf(Layer.class);
    }

    /** Al morir se va perdiendo la señal hasta el negro. t: el tick de {@link DeathShot}. */
    public static Set<Layer> dying(int t) {
        int left = DeathShot.BLACK - t;
        if (left <= 0 || left > 2 * CALM + 6) {
            return Set.of();
        }
        return left > 2 * CALM ? Set.of(Layer.SPECKS) : left > CALM ? Set.of(Layer.SPECKS, Layer.LINES)
                : Set.of(Layer.SPECKS, Layer.LINES, Layer.NOISE);
    }
}
