package dev.two.slender.game;

import dev.two.slender.logic.SoloRules;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;

/**
 * Enganche de LA NOCHE ENTERA en una partida. Con hooks a null, Game se comporta como siempre. Los métodos con cuerpo
 * por defecto no hacen nada; solo páginas, tiempo y agresividad son obligatorios.
 */
public interface PhaseHooks {
    int pages(int spots);

    int timeSeconds(int pages);

    /** @param secsSincePage al ritmo del reloj de la partida: con el tiempo ×1,5, cada segundo cuenta 1/1,5 */
    double aggression(int collected, int total, double secsSincePage, boolean escape, SoloRules rules);

    /** Cómo va la noche, de 0 a 1, con {@code done} de 0 a 1 en esta partida: la hora que se ve en el cielo (1.19). */
    default double dusk(double done) {
        return done;
    }

    default boolean dormantAllowed() {
        return true;
    }

    default double staticFactor() {
        return 1.0;
    }

    /** Juega la fase como espectador desde el principio (perdidos). */
    default boolean startsAsSpectator(UUID id) {
        return false;
    }

    default void onStart(Game g) {
    }

    /** Cada 2 ticks de juego. */
    default void onTick(Game g) {
    }

    default void onSecond(Game g) {
    }

    default void onKill(Game g, Player p) {
    }

    /** Lo atrapan o le puede la estática: true = esta vez no muere, se encarga la fase (1.21). */
    default boolean onCaught(Game g, Player p) {
        return false;
    }

    /** ¿Puede coger páginas y salir? Si no, es la fase quien se lo dice (1.21). */
    default boolean whole(Game g, Player p) {
        return true;
    }

    /** Lo que va junto a la batería, en vez de por dónde queda la salida; null, nada (1.21). */
    default net.kyori.adventure.text.Component status(Game g) {
        return null;
    }

    /** ¿Parado el reloj de la partida? (1.21) */
    default boolean clockStopped(Game g) {
        return false;
    }

    /** Se acabó la partida, aunque siguen en ella unos segundos (1.21). */
    default void onEnd(Game g) {
    }

    /** Un superviviente activo se va (sale del servidor o cambia de mundo) en mitad de la fase. */
    default void onLeave(Game g, UUID id, Location last) {
    }

    default void onEscape(Game g, Player p) {
    }

    /** true = manejado (Game no sigue con su lógica). */
    default boolean onInteractBlock(Game g, Player p, Block b) {
        return false;
    }

    /** Qué hacer al intentar coger un objeto: IGNORE = no es de la fase; ALLOW = cogerlo; DENY = no cogerlo. */
    enum Pickup { IGNORE, ALLOW, DENY }

    default Pickup onPickup(Game g, Player p, Item item) {
        return Pickup.IGNORE;
    }

    default boolean onInteractEntity(Game g, Player p, Entity e) {
        return false;
    }

    /** ¿Puede Slender elegir y atrapar a este jugador? (Capa, Poción, nube de polvo: no.) */
    default boolean targetable(UUID id) {
        return true;
    }

    /** Factor de lo rápido que le sube la estática a este jugador (pasivas, mapa abierto, poder del grupo). */
    default double staticRate(UUID id) {
        return 1.0;
    }

    /** Clic derecho con un objeto de la noche: true = lo ha manejado la fase. */
    default boolean onUseItem(Game g, Player p, org.bukkit.inventory.ItemStack item) {
        return false;
    }

    /** La partida ha terminado y se ha limpiado; los jugadores ya no están en ella. */
    default void onFinish(Game g, PhaseResult r) {
    }

    default void onCleanup(Game g) {
    }
}
