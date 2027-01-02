package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NightItemsTest {
    @Test
    void keys() {
        assertEquals("objeto", NightItems.TYPE_KEY);
        assertEquals("nivel", NightItems.LEVEL_KEY);
        assertEquals("origen", NightItems.ORIGIN_KEY);
    }

    /** Revisión final 3: con un objeto en la mano, el clic en una puerta la abre y no gasta el objeto. */
    @Test
    void doorsAreNotItemUses() {
        org.junit.jupiter.api.Assertions.assertTrue(NightItems.usesOnClick(false, false));
        org.junit.jupiter.api.Assertions.assertTrue(NightItems.usesOnClick(true, false));
        org.junit.jupiter.api.Assertions.assertFalse(NightItems.usesOnClick(true, true));
    }
}
