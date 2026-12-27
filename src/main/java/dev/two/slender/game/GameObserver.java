package dev.two.slender.game;

import java.util.UUID;

/**
 * Quien mira una partida sin cambiar sus reglas (el diario y las estadísticas). Con observer a null, Game se comporta
 * como siempre. Lo que lance una excepción aquí no debe romper la partida: quien lo implemente la captura.
 */
public interface GameObserver {
    /** Ya repartidos los papeles y colocados los jugadores. */
    void onStart(Game g);

    void onEscape(Game g, UUID id);

    void onDeath(Game g, UUID id);

    /** Un participante se va (comando, desconexión o cambio de mundo) con la partida en juego. */
    void onLeave(Game g, Participant p, LeaveReason why);

    /** La partida llega a su final. {@code stopped}: la han parado a mano, o una recarga o un apagado. */
    void onEnd(Game g, Game.Winner winner, boolean stopped);

    /** Se limpia la partida; si no había pasado por {@link #onEnd}, es que se fueron todos. */
    void onReset(Game g);
}
