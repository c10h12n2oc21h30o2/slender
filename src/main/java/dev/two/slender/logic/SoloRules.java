package dev.two.slender.logic;

/**
 * Cómo se porta Slender según cuántos queden vivos (1.13, 1.22): cuantos menos, menos agresivo. Puro.
 *
 * @param maxAnger lo más que suma el tiempo sin encontrar páginas (1.17): perderse no lo convierte en cazador
 */
public record SoloRules(double pageWeight, boolean frontAppear, int escapeGraceSeconds, double escapeAggression,
        double maxAnger) {
    /** Reglas de siempre (3 o más jugadores). */
    public static final SoloRules GROUP = new SoloRules(1.0, true, 0, 10.0, 8.0);

    public static SoloRules forPlayers(int survivors, SoloRules solo, SoloRules duo) {
        return switch (survivors) {
            case 1 -> solo;
            case 2 -> duo;
            default -> GROUP;
        };
    }
}
