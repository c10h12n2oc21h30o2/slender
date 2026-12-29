package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class HeadRoomTest {
    /** 1.15: la luz ambiental a la altura de la cabeza no quita sitios a los baúles ni a los braseros. */
    @Test
    void ambientLightLeavesTheCellClear() {
        assertTrue(NightPhase.headFree(Material.AIR));
        assertTrue(NightPhase.headFree(Material.LIGHT));
        assertFalse(NightPhase.headFree(Material.STONE));
    }
}
