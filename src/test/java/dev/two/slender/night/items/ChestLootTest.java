package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChestLootTest {
    @Test
    void withoutRaresAnotherHouseAtLevelTwo() {
        Random r = new Random(1);
        for (int i = 0; i < 500; i++) {
            FoundItem f = ChestLoot.roll(House.RAVENCLAW, 0, r);
            assertFalse(f.type().rare());
            assertNotEquals(ItemType.MAPA, f.type());
            assertEquals(2, f.level());
        }
    }

    @Test
    void alwaysRareGivesBoth() {
        Random r = new Random(2);
        Set<ItemType> seen = EnumSet.noneOf(ItemType.class);
        for (int i = 0; i < 2000; i++) {
            FoundItem f = ChestLoot.roll(House.GRYFFINDOR, 1.0, r);
            assertTrue(f.type().rare());
            seen.add(f.type());
        }
        assertEquals(EnumSet.of(ItemType.CAPA, ItemType.POCION), seen);
    }
}
