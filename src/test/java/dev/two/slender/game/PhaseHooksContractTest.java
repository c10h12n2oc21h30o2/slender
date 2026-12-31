package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.SoloRules;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PhaseHooksContractTest {
    /** Solo 3 métodos obligatorios; el resto no hace nada por defecto (partida normal). */
    @Test
    void onlyThreeRequired() {
        PhaseHooks h = new PhaseHooks() {
            @Override
            public int pages(int spots) {
                return 3;
            }

            @Override
            public int timeSeconds(int pages) {
                return 360;
            }

            @Override
            public double aggression(int collected, int total, double secsSincePage, boolean escape, SoloRules rules) {
                return 1.0;
            }
        };
        assertEquals(3, h.pages(14));
        assertTrue(h.dormantAllowed());
        assertEquals(1.0, h.staticFactor());
        assertFalse(h.startsAsSpectator(UUID.randomUUID()));
        assertFalse(h.onInteractBlock(null, null, null));
        assertEquals(PhaseHooks.Pickup.IGNORE, h.onPickup(null, null, null));
        assertFalse(h.onInteractEntity(null, null, null));
        // casas y objetos (1.10): todos son objetivo, estática normal y ningún objeto se usa
        assertTrue(h.targetable(UUID.randomUUID()));
        assertEquals(1.0, h.staticRate(UUID.randomUUID()));
        assertFalse(h.onUseItem(null, null, null));
        // la hora (1.19): en una partida suelta, la de sus páginas
        assertEquals(0.4, h.dusk(0.4), 1e-9);
        // los poderes en solitario (1.21): si no hay fase que diga otra cosa, se muere, se cogen páginas y no hay nada que añadir
        assertFalse(h.onCaught(null, null));
        assertTrue(h.whole(null, null));
        assertNull(h.status(null));
        assertFalse(h.clockStopped(null));
    }

    @Test
    void resultKeepsSets() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        PhaseResult r = new PhaseResult(Game.Winner.SURVIVORS, false, Set.of(a), Set.of(b), List.of(a, b));
        assertEquals(Set.of(a), r.escaped());
        assertEquals(Set.of(b), r.dead());
        assertEquals(List.of(a, b), r.participants());
        assertFalse(r.aborted());
    }
}
