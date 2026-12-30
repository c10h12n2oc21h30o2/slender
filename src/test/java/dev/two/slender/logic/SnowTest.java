package dev.two.slender.logic;

import dev.two.slender.logic.Snow.Layer;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.IntToDoubleFunction;
import static org.junit.jupiter.api.Assertions.*;

class SnowTest {
    /** Un susto cada 5 segundos: lo ve durante 14 ticks y se corta. */
    private static final int SCARE = 100;
    private static final int SEEN = 14;
    private static final int CUT = 20;

    /** Lo que se ve cada 2 ticks durante esos segundos, con la estática que diga level (por tick) y, si acaso, sustos. */
    private static List<Set<Layer>> film(long seed, int seconds, IntToDoubleFunction level, boolean scares) {
        Snow s = new Snow();
        Random r = new Random(seed);
        List<Set<Layer>> out = new ArrayList<>();
        for (int t = 0; t < seconds * 20; t += 2) {
            int at = t % SCARE;
            out.add(EnumSet.copyOf(union(s.next(level.applyAsDouble(t), scares && at < SEEN + 2, scares && at >= SEEN && at < CUT, t, r))));
        }
        return out;
    }

    private static Set<Layer> union(Set<Layer> s) {
        return s.isEmpty() ? EnumSet.noneOf(Layer.class) : s;
    }

    private static Set<Layer> bright(Set<Layer> s) {
        EnumSet<Layer> out = EnumSet.noneOf(Layer.class);
        s.stream().filter(Layer::bright).forEach(out::add);
        return out;
    }

    private static double share(List<Set<Layer>> film, java.util.function.Predicate<Set<Layer>> what) {
        return film.stream().filter(what).count() / (double) film.size();
    }

    @Test
    void nothingBelowTwentyPercent() {
        for (Set<Layer> f : film(1, 60, t -> 19.9, false)) {
            assertEquals(Set.of(), f);
        }
    }

    @Test
    void growsWithTheStatic() {
        double at30 = share(film(2, 120, t -> 30, false), f -> !bright(f).isEmpty());
        double at55 = share(film(2, 120, t -> 55, false), f -> !bright(f).isEmpty());
        double at75 = share(film(2, 120, t -> 75, false), f -> !bright(f).isEmpty());
        double at95 = share(film(2, 120, t -> 95, false), f -> !bright(f).isEmpty());
        assertEquals(0, at30, 1e-9, "al empezar, solo motas");
        assertTrue(at55 > 0.08 && at55 < 0.4, "ráfagas: " + at55);
        assertTrue(at75 > at55 + 0.1 && at75 < 0.8, "más seguidas: " + at75);
        assertTrue(at95 > 0.95, "casi todo el rato: " + at95);
        assertTrue(share(film(2, 120, t -> 30, false), f -> f.contains(Layer.SPECKS)) > 0.3);
        assertTrue(share(film(2, 120, t -> 95, false), f -> bright(f).size() > 1) > 0.3, "a punto de morir, a capas");
    }

    /** Más de tres destellos por segundo pueden dar un ataque a quien tiene epilepsia fotosensible. */
    @Test
    void neverFlashesFast() {
        List<IntToDoubleFunction> levels = List.of(t -> 50, t -> 72, t -> 90, t -> 100, t -> (t * 7) % 101, t -> t / 2 % 2 == 0 ? 100 : 0,
                t -> 50 + 50 * Math.sin(t / 9.0));
        for (int i = 0; i < levels.size(); i++) {
            for (long seed = 0; seed < 20; seed++) {
                List<Set<Layer>> film = film(seed, 60, levels.get(i), true);
                long last = -100;
                for (int f = 1; f < film.size(); f++) {
                    if (!bright(film.get(f)).equals(bright(film.get(f - 1)))) {
                        assertTrue(f * 2L - last >= Snow.CALM, "cambio a los " + (f * 2L - last) + " ticks, nivel " + i);
                        last = f * 2L;
                    }
                }
            }
        }
        assertTrue(20.0 / Snow.CALM <= 3);
    }

    /** Al ver a uno falso, motas que no lo tapen; el golpe de nieve, cuando desaparece. */
    @Test
    void cutsTheSignalWhenTheScareIsOver() {
        List<Set<Layer>> film = film(4, 4, t -> 0, true);
        for (int t = 0; t < SEEN; t += 2) {
            assertEquals(Set.of(Layer.SPECKS), film.get(t / 2), "lo tapa en el tick " + t);
        }
        assertFalse(bright(film.get(SEEN / 2)).isEmpty(), "se va con un corte");
        int over = CUT + Snow.CALM;
        for (int t = over; t < SCARE - 20; t += 2) {
            assertEquals(Set.of(), film.get(t / 2), "sigue en el tick " + t);
        }
    }

    @Test
    void clearsWhenItDrops() {
        List<Set<Layer>> film = film(5, 10, t -> t < 100 ? 100 : 0, false);
        for (int f = (100 + Snow.CALM + 2) / 2; f < film.size(); f++) {
            assertEquals(Set.of(), film.get(f), "sigue nevando en el tick " + f * 2);
        }
    }

    @Test
    void fitsInTheFourArmourSlots() {
        assertTrue(Layer.values().length <= 4);
        for (Layer l : Layer.values()) {
            assertTrue(l.texture().matches("[a-z0-9_/]+"), l.texture());
        }
    }

    /** La muerte acaba sin señal: cada vez más capas hasta el negro. */
    @Test
    void theDeathLosesTheSignal() {
        assertEquals(Set.of(), Snow.dying(DeathShot.HIT));
        assertFalse(bright(Snow.dying(DeathShot.BLACK - 1)).isEmpty());
        assertEquals(Set.of(), Snow.dying(DeathShot.BLACK), "el negro es negro");
        long last = -100;
        for (int t = 1; t < DeathShot.BLACK; t++) {
            if (!bright(Snow.dying(t)).equals(bright(Snow.dying(t - 1)))) {
                assertTrue(t - last >= Snow.CALM, "cambio a los " + (t - last));
                last = t;
            }
        }
    }
}
