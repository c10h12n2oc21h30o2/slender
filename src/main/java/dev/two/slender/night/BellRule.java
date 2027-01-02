package dev.two.slender.night;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.bukkit.configuration.ConfigurationSection;

/**
 * El timbre de la noche del instituto: suena, y durante unos segundos él pasa por el pasillo. Quien se mueva queda oído; si nadie lo hace, pasa de
 * largo y deja un respiro. Nunca mata por sí solo, y espera si alguien ya tiene otro problema encima. Puro.
 */
public final class BellRule {
    /** Lo que se deja pasar desde que acaba lo que lo tenía esperando (s). */
    private static final double AFTER_WAIT = 10;

    /** Números del config ({@code noche-instituto.timbre}): cada cuánto, lo que suena, lo que escucha, el margen en bloques y el respiro. */
    public record Settings(double everyMin, double everyMax, double rings, double listens, double blocks, double calm) {
        public static Settings from(ConfigurationSection c) {
            double min = read(c, "cada-min", 150);
            return new Settings(min, Math.max(min, read(c, "cada-max", 240)), Math.max(1, read(c, "suena", 4)), Math.max(1, read(c, "quietos", 8)),
                    Math.max(0.5, read(c, "bloques", 1.5)), Math.max(0, read(c, "calma", 20)));
        }

        private static double read(ConfigurationSection c, String key, double normal) {
            return c == null ? normal : c.getDouble(key, normal);
        }

        /** {@code cada-min: 0} lo quita. */
        public boolean on() {
            return this.everyMin > 0;
        }
    }

    /** Dónde está alguien, y si va agachado: entonces no hace ruido. */
    public record Spot(double x, double y, double z, boolean sneaking) {
        private double to(Spot o) {
            return Math.sqrt((this.x - o.x) * (this.x - o.x) + (this.y - o.y) * (this.y - o.y) + (this.z - o.z) * (this.z - o.z));
        }
    }

    public enum Cue {
        NONE,
        /** Empieza a sonar. */
        RING,
        /** Ha dejado de sonar: a partir de aquí, quietos. */
        LISTEN,
        /** Nadie se ha movido: pasa de largo. */
        CALM,
        /** Se acabó, y ha oído a alguien. */
        END,
        /** Ha pasado algo peor a media escucha: se deja, sin más. */
        DROPPED
    }

    /** @param heard a quién acaba de oír */
    public record Step(Cue cue, List<UUID> heard) {
    }

    private enum Stage {
        QUIET, RINGING, LISTENING
    }

    private static final Step NOTHING = new Step(Cue.NONE, List.of());

    private final Settings set;
    private final Random random;
    private final Map<UUID, Spot> from = new HashMap<>();
    private final Set<UUID> heard = new HashSet<>();
    private Stage stage = Stage.QUIET;
    /** Cuándo toca lo siguiente. */
    private double next;

    public BellRule(Settings set, double now, Random random) {
        this.set = set;
        this.random = random;
        this.again(now);
    }

    private void again(double now) {
        this.stage = Stage.QUIET;
        this.next = now + this.set.everyMin() + this.random.nextDouble() * (this.set.everyMax() - this.set.everyMin());
    }

    /** ¿Está sonando o escuchando? */
    public boolean busy() {
        return this.stage != Stage.QUIET;
    }

    /**
     * Cada pocos ticks.
     *
     * @param wait  él está a la vista o persiguiendo, hay un ritual o a alguien le falta la cabeza; solo se pregunta cuando hace falta
     * @param alive dónde está cada uno de los que siguen en pie
     */
    public Step step(double now, BooleanSupplier wait, Map<UUID, Spot> alive) {
        if (this.stage == Stage.QUIET) {
            if (now >= this.next - AFTER_WAIT && wait.getAsBoolean()) {
                this.next = now + AFTER_WAIT;
            }
            if (now < this.next) {
                return NOTHING;
            }
            this.stage = Stage.RINGING;
            this.next = now + this.set.rings();
            return new Step(Cue.RING, List.of());
        }
        if (wait.getAsBoolean()) {
            this.again(now);
            return new Step(Cue.DROPPED, List.of());
        }
        if (this.stage == Stage.RINGING) {
            if (now < this.next) {
                return NOTHING;
            }
            this.stage = Stage.LISTENING;
            this.next = now + this.set.listens();
            this.from.clear();
            this.from.putAll(alive);
            this.heard.clear();
            return new Step(Cue.LISTEN, List.of());
        }
        List<UUID> caught = this.listen(alive);
        if (now < this.next) {
            return caught.isEmpty() ? NOTHING : new Step(Cue.NONE, caught);
        }
        Cue end = this.heard.isEmpty() ? Cue.CALM : Cue.END;
        this.again(now);
        return new Step(end, caught);
    }

    private List<UUID> listen(Map<UUID, Spot> alive) {
        this.from.keySet().retainAll(alive.keySet()); // si cae y vuelve, desde donde vuelva
        List<UUID> out = new ArrayList<>();
        alive.forEach((id, at) -> {
            Spot before = this.from.get(id);
            if (before == null || at.sneaking()) {
                this.from.put(id, at);
            } else if (at.to(before) > this.set.blocks() && this.heard.add(id)) {
                out.add(id);
            }
        });
        return out;
    }
}
