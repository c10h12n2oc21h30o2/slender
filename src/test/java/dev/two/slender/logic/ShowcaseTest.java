package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ShowcaseTest {
    private static List<String> film() {
        return IntStream.range(0, Showcase.END).filter(t -> t % 2 == 0).mapToObj(Showcase::frame).toList();
    }

    /** Lo que se quiere mirar: recogido, abierto, con las manos por delante y agachado, cada cosa un segundo y medio al menos. */
    @Test
    void everyPostureHasTimeToBeSeen() {
        List<Integer> when = new ArrayList<>(List.of(0));
        List<String> what = new ArrayList<>(List.of("recogido"));
        for (int t = 0; t < Showcase.GONE; t++) {
            Showcase.pose(t).ifPresent(s -> {
                String now = s.pose().stoop() > 0.5 ? "agachado" : s.pose().reach() > 0.5 ? "manos" : s.pose().open() > 0.5 ? "abierto" : "recogido";
                what.add(now);
            });
            if (what.size() > when.size()) {
                when.add(t);
            }
        }
        for (String posture : List.of("recogido", "abierto", "manos", "agachado")) {
            int from = when.get(what.indexOf(posture));
            int last = what.lastIndexOf(posture);
            int to = last + 1 < when.size() ? when.get(last + 1) : Showcase.GONE;
            assertTrue(to - from >= 30, posture + " dura " + (to - from) + " ticks");
        }
    }

    /** Viene andando, y vuelve de un salto: en el móvil son dos cosas distintas. */
    @Test
    void walksUpAndJumpsBack() {
        double last = Showcase.distance(0);
        double nearest = last;
        int jumps = 0;
        for (int t = 1; t < Showcase.GONE; t++) {
            double now = Showcase.distance(t);
            if (now > last) {
                jumps++;
                assertTrue(now - last > 4, "esto no es un salto: " + (now - last));
            } else {
                assertTrue(last - now < 0.3, "corre demasiado: " + (last - now));
            }
            nearest = Math.min(nearest, now);
            last = now;
        }
        assertEquals(1, jumps);
        assertTrue(nearest > 1 && nearest < 2, "se queda a " + nearest);
    }

    @Test
    void showsTheStaticAtEveryStrengthAndClears() {
        Set<Integer> seen = film().stream().map(Signal::strength).collect(Collectors.toSet());
        assertEquals(Set.of(0, 2, 3, 4), seen);
        assertTrue(film().stream().anyMatch(f -> f.startsWith("cara")));
        assertEquals("", Showcase.frame(Showcase.GONE - 2), "mientras se mira la figura, nada");
        assertEquals("", Showcase.frame(Showcase.END - 1));
        assertTrue(Signal.frames().containsAll(film().stream().filter(f -> !f.isEmpty()).toList()));
    }

    @Test
    void neverFlashesFast() {
        List<String> film = film();
        int last = -100;
        for (int f = 1; f < film.size(); f++) {
            if (Signal.strength(film.get(f)) != Signal.strength(film.get(f - 1))) {
                assertTrue(f * 2 - last >= Snow.CALM, "cambio a los " + (f * 2 - last) + " ticks");
                last = f * 2;
            }
        }
    }
}
