package dev.two.slender.cosmetics;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EquippedClientTest {
    @Test
    void acceptsSlotsAndEffects() {
        Map<String, String> m = EquippedClient.validated(Map.of("title", "Escapista", "aura", "niebla"));
        assertEquals("Escapista", m.get("title"));
        assertEquals("niebla", m.get("aura"));
        assertThrows(UnsupportedOperationException.class, () -> m.put("trail", "x"));
    }

    @Test
    void anythingOddMeansNoCosmeticsAtAll() {
        assertTrue(EquippedClient.validated(null).isEmpty());
        assertTrue(EquippedClient.validated("aura").isEmpty());
        assertTrue(EquippedClient.validated(Map.of("aura", 7)).isEmpty());
        assertTrue(EquippedClient.validated(Map.of("AURA!", "niebla")).isEmpty());
        assertTrue(EquippedClient.validated(Map.of("aura", "x".repeat(65))).isEmpty());
        Map<String, String> many = new HashMap<>();
        for (int i = 0; i < 13; i++) {
            many.put("slot_" + (char) ('a' + i), "x");
        }
        assertTrue(EquippedClient.validated(many).isEmpty());
    }

    @Test
    void aurasInsideAMatchOnlyInPlainCoopForLivingSurvivors() {
        assertTrue(HubCosmetics.inMatchAllowed(true, true, false, true));
        assertFalse(HubCosmetics.inMatchAllowed(true, false, false, true), "asim: delataría al que se esconde");
        assertFalse(HubCosmetics.inMatchAllowed(true, true, true, true), "la noche: rompería la suplantación");
        assertFalse(HubCosmetics.inMatchAllowed(true, true, false, false), "muerto o Slender");
        assertFalse(HubCosmetics.inMatchAllowed(false, true, false, true));
    }

    @Test
    void everyKnownEffectBelongsToASlotTheHubUses() {
        assertEquals(java.util.Set.of("aura", "trail", "entrance", "victory"), CosmeticEffects.KNOWN.keySet());
        CosmeticEffects.KNOWN.values().forEach(list -> assertFalse(list.isEmpty()));
    }
}
