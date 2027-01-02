package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.RollCall.Kind;
import dev.two.slender.logic.RollCall.Line;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** «Pasan lista»: a quién nombran, en qué orden y cuándo. */
class RollCallTest {
    private static List<String> said(List<Line> lines) {
        return lines.stream().map(l -> l.kind() == Kind.NAME ? l.name() : l.kind().toString()).toList();
    }

    /** A solas: tu nombre, alguien contesta por ti, y el último. */
    @Test
    void alone() {
        assertEquals(List.of("Ana", "ANSWER", "LAST"), said(RollCall.lines("Ana", List.of("Ana"), new Random(1))));
    }

    /** Los demás, antes; nunca dos veces el mismo ni más de tres, que no se haga largo. */
    @Test
    void withOthers() {
        for (int seed = 0; seed < 40; seed++) {
            List<String> out = said(RollCall.lines("Ana", List.of("Leo", "Ana", "Uxía", "Brais", "Iria", "Xoel", "Noa", "Antía"), new Random(seed)));
            assertEquals(List.of("Ana", "ANSWER", "LAST"), out.subList(out.size() - 3, out.size()));
            assertEquals(6, out.size());
            assertEquals(6, List.copyOf(new java.util.HashSet<>(out)).size(), out + "");
        }
        assertEquals(List.of("Leo", "Ana", "ANSWER", "LAST"), said(RollCall.lines("Ana", List.of("Ana", "Leo"), new Random(3))));
    }

    /** Con tiempo de leerlos, y sin pasar de diez segundos. */
    @Test
    void oneByOne() {
        List<Line> l = RollCall.lines("Ana", List.of("Leo", "Ana", "Uxía", "Brais"), new Random(1));
        List<Long> gaps = new ArrayList<>();
        for (int i = 1; i < l.size(); i++) {
            gaps.add(l.get(i).at() - l.get(i - 1).at());
        }
        assertTrue(gaps.stream().allMatch(g -> g >= 20 && g <= 50), gaps + "");
        assertTrue(l.getLast().at() <= 200, l.getLast().at() + "");
        assertTrue(l.stream().allMatch(x -> x.at() % 2 == 0), "se mira cada dos ticks");
    }
}
