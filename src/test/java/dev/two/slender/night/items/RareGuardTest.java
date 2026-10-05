package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Revisión final 4: otra Capa o Poción con una activa se perdía (y dejaba un muñeco de Slender suelto). */
class RareGuardTest {
    @Test
    void oneInvisibilityAtATime() {
        assertFalse(ItemEffects.rareBlocked(ItemType.POCION, false, false));
        assertTrue(ItemEffects.rareBlocked(ItemType.POCION, false, true));
        assertTrue(ItemEffects.rareBlocked(ItemType.POCION, true, false));
        assertTrue(ItemEffects.rareBlocked(ItemType.CAPA, true, false));
        assertTrue(ItemEffects.rareBlocked(ItemType.CAPA, false, true));
        assertFalse(ItemEffects.rareBlocked(ItemType.VARITA, true, true));
    }
}
