package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class NightItemsTest {
    @Test
    void keysAndMaterials() {
        assertEquals("objeto", NightItems.TYPE_KEY);
        assertEquals("nivel", NightItems.LEVEL_KEY);
        assertEquals("origen", NightItems.ORIGIN_KEY);
        assertEquals(Material.STICK, NightItems.material(ItemType.VARITA));
        assertEquals(Material.MAP, NightItems.material(ItemType.MAPA));
        assertEquals(Material.COOKIE, NightItems.material(ItemType.CHOCOLATE));
        assertEquals(Material.GUNPOWDER, NightItems.material(ItemType.POLVO));
        assertEquals(Material.PHANTOM_MEMBRANE, NightItems.material(ItemType.CAPA));
        assertEquals(Material.POTION, NightItems.material(ItemType.POCION));
    }
}
