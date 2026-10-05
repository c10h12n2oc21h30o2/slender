package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class GiveArgsTest {
    @Test
    void parse() {
        assertEquals(Optional.of(new FoundItem(ItemType.VARITA, 3)), GiveArgs.parse("varita", "3"));
        assertEquals(Optional.of(new FoundItem(ItemType.CAPA, 1)), GiveArgs.parse("CAPA", null));
        assertEquals(Optional.of(new FoundItem(ItemType.POCION, 1)), GiveArgs.parse("poción", "2"));
        assertEquals(Optional.of(new FoundItem(ItemType.MAPA, 2)), GiveArgs.parse("mapa", null));
        assertTrue(GiveArgs.parse("escoba", "1").isEmpty());
        assertTrue(GiveArgs.parse("mapa", "7").isEmpty());
        assertTrue(GiveArgs.parse("mapa", "dos").isEmpty());
    }
}
