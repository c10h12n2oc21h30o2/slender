package dev.two.slender.stats;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Cómo le fue a un jugador en una partida. {@code aliveTicks} son los ticks que estuvo jugando (hasta morir, escapar,
 * irse o acabar); {@code escapeTicks}, los que tardó en escapar o −1. Puro.
 */
public record PlayerResult(UUID id, String name, String role, String result, int pages, long aliveTicks, long escapeTicks) {
    public static final String SURVIVOR = "SURVIVOR";
    public static final String SLENDER = "SLENDER";
    /** Resultados: escapó, murió, seguía vivo al acabar, se fue antes del final, o jugó de Slender hasta el final. */
    public static final String ESCAPED = "ESCAPED";
    public static final String DEAD = "DEAD";
    public static final String ALIVE = "ALIVE";
    public static final String LEFT = "LEFT";
    public static final String HUNTER = "HUNTER";
    private static final Set<String> ROLES = Set.of(SURVIVOR, SLENDER);
    private static final Set<String> RESULTS = Set.of(ESCAPED, DEAD, ALIVE, LEFT, HUNTER);

    public PlayerResult {
        Objects.requireNonNull(id, "id");
        name = name == null ? "" : name;
        if (!ROLES.contains(role) || !RESULTS.contains(result)) {
            throw new IllegalArgumentException("Rol o resultado no válido: " + role + "/" + result);
        }
        if (pages < 0 || aliveTicks < 0 || escapeTicks < -1) {
            throw new IllegalArgumentException("Valores negativos en el resultado de " + id);
        }
    }

    public boolean survivor() {
        return SURVIVOR.equals(this.role);
    }

    public boolean left() {
        return LEFT.equals(this.result);
    }

    public boolean escaped() {
        return ESCAPED.equals(this.result);
    }
}
