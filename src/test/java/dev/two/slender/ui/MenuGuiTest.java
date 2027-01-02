package dev.two.slender.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MenuGuiTest {
    /** El tercer botón, en medio: solo donde hay una noche. Y ahí el menú sale aunque haya gente jugando, para poder llegar a él. */
    @Test
    void theArchOfTheInstituteAlsoOffersItsNight() {
        assertEquals(List.of("coop", "asim"), MenuGui.choices("bosque").values().stream().toList());
        assertEquals(Map.of(11, "coop", 13, MenuGui.NIGHT, 15, "asim"), MenuGui.choices("instituto"));
        assertTrue(MenuGui.asks("instituto", 3) && MenuGui.asks("instituto", 0) && MenuGui.asks("bosque", 0));
        assertFalse(MenuGui.asks("bosque", 3), "con gente dentro, se entra a la suya");
    }

    /** Los 4 mapas de siempre + las 7 secciones de Hogwarts + sitio para los del editor. */
    @Test
    void menuFitsAllBuiltInMapsAndEditorOnes() {
        int[] slots = MenuGui.MAP_SLOTS;
        assertTrue(slots.length >= 11 + 7, "solo caben " + slots.length);
        assertEquals(0, MenuGui.SIZE % 9);
        assertTrue(MenuGui.SIZE <= 54);
        assertEquals(slots.length, Arrays.stream(slots).distinct().count());
        assertTrue(Arrays.stream(slots).allMatch(s -> s >= 0 && s < MenuGui.SIZE));
        // sin tocar los bordes, como el menú de antes
        assertTrue(Arrays.stream(slots).allMatch(s -> s % 9 != 0 && s % 9 != 8 && s >= 9 && s < MenuGui.SIZE - 9));
    }
}
