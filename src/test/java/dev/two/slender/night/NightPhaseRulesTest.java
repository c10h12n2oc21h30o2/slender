package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.two.slender.logic.SoloRules;
import dev.two.slender.night.items.House;
import dev.two.slender.night.items.Loadout;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Revisión final 2: el poder del grupo ya cuenta al crear la fase (la estática se fija antes de onStart). */
class NightPhaseRulesTest {
    @Test
    void groupPowerKnownBeforeStart() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        NightState s = NightState.create(NightStory.HOGWARTS, a, "Ana", new Random(1));
        for (UUID id : List.of(a, b, c)) {
            Loadout l = new Loadout(House.GRYFFINDOR);
            l.setLevels(3, 2);
            s.loadouts.put(id, l);
        }
        NightSettings set = NightSettings.defaults();
        NightPlan plan = new NightPlan(set, NightStory.HOGWARTS);
        NightPhase ph = new NightPhase((p, r) -> {
        }, s, plan, set, null, null, Set.of(), 3, List.of(a, b, c));
        assertEquals(plan.staticFactor(s.phase) * 1.04, ph.staticFactor(), 1e-9);
        assertEquals(plan.aggression(s.phase, 0, 3, 0, false) + 0.5, ph.aggression(0, 3, 0, false, SoloRules.GROUP), 1e-9);
    }
}
