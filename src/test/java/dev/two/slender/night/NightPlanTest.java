package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.DirectorMath;
import dev.two.slender.logic.SoloRules;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class NightPlanTest {
    private static final SoloRules SOLO = new SoloRules(0.5, false, 8, 6.0, 3.0);

    private final NightPlan plan = new NightPlan(NightSettings.defaults(), NightStory.HOGWARTS);

    @Test
    void orderOfTheStory() {
        assertEquals(List.of("hw_terrenos", "hw_comedor", "hw_mazmorras", "hw_ala_este", "hw_patio", "hw_aulas", "hw_torres"),
                NightStory.HOGWARTS.sections());
        assertEquals("hw_terrenos", NightStory.HOGWARTS.sectionOf(1));
        assertEquals("hw_torres", NightStory.HOGWARTS.sectionOf(7));
    }

    /** 1.13: en solitario cada página empuja la mitad y la huida es más suave; la fase sigue sumando. */
    @Test
    void aloneTheNightPushesLess() {
        SoloRules solo = SOLO;
        assertEquals(4.0, plan.aggression(1, 1, 2, 0, false), 1e-9);
        assertEquals(2.0, plan.aggression(1, 1, 2, 0, false, solo), 1e-9);
        assertEquals(6.0, plan.aggression(1, 2, 2, 0, true, solo), 1e-9);
        assertEquals(7.8, plan.aggression(7, 6, 6, 0, true, solo), 1e-9);
        assertTrue(DirectorMath.creepSpeedPerTick(plan.aggression(7, 6, 6, 0, true, solo)) * 20 < 4.3,
                "ni en la última fase corre más que andando");
    }

    /**
     * 1.17: el enfado por tiempo va al ritmo del reloj (×1,5 en solitario). Quien se pierde la fase entera sin una
     * página se encuentra al mismo Slender que antes de 1.15 en la primera, y nunca a uno peor en las demás.
     */
    @Test
    void lostForTheWholePhaseHeIsNotAngrierThanBefore115() {
        double[] before115 = {3.0, 4.5, 5.0, 5.5, 7.0, 7.5, 9.0};
        for (int phase = 1; phase <= 7; phase++) {
            int clock = (int) Math.round(plan.timeSeconds(phase, plan.pages(phase, 1, 14)) * 1.5);
            double end = plan.aggression(phase, 0, 4, clock / 1.5, false, SOLO);
            assertTrue(end <= before115[phase - 1] + 1e-9, "fase " + phase + ": " + end);
        }
        assertEquals(3.0, plan.aggression(1, 0, 2, 420, false, SOLO), 1e-9);
    }

    /** Tabla de la spec §5.2 (14 sitios por sección). */
    @Test
    void pagesTable() {
        int[][] want = {
            {2, 3, 4, 4, 5, 5, 6},      // 1 jugador
            {3, 4, 5, 5, 6, 7, 8},      // 2–3
            {4, 5, 6, 6, 8, 9, 10},     // 4–5
            {5, 6, 8, 8, 9, 11, 12},    // 6+
        };
        int[] players = {1, 2, 4, 6};
        for (int row = 0; row < 4; row++) {
            for (int t = 1; t <= 7; t++) {
                assertEquals(want[row][t - 1], plan.pages(t, players[row], 14), "n=" + players[row] + " t=" + t);
            }
        }
        assertEquals(plan.pages(4, 2, 14), plan.pages(4, 3, 14));
        assertEquals(plan.pages(4, 6, 14), plan.pages(4, 9, 14));
        assertEquals(9, plan.pages(7, 8, 9));
    }

    @Test
    void timeAndPower() {
        assertEquals(510, plan.timeSeconds(2, 3));
        assertEquals(960, plan.timeSeconds(4, 8));
        assertEquals(0.0, plan.aggression(1, 0, 3, 0, false), 1e-9);
        assertEquals(11.0, plan.aggression(7, 3, 3, 0, false), 1e-9);
        assertEquals(11.8, plan.aggression(7, 0, 8, 0, true), 1e-9);
        assertEquals(6.0, plan.aggression(3, 3, 6, 130, false), 1e-9);
        assertEquals(1.48, plan.staticFactor(7), 1e-9);
        assertEquals(1.0, plan.staticFactor(1), 1e-9);
        assertTrue(plan.dormantAllowed(1));
        assertFalse(plan.dormantAllowed(2));
    }

    /** 1.11: las secciones grandes llevan más tiempo por página (Torres ×1,1). 1.12: Terrenos ya no (limitado). */
    @Test
    void bigSectionsGetMoreTimePerPage() {
        assertEquals(510, plan.timeSeconds(1, 3), "Terrenos limitado: sin escala");
        assertEquals(1032, plan.timeSeconds(7, 8), "Torres: 240 + 8·90·1,1");
        assertEquals(690, plan.timeSeconds(3, 5), "Mazmorras sin escala");
        assertEquals(1.0, plan.timeScale(5), 1e-9);
        assertEquals(1.0, plan.timeScale(1), 1e-9);
    }

    @Test
    void abilityCalendar() {
        assertTrue(plan.abilities(1).isEmpty());
        assertEquals(EnumSet.of(Ability.LIGHTS), plan.abilities(2));
        assertEquals(EnumSet.allOf(Ability.class), plan.abilities(7));
        assertEquals(1.0, plan.frequency(Ability.LIGHTS, 2), 1e-9);
        assertEquals(1.5, plan.frequency(Ability.LIGHTS, 4), 1e-9);
        assertEquals(0.0, plan.frequency(Ability.CHASE, 6), 1e-9);
        assertEquals(6.0, plan.sprintThreshold(3), 1e-9);
        assertEquals(4.0, plan.sprintThreshold(7), 1e-9);
    }
}
