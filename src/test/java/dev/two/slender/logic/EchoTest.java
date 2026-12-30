package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Echo.Kind;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.19: «el eco devuelve pasos que no son míos». */
class EchoTest {
    private static final double WALK = 0.43;   // bloques en dos ticks

    private record Heard(long tick, Echo.Event what) {
    }

    /** Anda esos ticks y luego se queda quieto hasta que acaba. */
    private static List<Heard> play(Echo e, int walking) {
        List<Heard> out = new ArrayList<>();
        for (long t = 0; t < 2000; t += 2) {
            Echo.Event now = e.step(t, t < walking ? WALK : 0);
            if (now.kind() != Kind.NONE) {
                out.add(new Heard(t, now));
            }
            if (now.kind() == Kind.END) {
                return out;
            }
        }
        throw new AssertionError("no acaba");
    }

    @Test
    void itRepeatsYourStepsAndKeepsWalkingWhenYouStop() {
        Echo e = new Echo();
        List<Heard> all = play(e, 100);
        List<Heard> after = all.stream().filter(h -> h.tick > 108 && h.what.kind() == Kind.STEP).toList();
        assertTrue(all.size() - after.size() >= 6, "mientras anda, uno por paso: " + all);
        assertEquals(5, after.size(), "y cinco más que no son suyos");
        for (int i = 1; i < after.size(); i++) {
            assertTrue(after.get(i).what.back() < after.get(i - 1).what.back(), "cada vez más cerca");
        }
        assertTrue(after.getLast().what.back() < 1.5, "hasta la nuca");
        assertEquals(List.of(Kind.BREATH, Kind.END), all.subList(all.size() - 2, all.size()).stream().map(h -> h.what.kind()).toList());
        assertTrue(e.noticed());
    }

    /** El primero que oye solo tiene que ser el siguiente: si se para demasiado pronto, no ha habido eco. */
    @Test
    void stoppingAtOnceWaitsForYouToWalk() {
        Echo e = new Echo();
        for (long t = 0; t < 100; t += 2) {
            assertEquals(Kind.NONE, e.step(t, 0).kind());
        }
        assertFalse(e.noticed());
        int heard = 0;
        for (long t = 100; t < 200; t += 2) {
            heard += e.step(t, WALK).kind() == Kind.STEP ? 1 : 0;
        }
        assertTrue(heard >= 4);
    }

    @Test
    void itEndsEvenIfYouNeverStopOrNeverWalk() {
        Echo walker = new Echo();
        play(walker, 2000);
        assertTrue(walker.noticed(), "si no se para nunca, le alcanza andando");
        Echo statue = new Echo();
        play(statue, 0);
        assertFalse(statue.noticed());
    }
}
