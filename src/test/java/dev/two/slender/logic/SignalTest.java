package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;
import java.util.function.IntToDoubleFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** 1.20: la estática propia, fotograma a fotograma. */
class SignalTest {
    private static final Path IMAGES = Path.of("packs/java/assets/slender/textures/nieve");
    /** Un susto cada 5 segundos: lo ve durante 14 ticks y se corta. */
    private static final int SCARE = 100;
    private static final int SEEN = 14;
    private static final int CUT = 20;

    /** Lo que se ve cada 2 ticks durante esos segundos, con la estática que diga level (por tick) y, si acaso, sustos. */
    private static List<String> film(long seed, int seconds, IntToDoubleFunction level, boolean scares) {
        Signal s = new Signal();
        Random r = new Random(seed);
        List<String> out = new ArrayList<>();
        for (int t = 0; t < seconds * 20; t += 2) {
            int at = t % SCARE;
            out.add(s.next(level.applyAsDouble(t), scares && at < SEEN + 2, scares && at >= SEEN && at < CUT, t, r));
        }
        return out;
    }

    private static double share(List<String> film, Predicate<String> what) {
        return film.stream().filter(what).count() / (double) film.size();
    }

    private static boolean covers(String frame) {
        return Signal.strength(frame) >= 3;
    }

    @Test
    void everyFrameIsInThePackAndTheOtherWayRound() throws IOException {
        try (Stream<Path> files = Files.list(IMAGES)) {
            assertEquals(new TreeSet<>(files.map(p -> p.getFileName().toString().replace(".png", "")).toList()), new TreeSet<>(Signal.frames()));
        }
    }

    /** Cambian diez veces por segundo: si no dieran la misma luz, sería un estroboscopio. */
    @Test
    void theFramesOfAStrengthGiveTheSameLight() throws IOException {
        double[] least = {0, 255, 255, 255, 255};
        double[] most = new double[5];
        for (String f : Signal.frames()) {
            int k = Signal.strength(f);
            double light = light(ImageIO.read(IMAGES.resolve(f + ".png").toFile()));
            least[k] = Math.min(least[k], light);
            most[k] = Math.max(most[k], light);
        }
        for (int k = 1; k <= 4; k++) {
            assertTrue(most[k] - least[k] < 0.5, "fuerza " + k + ": de " + least[k] + " a " + most[k]);
            assertTrue(least[k] > 2 * most[k - 1], "la " + k + " no se distingue de la anterior");
        }
    }

    private static double light(BufferedImage i) {
        double sum = 0;
        for (int y = 0; y < i.getHeight(); y++) {
            for (int x = 0; x < i.getWidth(); x++) {
                int c = i.getRGB(x, y);
                sum += (0.299 * (c >> 16 & 255) + 0.587 * (c >> 8 & 255) + 0.114 * (c & 255)) * (c >>> 24) / 255;
            }
        }
        return sum / i.getWidth() / i.getHeight();
    }

    @Test
    void nothingBelowTwentyPercent() {
        assertEquals(1, share(film(1, 60, t -> 19.9, false), String::isEmpty));
    }

    @Test
    void growsWithTheStatic() {
        List<String> at30 = film(2, 120, t -> 30, false);
        List<String> at55 = film(2, 120, t -> 55, false);
        List<String> at75 = film(2, 120, t -> 75, false);
        List<String> at95 = film(2, 120, t -> 95, false);
        assertEquals(1, share(at30, f -> Signal.strength(f) == 1), "al empezar, solo los bordes");
        assertEquals(1, share(at55, f -> Signal.strength(f) >= 2));
        double some = share(at55, SignalTest::covers);
        double more = share(at75, SignalTest::covers);
        assertTrue(some > 0.08 && some < 0.4, "ráfagas: " + some);
        assertTrue(more > some + 0.1 && more < 0.8, "más seguidas: " + more);
        assertEquals(0, share(at75, f -> Signal.strength(f) == 4));
        assertTrue(share(at95, f -> Signal.strength(f) == 4) > 0.7, "a punto de morir, casi todo el rato");
        assertTrue(share(at95, SignalTest::covers) > 0.95);
    }

    /** Más de tres destellos por segundo pueden dar un ataque a quien tiene epilepsia fotosensible. */
    @Test
    void neverFlashesFast() {
        List<IntToDoubleFunction> levels = List.of(t -> 50, t -> 72, t -> 90, t -> 100, t -> (t * 7) % 101, t -> t / 2 % 2 == 0 ? 100 : 0,
                t -> 50 + 50 * Math.sin(t / 9.0));
        for (int i = 0; i < levels.size(); i++) {
            for (long seed = 0; seed < 20; seed++) {
                List<String> film = film(seed, 60, levels.get(i), true);
                long last = -100;
                for (int f = 1; f < film.size(); f++) {
                    int now = Signal.strength(film.get(f));
                    int before = Signal.strength(film.get(f - 1));
                    if (now != before && Math.max(now, before) >= 3) {
                        assertTrue(f * 2L - last >= Snow.CALM, "cambio a los " + (f * 2L - last) + " ticks, nivel " + i);
                        last = f * 2L;
                    }
                }
            }
        }
    }

    @Test
    void theNoiseNeverStandsStill() {
        List<String> film = film(3, 60, t -> 90, false);
        for (int f = 1; f < film.size(); f++) {
            assertNotEquals(film.get(f - 1), film.get(f), "parado en el tick " + f * 2);
        }
    }

    /** La figura dentro del ruido: de vez en cuando y sin que dé tiempo a mirarla. */
    @Test
    void someoneIsInTheNoise() {
        for (long seed = 0; seed < 10; seed++) {
            List<String> film = film(seed, 60, t -> 90, false);
            int times = 0;
            int long_ = 0;
            for (String f : film) {
                long_ = f.contains("silueta") ? long_ + 1 : 0;
                times += long_ == 1 ? 1 : 0;
                assertTrue(long_ <= 2, "más de 4 ticks");
            }
            assertTrue(times >= 8 && times <= 45, times + " veces en un minuto");
        }
        assertEquals(0, share(film(1, 60, t -> 40, false), f -> f.contains("silueta")), "con poca, no");
    }

    /** Al ver a uno falso, los bordes, que no lo tapen; cuando desaparece, la imagen salta. */
    @Test
    void cutsTheSignalWhenTheScareIsOver() {
        List<String> film = film(4, 4, t -> 0, true);
        for (int t = 0; t < SEEN; t += 2) {
            assertEquals(1, Signal.strength(film.get(t / 2)), "tick " + t);
        }
        assertTrue(film.get(SEEN / 2).startsWith("salto"), film.get(SEEN / 2));
        for (int t = CUT + Snow.CALM; t < SCARE - 20; t += 2) {
            assertEquals("", film.get(t / 2), "sigue en el tick " + t);
        }
    }

    @Test
    void clearsWhenItDrops() {
        List<String> film = film(5, 10, t -> t < 100 ? 100 : 0, false);
        for (int f = (100 + Snow.CALM + 2) / 2; f < film.size(); f++) {
            assertEquals("", film.get(f), "sigue nevando en el tick " + f * 2);
        }
    }

    /** Lo último que se ve al morir es su cara, llenando la tele. */
    @Test
    void theDeathEndsWithTheFace() {
        assertEquals("", Signal.dying(DeathShot.HIT), "que se vea cómo llega");
        assertEquals("", Signal.dying(Signal.DYING - 1));
        assertEquals(2, Signal.strength(Signal.dying(Signal.DYING)), "empieza por lo flojo");
        for (int t = DeathShot.BLACK - Snow.CALM; t < DeathShot.BLACK; t++) {
            assertTrue(Signal.dying(t).startsWith("cara"), t + " " + Signal.dying(t));
        }
        assertEquals("", Signal.dying(DeathShot.BLACK), "el negro es negro");
        long last = -100;
        for (int t = 1; t < DeathShot.BLACK; t++) {
            int now = Signal.strength(Signal.dying(t));
            int before = Signal.strength(Signal.dying(t - 1));
            assertTrue(now >= before, "va a más");
            if (now != before && now >= 3) {
                assertTrue(t - last >= Snow.CALM, "cambio a los " + (t - last));
                last = t;
            }
        }
    }
}
