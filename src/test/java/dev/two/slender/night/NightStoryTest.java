package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.hub.HubBuilder;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.builders.hogwarts.HogwartsMaps;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Las dos noches como dato. Lo de Hogwarts, número a número, está en {@link HogwartsNightTest}. */
class NightStoryTest {
    private static final NightStory I = NightStory.INSTITUTO;
    private final NightPlan plan = new NightPlan(NightSettings.defaults(), I);

    @Test
    void sections() {
        assertEquals(Set.copyOf(HogwartsMaps.IDS), Set.copyOf(NightStory.HOGWARTS.sections()), "el orden es el de la historia, no el del andén");
        assertEquals(List.of("ins_patio", "ins_b", "ins_a", "ins_c", "ins_arriba"), I.sections());
        assertEquals(5, I.phases());
        assertEquals("ins_patio", I.sectionOf(1));
        assertEquals("ins_arriba", I.sectionOf(5));
    }

    /** Del mapa a su noche: un mapa suelto no es de ninguna, y una sección, solo de una. */
    @Test
    void fromTheMap() {
        assertEquals(Optional.of(NightStory.HOGWARTS), NightStory.ofSection("hw_patio"));
        assertEquals(Optional.of(I), NightStory.ofSection("ins_patio"));
        assertEquals(Optional.empty(), NightStory.ofSection("instituto"));
        assertEquals(5, NightStory.phaseOf("hw_patio"));
        assertEquals(4, NightStory.phaseOf("ins_c"));
        assertEquals(0, NightStory.phaseOf("instituto"));
        Set<String> all = new HashSet<>();
        NightStory.ALL.forEach(s -> s.sections().forEach(m -> assertTrue(all.add(m), m)));
    }

    /** La puerta de un mapa suelto ofrece la noche que pasa en él; la de Hogwarts tiene su propio andén. */
    @Test
    void nightOfALooseMap() {
        assertEquals(Optional.of(I), NightStory.ofMap("instituto"));
        for (String m : List.of("bosque", "hw_patio", "ins_b", "hogwarts")) {
            assertEquals(Optional.empty(), NightStory.ofMap(m), m);
        }
    }

    @Test
    void fromItsName() {
        assertEquals(Optional.of(NightStory.HOGWARTS), NightStory.byId("hogwarts"));
        assertEquals(Optional.of(I), NightStory.byId("instituto"));
        assertEquals(Optional.empty(), NightStory.byId("bosque"));
    }

    /** Páginas de cada fase con 1, 2–3, 4–5 y 6 o más jugadores: 21, 28, 35 y 44 en toda la noche. */
    @Test
    void pages() {
        int[][] want = {{2, 4, 4, 5, 6}, {3, 5, 5, 7, 8}, {4, 6, 6, 9, 10}, {5, 8, 8, 11, 12}};
        int[] players = {1, 2, 4, 6};
        int[] total = {21, 28, 35, 44};
        for (int row = 0; row < want.length; row++) {
            int sum = 0;
            for (int t = 1; t <= 5; t++) {
                assertEquals(want[row][t - 1], this.plan.pages(t, players[row], 14), "n=" + players[row] + " fase " + t);
                sum += want[row][t - 1];
            }
            assertEquals(total[row], sum);
        }
    }

    /** Con 2 o 3 jugadores los relojes suman 62 minutos; en Hogwarts, 86. */
    @Test
    void clocks() {
        NightPlan hogwarts = new NightPlan(NightSettings.defaults(), NightStory.HOGWARTS);
        assertEquals(62, minutes(this.plan, 5));
        assertEquals(86, minutes(hogwarts, 7));
    }

    private static int minutes(NightPlan p, int phases) {
        int s = 0;
        for (int t = 1; t <= phases; t++) {
            s += p.timeSeconds(t, p.pages(t, 2, 14));
        }
        return s / 60;
    }

    /** Cada fase juega al nivel que le toca: lo que estrena y lo fuerte que es. */
    @Test
    void levels() {
        assertEquals(EnumSet.noneOf(Ability.class), this.plan.abilities(1));
        assertEquals(EnumSet.of(Ability.LIGHTS, Ability.SPRINT), this.plan.abilities(2));
        assertEquals(EnumSet.of(Ability.LIGHTS, Ability.SPRINT, Ability.HEADS), this.plan.abilities(3));
        assertEquals(EnumSet.complementOf(EnumSet.of(Ability.CHASE)), this.plan.abilities(4));
        assertEquals(EnumSet.allOf(Ability.class), this.plan.abilities(5));
        NightPlan hogwarts = new NightPlan(NightSettings.defaults(), NightStory.HOGWARTS);
        int[] same = {1, 3, 4, 6, 7};
        for (int t = 1; t <= 5; t++) {
            int as = same[t - 1];
            assertEquals(hogwarts.staticFactor(as), this.plan.staticFactor(t), 1e-9);
            assertEquals(hogwarts.aggression(as, 2, 4, 50, false), this.plan.aggression(t, 2, 4, 50, false), 1e-9);
            assertEquals(hogwarts.aggression(as, 4, 4, 0, true), this.plan.aggression(t, 4, 4, 0, true), 1e-9);
            assertEquals(hogwarts.sprintThreshold(as), this.plan.sprintThreshold(t), 1e-9);
            assertEquals(hogwarts.dormantAllowed(as), this.plan.dormantAllowed(t));
            for (Ability a : Ability.values()) {
                assertEquals(hogwarts.frequency(a, as), this.plan.frequency(a, t), 1e-9);
            }
        }
    }

    /** Lo que hay que buscar cae siempre dentro de sus fases, y con todas las fases posibles. */
    @Test
    void draws() {
        Set<Integer> cat = new HashSet<>();
        Set<Integer> light = new HashSet<>();
        Set<List<Integer>> candles = new HashSet<>();
        for (int seed = 0; seed < 500; seed++) {
            NightState s = NightState.create(I, UUID.randomUUID(), "Ana", new Random(seed));
            assertEquals(I, s.story);
            light.add(s.snitchPhase);
            MissionModel m = s.mission;
            assertEquals(I.hunt(m.type()).count(), m.phases().size());
            switch (m.type()) {
                case NORRIS -> {
                    assertEquals(1, m.goal());
                    cat.addAll(m.phases());
                }
                case CROMOS -> {
                    assertEquals(List.of(1, 2, 3, 4, 5), m.phases());
                    assertEquals(4, m.goal());
                }
                case BRASEROS -> {
                    assertEquals(3, m.goal());
                    candles.add(m.phases());
                }
            }
        }
        assertEquals(Set.of(2, 3, 4), cat);
        assertEquals(Set.of(2, 3, 4, 5), light);
        assertEquals(Set.of(List.of(2, 3, 4), List.of(2, 3, 5), List.of(2, 4, 5), List.of(3, 4, 5)), candles);
    }

    /** La orla: se puede fallar una foto, no dos. */
    @Test
    void oneCardMayBeMissed() {
        MissionModel m = MissionModel.create(I, MissionType.CROMOS, new Random(1));
        m.phaseEnded(1);
        assertTrue(!m.failed() && !m.done());
        for (int t = 2; t <= 5; t++) {
            m.found(t);
            m.phaseEnded(t);
        }
        assertTrue(m.done());
        MissionModel lost = MissionModel.create(I, MissionType.CROMOS, new Random(1));
        lost.phaseEnded(1);
        lost.phaseEnded(2);
        assertTrue(lost.failed());
    }

    @Test
    void fivePhasesToWin() {
        NightState s = NightState.create(I, UUID.randomUUID(), "Ana", new Random(1));
        PhaseOutcome won = new PhaseOutcome(false, true, Set.of(), Set.of());
        for (int t = 1; t <= 4; t++) {
            assertEquals(t, s.phase);
            assertEquals(NightRules.Next.NEXT_PHASE, NightRules.afterPhase(s, won, 4));
        }
        assertEquals(NightRules.Next.NIGHT_WON, NightRules.afterPhase(s, won, 4));
    }

    /** La garita no cabe en la estación: va lejos, donde no se ve, y a su misma altura. */
    @Test
    void rooms() {
        assertEquals(HubBuilder.ORIGIN, NightStory.HOGWARTS.room());
        BlockPos r = I.room();
        assertEquals(HubBuilder.ORIGIN.y(), r.y());
        assertTrue(Math.hypot(r.x() - HubBuilder.ORIGIN.x(), r.z() - HubBuilder.ORIGIN.z()) >= 250);
        assertNotEquals(NightStory.HOGWARTS.texts(), I.texts());
    }

    @Test
    void everyPhaseNeedsItsLevel() {
        NightStory.Hunt h = new NightStory.Hunt(1, 1, 1, 1);
        assertThrows(IllegalArgumentException.class,
                () -> new NightStory("x", List.of("a", "b"), List.of(1), "", new BlockPos(0, 0, 0), h, h, h, 1, 1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new NightStory("x", List.of("a"), List.of(8), "", new BlockPos(0, 0, 0), h, h, h, 1, 1, 0));
    }
}
