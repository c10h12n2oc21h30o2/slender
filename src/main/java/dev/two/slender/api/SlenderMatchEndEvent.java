package dev.two.slender.api;

import java.util.Map;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Una partida acaba de quedar apuntada en el diario (ya está en disco). Lleva lo mismo que {@code finishedMatches}: ver
 * {@link MatchMaps}. Es un aviso: quien necesite no perderse ninguna (un reinicio, un plugin apagado) lee el diario.
 */
public final class SlenderMatchEndEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Map<String, Object> match;

    public SlenderMatchEndEvent(Map<String, Object> match) {
        this.match = match;
    }

    public Map<String, Object> match() {
        return this.match;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
