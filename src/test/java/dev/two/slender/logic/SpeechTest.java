package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** 1.20: dos voces a la vez no se entienden. */
class SpeechTest {
    private static final UUID ANA = new UUID(0, 1);
    private static final UUID LEO = new UUID(0, 2);

    @Test
    void theOneThatSpeaksLastCutsTheOther() {
        Speech s = new Speech();
        assertEquals(Optional.empty(), s.begin(ANA, "susurro.7", 100, 48));
        assertEquals(Optional.of("susurro.7"), s.begin(ANA, "pagina.no_mires", 112, 50));
        assertEquals(Optional.of("pagina.no_mires"), s.end(ANA, 120));
    }

    @Test
    void whatIsAlreadySaidIsNotCut() {
        Speech s = new Speech();
        s.begin(ANA, "susurro.7", 100, 48);
        assertTrue(s.busy(ANA, 147));
        assertFalse(s.busy(ANA, 148));
        assertEquals(Optional.empty(), s.begin(ANA, "voz.table", 148, 100));
        assertEquals(Optional.empty(), s.end(ANA, 248));
    }

    @Test
    void everyoneHearsTheirOwn() {
        Speech s = new Speech();
        s.begin(ANA, "susurro.7", 100, 48);
        assertFalse(s.busy(LEO, 110));
        assertEquals(Optional.empty(), s.begin(LEO, "voz.filch", 110, 62));
        assertTrue(s.busy(ANA, 110));
    }

    @Test
    void onceSilencedNobodyIsSpeaking() {
        Speech s = new Speech();
        s.begin(ANA, "voz.lights", 0, 150);
        s.end(ANA, 20);
        assertFalse(s.busy(ANA, 21));
        assertEquals(Optional.empty(), s.end(ANA, 22));
    }
}
