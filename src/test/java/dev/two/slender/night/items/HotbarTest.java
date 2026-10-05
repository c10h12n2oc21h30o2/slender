package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.Test;

class HotbarTest {
    @Test
    void slots() {
        assertEquals(1, Hotbar.KIT);
        assertEquals(2, Hotbar.foundSlot(0));
        assertEquals(3, Hotbar.foundSlot(1));
        assertEquals(7, Hotbar.REWARD);
        assertEquals(List.of(4, 5, 6, 7, 8), Hotbar.freeForHeads());
        for (int s = 0; s <= 3; s++) {
            assertFalse(Hotbar.freeForHeads().contains(s));
        }
    }
}
