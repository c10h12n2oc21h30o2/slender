package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 1.17: que nada (sustos, señales, músicas) salga dos veces seguidas. */
class DeckTest {
    @Test
    void everythingComesOutBeforeRepeatingAndNeverTwiceInARow() {
        Deck<String> d = new Deck<>(List.of("a", "b", "c", "d"), new Random(3));
        String last = null;
        for (int round = 0; round < 50; round++) {
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < 4; i++) {
                String s = d.next(x -> true).orElseThrow();
                assertNotEquals(last, s);
                last = s;
                seen.add(s);
            }
            assertEquals(4, seen.size(), "cada ronda, las cuatro");
        }
    }

    @Test
    void whatDoesNotFitStaysForLater() {
        Deck<String> d = new Deck<>(List.of("a", "b", "c"), new Random(1));
        assertEquals("b", d.next("b"::equals).orElseThrow());
        assertEquals(Set.of("a", "c"), Set.of(d.next(x -> true).orElseThrow(), d.next(x -> true).orElseThrow()));
        assertEquals(Optional.empty(), d.next(x -> false));
    }

    @Test
    void theOnlyOneThatFitsMayRepeat() {
        Deck<String> d = new Deck<>(List.of("a", "b"), new Random(1));
        assertEquals("a", d.next("a"::equals).orElseThrow());
        assertEquals("a", d.next("a"::equals).orElseThrow(), "si solo cabe ese, antes eso que nada");
    }
}
