package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class RewardMenuTest {
    @Test
    void slots() {
        assertArrayEquals(new int[]{11, 13, 15}, RewardMenu.cardSlots());
        assertArrayEquals(new int[]{20, 24}, RewardMenu.voteSlots());
        assertEquals(Optional.of(1), RewardMenu.cardAt(13));
        assertEquals(Optional.of(1), RewardMenu.voteAt(24));
        assertTrue(RewardMenu.cardAt(20).isEmpty());
        assertTrue(RewardMenu.voteAt(11).isEmpty());
    }
}
