package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class HazeTest {
    @Test
    void tellsOnlyWhatChanges() {
        Haze h = new Haze();
        assertEquals(Optional.empty(), h.next("", 0));
        assertEquals(Optional.of(2), h.next("2a", 2));
        assertEquals(Optional.empty(), h.next("2c", 4));
        assertEquals(Optional.of(0), h.next("", 6));
        assertEquals(Optional.empty(), h.next("", 8));
    }

    /** Los bordes sucios no llegan a ser bruma. */
    @Test
    void theFaintestIsNothing() {
        assertEquals(Optional.empty(), new Haze().next("1b", 0));
    }

    /** El temblor de cámara dura poco: mientras tape, hay que volver a pedirlo. */
    @Test
    void repeatsWhileItCovers() {
        Haze h = new Haze();
        int told = 0;
        for (long t = 0; t < 40; t += 2) {
            told += h.next("4" + "abcd".charAt((int) (t / 2 % 4)), t).isPresent() ? 1 : 0;
        }
        assertEquals(4, told);
    }

    @Test
    void goesAwayOnce() {
        Haze h = new Haze();
        assertFalse(h.gone());
        h.next("3silueta_a", 0);
        assertTrue(h.gone());
        assertFalse(h.gone());
    }

    /** Por cada fuerza que se dice, su bruma en el paquete de Bedrock, con el nombre que pide la extensión. */
    @Test
    void everyStrengthHasItsFog() {
        for (String frame : Signal.frames()) {
            int k = Signal.strength(frame);
            if (k >= Haze.FAINT) {
                JsonObject fog = PhoneFigure.json("fogs/nieve_" + k + ".fog.json").getAsJsonObject("minecraft:fog_settings");
                assertEquals("slender:nieve_" + k, fog.getAsJsonObject("description").get("identifier").getAsString());
            }
        }
    }
}
