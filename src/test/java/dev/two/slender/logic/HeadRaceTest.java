package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.HeadRace.Kind;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleUnaryOperator;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** 1.21: treinta segundos para volver a por tu cabeza, que te llama. */
class HeadRaceTest {
    private static final String COME = "susurro.2";
    private static final String HERE = "susurro.5";
    private static final String CLOSER = "susurro.9";
    private static final String SOON = "susurro.14";

    private record Heard(double at, Kind kind, String line) {
    }

    private static List<Heard> race(DoubleUnaryOperator walk) {
        return race(walk, 0);
    }

    /** Todo lo que pasa si en cada momento queda eso por andar y nunca llega; hasta spoken, le está hablando otro. */
    private static List<Heard> race(DoubleUnaryOperator walk, double spoken) {
        HeadRace race = new HeadRace(30, 100);
        List<Heard> out = new ArrayList<>();
        for (int i = 0; i <= 400; i++) {
            double t = i / 10.0;
            HeadRace.Event e = race.step(100 + t, 20, walk.applyAsDouble(t), t < spoken);
            if (e.kind() != Kind.NOTHING) {
                out.add(new Heard(t, e.kind(), e.line()));
            }
        }
        return out;
    }

    private static List<Heard> calls(DoubleUnaryOperator walk) {
        return race(walk).stream().filter(h -> h.kind == Kind.CALL).toList();
    }

    @Test
    void itCallsAtOnceAndKeepsCalling() {
        List<Heard> calls = calls(t -> 25);
        assertEquals(0, calls.getFirst().at, "nada más despertar");
        for (int i = 1; i < calls.size(); i++) {
            double gap = calls.get(i).at - calls.get(i - 1).at;
            assertTrue(gap >= 3 && gap <= 6, "cada pocos segundos: " + calls);
        }
        assertTrue(30 - calls.getLast().at <= 6);
        List<String> far = calls.stream().filter(h -> h.at < 20).map(Heard::line).toList();
        assertEquals(Set.of(COME, HERE), Set.copyOf(far));
        for (int i = 1; i < far.size(); i++) {
            assertNotEquals(far.get(i - 1), far.get(i), "no repite la misma: " + far);
        }
    }

    /** Al despertar aún se oye «Dame tu cara»: la cabeza no lo corta. */
    @Test
    void itWaitsForWhoeverIsSpeaking() {
        List<Heard> all = race(t -> 25, 1.4);
        assertEquals(new Heard(1.4, Kind.CALL, HERE), all.getFirst(), "en cuanto se calla");
        assertEquals(30, all.getLast().at, 1e-9, "el tiempo corre igual");
        HeadRace race = new HeadRace(30, 0);
        assertEquals(Kind.FOUND, race.step(1, 1, 1, true).kind(), "y recogerla no espera a nadie");
    }

    @Test
    void whenYouAreCloseItSaysCloser() {
        assertTrue(calls(t -> 25).stream().noneMatch(h -> h.line.equals(CLOSER)));
        List<Heard> calls = calls(t -> t < 6 ? 25 : 6);
        Heard first = calls.stream().filter(h -> h.line.equals(CLOSER)).findFirst().orElseThrow();
        assertTrue(first.at >= 6 && first.at <= 12, "en cuanto se acerca: " + calls);
    }

    @Test
    void itWarnsOnceWhenTimeIsRunningOut() {
        List<Heard> soon = calls(t -> 25).stream().filter(h -> h.line.equals(SOON)).toList();
        assertEquals(1, soon.size());
        assertTrue(soon.getFirst().at >= 20 && soon.getFirst().at <= 25, "" + soon);
    }

    @Test
    void walkingOverItEndsTheRace() {
        HeadRace race = new HeadRace(30, 0);
        race.step(0, 20, 25, false);
        assertNotEquals(Kind.FOUND, race.step(9.9, HeadRace.TOUCH + 0.1, 2, false).kind());
        assertEquals(Kind.FOUND, race.step(10, HeadRace.TOUCH, 1, false).kind());
        assertEquals(Kind.NOTHING, race.step(31, 20, 25, false).kind(), "ya está: no se pierde después");
    }

    @Test
    void afterThirtySecondsHeTakesIt() {
        List<Heard> lost = race(t -> 25).stream().filter(h -> h.kind == Kind.LOST).toList();
        assertEquals(1, lost.size());
        assertEquals(30, lost.getFirst().at, 1e-9);
        HeadRace race = new HeadRace(30, 0);
        assertEquals(Kind.FOUND, race.step(30, 1, 1, false).kind(), "si la toca a la vez que se acaba, es suya");
    }

    @Test
    void theSecondsLeft() {
        HeadRace race = new HeadRace(30, 100);
        assertEquals(30, race.left(100));
        assertEquals(30, race.left(100.5));
        assertEquals(1, race.left(129.2));
        assertEquals(0, race.left(131));
    }

    /** El corazón marca lo que falta: cada vez más deprisa. */
    @Test
    void theHeartRaces() {
        HeadRace race = new HeadRace(30, 100);
        int[] beats = new int[6];
        for (int t = 0; t < 300; t++) {
            beats[t / 50] += race.beat(100 + t * 0.1) ? 1 : 0;
        }
        assertTrue(beats[0] >= 4 && beats[0] <= 6, "al empezar, como al andar: " + beats[0]);
        assertTrue(beats[5] >= 1.6 * beats[0], "al final, desbocado: " + Arrays.toString(beats));
        for (int i = 1; i < 6; i++) {
            assertTrue(beats[i] >= beats[i - 1], Arrays.toString(beats));
        }
    }

    /** Los bordes rojos van a más, y con cada latido dan un golpe. */
    @Test
    void theEdgesBeatWithTheHeart() {
        HeadRace race = new HeadRace(30, 100);
        double first = -1;
        double last = -1;
        double before = 0;
        for (int t = 0; t < 300; t++) {
            double now = 100 + t * 0.1;
            boolean beat = race.beat(now);
            double edges = race.edges(now);
            assertTrue(edges > 0 && edges <= 1, "" + edges);
            if (beat && t > 0) {
                assertTrue(edges > before + 0.1, "en el latido se nota: " + before + " -> " + edges);
            }
            first = first < 0 ? edges : first;
            last = beat ? edges : last;
            before = edges;
        }
        assertTrue(last > first + 0.3, first + " -> " + last);
    }
}
