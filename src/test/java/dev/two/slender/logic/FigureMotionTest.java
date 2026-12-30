package dev.two.slender.logic;

import dev.two.slender.logic.FigureMotion.Step;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class FigureMotionTest {
    private record Moved(long tick, Step step) {
    }

    private static List<Moved> run(FigureMotion m, long from, long to, boolean seen) {
        List<Moved> out = new ArrayList<>();
        Random r = new Random(3);
        for (long t = from; t <= to; t += 2) {
            Optional<Step> s = m.step(seen, t, r);
            if (s.isPresent()) {
                out.add(new Moved(t, s.get()));
            }
        }
        return out;
    }

    /** Sin nadie mirando no se gasta ni un paquete. */
    @Test
    void doesNotMoveWhileNobodyLooks() {
        assertEquals(List.of(), run(new FigureMotion(), 0, 2000, false));
    }

    @Test
    void unfoldsWhenSeenAndKeepsSwaying() {
        List<Moved> moves = run(new FigureMotion(), 100, 400, true);
        assertEquals(100, moves.get(0).tick, "en cuanto lo ven");
        assertEquals(FigureMotion.UNFOLD, moves.get(0).step.ticks());
        assertTrue(moves.get(0).step.pose().open() >= 0.95);
        for (int i = 1; i < moves.size(); i++) {
            Moved before = moves.get(i - 1);
            assertEquals(before.tick + before.step.ticks(), moves.get(i).tick, 1, "una postura empieza donde acaba la otra");
            assertNotEquals(before.step.pose().wave(), moves.get(i).step.pose().wave(), "se mecen");
        }
        assertTrue(moves.size() >= 20);
        double low = moves.stream().mapToDouble(m -> m.step.pose().tilt()).min().orElseThrow();
        double high = moves.stream().mapToDouble(m -> m.step.pose().tilt()).max().orElseThrow();
        assertTrue(high - low > 25, "ladea la cabeza de un lado a otro: " + low + " a " + high);
    }

    /** Un parpadeo no lo recoge; si dejan de mirarlo un rato, sí, una vez y se queda quieto. */
    @Test
    void foldsAfterAWhileUnseen() {
        FigureMotion m = new FigureMotion();
        run(m, 0, 100, true);
        List<Moved> after = run(m, 102, 1000, false);
        Moved last = after.get(after.size() - 1);
        assertTrue(last.step.pose().open() < 0.2, "recogido");
        assertTrue(last.tick >= 100 + FigureMotion.FOLD_AFTER, "no al primer parpadeo: " + last.tick);
        assertTrue(last.tick < 100 + FigureMotion.FOLD_AFTER + 40);
        assertEquals(1, after.stream().filter(x -> x.step.pose().open() < 0.2).count(), "una sola vez");
    }

    /** Al aparecer en otro sitio está recogido, y vuelve a abrirse si lo miran. */
    @Test
    void startsOverAfterAJump() {
        FigureMotion m = new FigureMotion();
        run(m, 0, 100, true);
        assertTrue(m.jumped().open() < 0.2);
        List<Moved> again = run(m, 102, 110, true);
        assertEquals(102, again.get(0).tick);
        assertEquals(FigureMotion.UNFOLD, again.get(0).step.ticks());
    }

    /** Persiguiendo lleva las manos por delante. */
    @Test
    void reachesWhileChasing() {
        FigureMotion m = new FigureMotion();
        run(m, 0, 60, true);
        m.reach(1);
        List<Moved> chase = run(m, 62, 120, true);
        assertEquals(62, chase.get(0).tick, "cambia ya, sin esperar al siguiente vaivén");
        assertEquals(1, chase.get(0).step.pose().reach(), 1e-9);
        m.reach(0);
        assertEquals(0, run(m, 122, 130, true).get(0).step.pose().reach(), 1e-9);
    }

    /** Bajo un techo bajo se agacha aunque nadie lo mire: si no, la cabeza queda dentro del techo. */
    @Test
    void stoopsAtOnce() {
        FigureMotion m = new FigureMotion();
        m.stoop(1);
        List<Moved> moves = run(m, 0, 40, false);
        assertEquals(1, moves.size());
        assertEquals(1, moves.get(0).step.pose().stoop(), 1e-9);
        assertEquals(1, m.jumped().stoop(), 1e-9, "también al salir de un salto");
        m.stoop(0.97);
        assertEquals(List.of(), run(m, 42, 80, false), "por un dedo no se mueve");
    }
}
