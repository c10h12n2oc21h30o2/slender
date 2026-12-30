package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.17: los ruidos dependen de si se está bajo techo y de cuánto se lleva. */
class CueTest {
    @Test
    void thereAreAlwaysPlentyToChooseFrom() {
        for (boolean indoors : new boolean[]{true, false}) {
            List<Cue> calm = Arrays.stream(Cue.values()).filter(c -> c.fits(indoors, 0, false)).toList();
            List<Cue> tense = Arrays.stream(Cue.values()).filter(c -> c.fits(indoors, 1, false)).toList();
            assertTrue(calm.size() >= 5, calm.toString());
            assertTrue(tense.size() >= calm.size() + 2, tense.toString());
        }
    }

    @Test
    void doorsIndoorsAndBranchesOutdoors() {
        assertTrue(Cue.KNOCKS.fits(true, 0.5, false) && !Cue.KNOCKS.fits(false, 0.5, false));
        assertTrue(Cue.BRANCH.fits(false, 0, false) && !Cue.BRANCH.fits(true, 0, false));
    }

    @Test
    void whileRunningAwayOnlyWhatChases() {
        assertEquals(List.of(Cue.STEPS, Cue.BREATH, Cue.WHISPER),
                Arrays.stream(Cue.values()).filter(c -> c.fits(true, 1, true)).toList());
    }
}
