package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Pista de la página perdida (1.12): tras 2 min sin páginas, la más cercana susurra cada 12–20 s, a 18 bloques. */
class PageWhisperTest {
    /** Ticks en los que susurra entre from y to (Game avanza de 2 en 2). */
    private static List<Long> run(PageWhisper w, long from, long to, Random r) {
        List<Long> out = new ArrayList<>();
        for (long t = from; t <= to; t += 2) {
            if (w.due(t, r)) {
                out.add(t);
            }
        }
        return out;
    }

    @Test
    void silentForTwoMinutesThenWhispers() {
        PageWhisper w = new PageWhisper(120, 1000);
        Random r = new Random(1);
        assertTrue(run(w, 1000, 1000 + 2398, r).isEmpty(), "nada antes de 2 min");
        assertTrue(w.due(1000 + 2400, r), "a los 2 min, el primero");
    }

    @Test
    void thenEveryTwelveToTwentySecondsAtRandom() {
        PageWhisper w = new PageWhisper(120, 0);
        List<Long> at = run(w, 0, 2400 + 20 * 60 * 10, new Random(7));
        assertTrue(at.size() >= 25, "unos 37 en 10 min: " + at.size());
        HashSet<Long> gaps = new HashSet<>();
        for (int i = 1; i < at.size(); i++) {
            long g = at.get(i) - at.get(i - 1);
            assertTrue(g >= 240 && g <= 402, "hueco de " + g / 20.0 + " s");
            gaps.add(g);
        }
        assertTrue(gaps.size() > 3, "al azar, no siempre igual");
    }

    @Test
    void aPageFoundSilencesItAgain() {
        PageWhisper w = new PageWhisper(120, 0);
        Random r = new Random(3);
        assertTrue(w.due(2400, r));
        w.pageFound(2500);
        assertTrue(run(w, 2502, 2500 + 2398, r).isEmpty(), "otros 2 min de silencio");
        assertTrue(w.due(2500 + 2400, r));
    }

    @Test
    void zeroTurnsItOff() {
        PageWhisper w = new PageWhisper(0, 0);
        assertTrue(run(w, 0, 20 * 60 * 30, new Random(1)).isEmpty());
        assertFalse(new PageWhisper(-5, 0).due(100000, new Random(1)));
    }

    @Test
    void nearestPageToAnyPlayer() {
        List<double[]> pages = List.of(new double[]{0, 0, 0}, new double[]{50, 0, 0}, new double[]{10, 0, 10});
        List<double[]> players = List.of(new double[]{45, 0, 0}, new double[]{100, 0, 0});
        assertEquals(1, PageWhisper.nearest(pages, players));
        assertEquals(-1, PageWhisper.nearest(List.of(), players));
        assertEquals(-1, PageWhisper.nearest(pages, List.of()));
    }

    @Test
    void heardOnlyWithinEighteenBlocks() {
        // el sonido llega a 16 bloques por unidad de volumen
        assertEquals(18.0, PageWhisper.VOLUME * 16, 1e-6);
        assertEquals(18.0, PageWhisper.RANGE, 1e-9);
    }
}
