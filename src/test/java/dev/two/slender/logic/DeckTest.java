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

    /** 1.19: el susto propio del mapa tiene que salir: entre los dos primeros, y si no cabía, en cuanto quepa. */
    @Test
    void oneCanBeAmongTheFirst() {
        Set<Integer> places = new HashSet<>();
        for (int seed = 0; seed < 60; seed++) {
            Deck<String> d = new Deck<>(List.of("a", "b", "c", "d", "propio"), new Random(seed)).early("propio", 2);
            List<String> out = java.util.stream.Stream.generate(() -> d.next(x -> true).orElseThrow()).limit(5).toList();
            places.add(out.indexOf("propio"));
            assertEquals(5, new HashSet<>(out).size());
        }
        assertEquals(Set.of(0, 1), places);
        Deck<String> late = new Deck<>(List.of("a", "b", "c", "propio"), new Random(5)).early("propio", 2);
        assertNotEquals("propio", late.next(x -> !x.equals("propio")).orElseThrow());
        assertNotEquals("propio", late.next(x -> !x.equals("propio")).orElseThrow());
        assertEquals("propio", late.next(x -> true).orElseThrow());
    }

    @Test
    void theOnlyOneThatFitsMayRepeat() {
        Deck<String> d = new Deck<>(List.of("a", "b"), new Random(1));
        assertEquals("a", d.next("a"::equals).orElseThrow());
        assertEquals("a", d.next("a"::equals).orElseThrow(), "si solo cabe ese, antes eso que nada");
    }

    /** 1.19: el susto propio de un mapa, visto una vez, no vuelve en toda la partida. */
    @Test
    void aRetiredCardNeverComesBack() {
        Deck<String> d = new Deck<>(List.of("a", "b", "propio"), new Random(7)).early("propio", 1);
        assertEquals("propio", d.next(c -> true).orElseThrow());
        d.retire("propio");
        for (int i = 0; i < 40; i++) {
            assertNotEquals("propio", d.next(c -> true).orElseThrow());
        }
        Deck<String> waiting = new Deck<>(List.of("a", "propio"), new Random(3)).early("propio", 1);
        waiting.retire("propio");
        assertEquals("a", waiting.next(c -> true).orElseThrow(), "tampoco si estaba por salir");
    }

    /** 1.19: se puede mirar cuál toca sin sacarla, para esperar a que quepa. */
    @Test
    void peekingDoesNotTakeIt() {
        Deck<String> d = new Deck<>(List.of("a", "b", "propio"), new Random(7)).early("propio", 1);
        assertEquals("propio", d.peek(c -> true).orElseThrow());
        assertEquals("propio", d.peek(c -> true).orElseThrow());
        assertNotEquals("propio", d.peek(c -> !c.equals("propio")).orElseThrow());
        assertEquals("propio", d.next(c -> true).orElseThrow(), "sigue la primera");
        assertNotEquals("propio", d.peek(c -> true).orElseThrow());
    }
}
