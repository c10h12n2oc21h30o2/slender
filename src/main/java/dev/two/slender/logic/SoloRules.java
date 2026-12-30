package dev.two.slender.logic;

/**
 * Cómo se porta Slender según cuántos empiecen (1.13): quien juega solo tiene un rival menos agresivo. Puro.
 *
 * @param maxAnger lo más que suma el tiempo sin encontrar páginas (1.17): perderse no lo convierte en cazador
 */
public record SoloRules(double pageWeight, boolean frontAppear, int escapeGraceSeconds, double escapeAggression,
        double maxAnger) {
    /** Reglas de siempre (2 o más jugadores). */
    public static final SoloRules GROUP = new SoloRules(1.0, true, 0, 10.0, 8.0);

    /** Las de solo si empieza un único superviviente; si no, las de siempre. */
    public static SoloRules forPlayers(int survivors, SoloRules solo) {
        return survivors == 1 ? solo : GROUP;
    }
}
