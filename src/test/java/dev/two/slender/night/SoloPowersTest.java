package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** 1.21: los poderes en solitario, cuando no tocan, no hacen nada. */
class SoloPowersTest {
    private static SoloPowers solo(NightSettings set, int phase, boolean alone) {
        return new SoloPowers(new NightPlan(set, NightStory.HOGWARTS), phase, alone);
    }

    private static void assertNothingChanges(SoloPowers solo) {
        assertFalse(solo.caught(null, null), "se muere como siempre");
        solo.tick(null);
        solo.second(null);
        assertFalse(solo.busy(), "los demás poderes siguen");
        assertTrue(solo.whole(null, null));
        assertNull(solo.status(null));
        assertFalse(solo.clockStopped());
        solo.stop(null);
    }

    @Test
    void inAGroupNothingChanges() {
        for (int phase = 1; phase <= 7; phase++) {
            assertNothingChanges(solo(NightSettings.defaults(), phase, false));
        }
    }

    @Test
    void aloneNeitherComesBeforeItsPhase() {
        for (int phase = 1; phase <= 3; phase++) {
            assertNothingChanges(solo(NightSettings.defaults(), phase, true));
        }
    }

    @Test
    void bothCanBeTurnedOff() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("sin-cabeza.segundos", 0);
        y.set("doble.prob", 0);
        assertNothingChanges(solo(NightSettings.from(y), 7, true));
    }
}
