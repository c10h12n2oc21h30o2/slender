package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.FearPacer.Beat;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** 1.17: el miedo tiene ritmo: calma, señales cada vez más seguidas, silencio, susto y respiro. */
class FearPacerTest {
    /** Una noche entera viéndolos todos: cuándo hay susto y cuándo señal. */
    private static List<List<Double>> night(double frequency, double tension, double seconds, long seed) {
        FearPacer f = new FearPacer(frequency, new Random(seed), 0);
        List<Double> scares = new ArrayList<>();
        List<Double> cues = new ArrayList<>();
        for (double t = 0; t < seconds; t++) {
            switch (f.beat(t, tension)) {
                case SCARE -> {
                    f.launched(t);
                    scares.add(t);
                    f.seen(t, tension);
                }
                case CUE -> cues.add(t);
                default -> {
                }
            }
        }
        return List.of(scares, cues);
    }

    @Test
    void theFirstOneTakesAboutAMinute() {
        for (int seed = 0; seed < 50; seed++) {
            double first = night(1, 0, 200, seed).get(0).get(0);
            assertTrue(first >= 45 && first <= 76, "" + first);
        }
    }

    @Test
    void theyComeCloserAsThePagesGo() {
        int calm = 0;
        int tense = 0;
        for (int seed = 0; seed < 30; seed++) {
            calm += night(1, 0, 1800, seed).get(0).size();
            tense += night(1, 1, 1800, seed).get(0).size();
        }
        assertEquals(1800 / 125.0, calm / 30.0, 1.5, "cada dos minutos al principio");
        assertEquals(1800 / 70.0, tense / 30.0, 2.5, "cada minuto y diez al final");
    }

    @Test
    void afterAScareThereIsRestAndBeforeItSilence() {
        for (int seed = 0; seed < 30; seed++) {
            List<List<Double>> n = night(1, 0.5, 1800, seed);
            for (double s : n.get(0)) {
                assertTrue(n.get(1).stream().noneMatch(c -> c > s && c < s + 22), "22 s de respiro tras el susto");
                assertTrue(n.get(1).stream().noneMatch(c -> c < s && c > s - 5), "5 s de silencio antes");
            }
            assertTrue(n.get(1).size() >= 3 * n.get(0).size(), "varias señales por susto: " + n.get(1).size());
        }
    }

    @Test
    void theCuesGetCloserTogether() {
        double early = 0;
        double late = 0;
        for (int seed = 0; seed < 200; seed++) {
            FearPacer f = new FearPacer(1, new Random(seed), 0);
            f.seen(0, 0);
            List<Double> cues = new ArrayList<>();
            Beat b = Beat.REST;
            for (double t = 0; t < 400 && b != Beat.SCARE; t += 0.25) {
                b = f.beat(t, 0);
                if (b == Beat.CUE) {
                    cues.add(t);
                }
            }
            if (cues.size() >= 4) {
                early += cues.get(1) - cues.get(0);
                late += cues.get(cues.size() - 1) - cues.get(cues.size() - 2);
            }
        }
        assertTrue(late < early * 0.75, "al principio " + early + ", al final " + late);
    }

    @Test
    void whileOneIsShowingThereIsNothingElse() {
        FearPacer f = new FearPacer(1, new Random(1), 0);
        f.launched(80);
        assertEquals(Beat.HUSH, f.beat(200, 0));
        f.missed(200);
        assertEquals(Beat.REST, f.beat(201, 0));
        boolean soon = false;
        for (double t = 218; t <= 231; t++) {
            soon |= f.beat(t, 0) == Beat.SCARE;
        }
        assertTrue(soon, "si no lo vio, otro en medio minuto");
    }

    @Test
    void theMusicStopsBeforeTheScare() {
        FearPacer f = new FearPacer(1, new Random(1), 0);
        assertFalse(f.quiet(20));
        double scare = 0;
        while (f.beat(scare, 0) != Beat.SCARE) {
            scare += 0.5;
            assertTrue(scare < 100);
        }
        assertTrue(f.quiet(scare - 4));
        f.launched(scare);
        assertTrue(f.quiet(scare + 1));
        f.seen(scare + 2, 0);
        assertFalse(f.quiet(scare + 3));
        assertFalse(new FearPacer(0, new Random(1), 0).quiet(500));
    }

    @Test
    void ifItDoesNotFitItTriesAgainInAFewSeconds() {
        FearPacer f = new FearPacer(1, new Random(1), 0);
        f.retry(100);
        assertFalse(f.beat(103, 0) == Beat.SCARE);
        assertEquals(Beat.SCARE, f.beat(107.1, 0));
    }

    /** 1.19: el propio de cada mapa espera a que pase por donde quepa; con mirar cada pocos segundos se le escapaba. */
    @Test
    void waitingForAGoodSpotItLooksEverySecond() {
        FearPacer f = new FearPacer(1, new Random(1), 0);
        for (double t = 100; t < 120; t++) {
            f.lookOut(t);
            assertTrue(f.quiet(t + 0.5), "en silencio");
            assertEquals(Beat.SCARE, f.beat(t + 1, 0));
        }
    }

    /** 1.19: si se le pasó el turno, sale en cuanto haya sitio; pero ni nada más empezar ni pegado a otro. */
    @Test
    void aLateScareStillKeepsItsDistance() {
        FearPacer f = new FearPacer(1, new Random(1), 0);
        assertFalse(f.ripe(5), "nada más empezar, no");
        assertTrue(f.ripe(40));
        f.launched(40);
        assertFalse(f.ripe(41), "hay otro en marcha");
        f.seen(45, 0);
        assertFalse(f.ripe(74));
        assertTrue(f.ripe(81));
        f.real(100);
        assertFalse(f.ripe(125), "el de verdad cuenta");
        assertTrue(f.ripe(131));
        assertFalse(new FearPacer(0, new Random(1), 0).ripe(500), "sin sustos, ninguno");
    }

    @Test
    void theRealOneCountsAsAScare() {
        FearPacer f = new FearPacer(1, new Random(1), 0);
        f.real(74);
        for (double t = 74; t < 104; t++) {
            assertFalse(f.beat(t, 1) == Beat.SCARE, "no se pisan");
        }
    }

    @Test
    void aPageSometimesBringsHim() {
        for (int seed = 0; seed < 60; seed++) {
            FearPacer f = new FearPacer(1, new Random(seed), 0);
            List<Integer> when = new ArrayList<>();
            for (int page = 1; page <= 8; page++) {
                if (f.page(page * 100, page, 8)) {
                    when.add(page);
                    f.launched(page * 100);
                    f.seen(page * 100 + 5, page / 8.0);
                }
            }
            assertTrue(when.get(0) <= 2, "en la primera o en la segunda");
            assertFalse(when.contains(8), "en la última empieza la huida");
            for (int i = 1; i < when.size(); i++) {
                int gap = when.get(i) - when.get(i - 1);
                assertTrue(gap == 2 || gap == 3, "cada dos o tres: " + when);
            }
        }
    }

    @Test
    void notIfHeWasJustScared() {
        FearPacer f = new FearPacer(1, new Random(1), 0);
        f.seen(90, 0);
        assertFalse(f.page(100, 2, 8));
        assertTrue(f.page(130, 3, 8), "se guarda para la siguiente");
    }

    @Test
    void theAdminCanTurnItOffOrDouble() {
        assertEquals(List.of(List.of(), List.of()), night(0, 1, 3000, 1));
        assertFalse(new FearPacer(0, new Random(1), 0).page(100, 2, 8));
        assertTrue(night(2, 0, 1800, 1).get(0).size() > 1.5 * night(1, 0, 1800, 1).get(0).size());
    }
}
