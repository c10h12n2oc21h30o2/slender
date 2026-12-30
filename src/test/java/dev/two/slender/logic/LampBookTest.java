package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** 1.19: qué lámparas se apagan, en qué orden y cuándo vuelven. */
class LampBookTest {
    /** Una lámpara cada dos bloques, en fila: la i está en x = 2i. */
    private static LampBook row(int n) {
        return new LampBook(IntStream.range(0, n).mapToObj(i -> new BlockPos(2 * i, 64, 0)).toList());
    }

    /** Pasos hasta que no cambia nada: las que han ido cambiando, en orden. */
    private static List<Integer> settle(LampBook b, long tick) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            List<Integer> now = b.step(tick);
            if (now.isEmpty()) {
                return out;
            }
            out.addAll(now);
        }
        throw new AssertionError("no acaba nunca");
    }

    @Test
    void theOnesAroundHimGoOutAndComeBackWhenHeLeaves() {
        LampBook b = row(30);
        b.shade(20.5, 64, 0.5, 6, 100);
        assertEquals(List.of(7, 8, 9, 10, 11, 12, 13), settle(b, 0).stream().sorted().toList());
        assertTrue(b.off(10) && !b.off(6));
        assertTrue(settle(b, 99).isEmpty(), "mientras ronda, siguen apagadas");
        b.shade(20.5, 64, 0.5, 6, 160);
        assertTrue(settle(b, 120).isEmpty(), "sigue ahí");
        assertEquals(7, settle(b, 160).size(), "se ha ido: vuelven");
        assertFalse(b.off(10));
    }

    /** De la más cercana a la más lejana, y no de golpe. */
    @Test
    void theyFallOneAfterAnother() {
        LampBook b = row(40);
        b.shade(0.5, 64, 0.5, 60, 1000);
        List<Integer> first = b.step(0);
        assertTrue(first.size() < 10 && !first.isEmpty(), "" + first);
        List<Integer> all = new ArrayList<>(first);
        all.addAll(settle(b, 0));
        assertEquals(IntStream.rangeClosed(0, 30).boxed().toList(), all);
    }

    @Test
    void whereYouAlreadySearchedStaysDark() {
        LampBook b = row(30);
        b.spend(20.5, 64, 0.5, 4);
        assertEquals(5, settle(b, 0).size());
        assertTrue(settle(b, 1_000_000).isEmpty());
        b.shade(20.5, 64, 0.5, 10, 2_000_000);
        settle(b, 1_000_000);
        settle(b, 2_000_000);
        assertEquals(List.of(8, 9, 10, 11, 12), IntStream.range(0, 30).filter(b::off).boxed().toList(), "al irse él, esas no vuelven");
    }

    /** Las de otra planta, no: nadie entendería por qué se apagan. */
    @Test
    void otherFloorsStayLit() {
        LampBook b = new LampBook(List.of(new BlockPos(0, 64, 0), new BlockPos(0, 71, 0), new BlockPos(0, 55, 0), new BlockPos(0, 80, 0)));
        b.shade(0.5, 64, 0.5, 14, 100);
        b.spend(0.5, 64, 0.5, 14);
        settle(b, 0);
        assertTrue(b.off(0) && b.off(1), "la del techo, sí");
        assertFalse(b.off(2) || b.off(3));
    }

    @Test
    void nothingChangesTwice() {
        LampBook b = row(5);
        b.shade(0.5, 64, 0.5, 60, 100);
        settle(b, 0);
        b.shade(0.5, 64, 0.5, 60, 100);
        assertTrue(b.step(50).isEmpty());
    }
}
