package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HouseTest {
    @Test
    void eachHouseHasItsKit() {
        assertEquals(ItemType.VARITA, House.GRYFFINDOR.kit());
        assertEquals(ItemType.MAPA, House.RAVENCLAW.kit());
        assertEquals(ItemType.CHOCOLATE, House.HUFFLEPUFF.kit());
        assertEquals(ItemType.POLVO, House.SLYTHERIN.kit());
        for (House h : House.values()) {
            assertFalse(h.kit().rare(), h.name());
            assertEquals(h, h.kit().house());
        }
        assertEquals("red", House.GRYFFINDOR.color());
        assertEquals("green", House.SLYTHERIN.color());
        assertEquals("hufflepuff", House.HUFFLEPUFF.key());
    }

    @Test
    void raresHaveNoHouse() {
        assertTrue(ItemType.CAPA.rare());
        assertTrue(ItemType.POCION.rare());
        assertNull(ItemType.CAPA.house());
        assertNull(ItemType.POCION.house());
        assertEquals("pocion", ItemType.POCION.key());
    }
}
