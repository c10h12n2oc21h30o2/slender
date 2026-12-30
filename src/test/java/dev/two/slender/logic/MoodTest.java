package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Sound;
import org.junit.jupiter.api.Test;

/** 1.19: cada mapa, con su fondo sonoro y su susto. */
class MoodTest {
    private static final List<String> MAPS = List.of("bosque", "maizal", "sanatorio", "instituto", "hw_terrenos", "hw_comedor",
            "hw_mazmorras", "hw_ala_este", "hw_patio", "hw_aulas", "hw_torres");

    @Test
    void everyMapSoundsLikeItself() {
        Set<String> seen = new HashSet<>();
        for (String id : MAPS) {
            Mood m = Mood.of(id);
            assertTrue(m != Mood.OTHER, id);
            assertTrue(seen.add(m.sound() + " " + m.pitch), id + " suena como otro");
        }
        assertEquals(Mood.OTHER, Mood.of("un_mapa_mio"));
    }

    @Test
    void theirSoundsExistInTheGame() {
        for (Mood m : Mood.values()) {
            assertDoesNotThrow(() -> Sound.class.getField(m.sound()), m.sound());
            assertTrue(m.pitch >= 0.5 && m.pitch <= 2, "el juego no baja de 0,5: " + m);
        }
    }

    /** Se oye en los silencios, pero por debajo de las ambientaciones. */
    @Test
    void theBedStaysUnderTheDrones() {
        for (Mood m : Mood.values()) {
            assertTrue(m.volume() > 0 && m.volume() <= 1, m + " " + m.volume());
            assertTrue(m.level() >= Loudness.FLOOR - 0.5 && m.level() <= Drone.LEVEL - 4, m + " llega a " + m.level());
        }
    }

    /** Se mira una vez por segundo: tiene que empezar otra vez antes de acabarse. */
    @Test
    void itStartsAgainBeforeItEnds() {
        for (Mood m : Mood.values()) {
            assertEquals(0, m.ticks() % 20, m + "");
            double length = m.seconds() / m.pitch * 20;
            assertTrue(m.ticks() <= length && m.ticks() > length - 21, m + "");
        }
    }

    /** El susto de cada sección es el de su página del diario de Filch, y no hay dos iguales. */
    @Test
    void everySectionOfTheDiaryHasItsOwnScare() {
        assertEquals(List.of(Mood.Act.FILCH, Mood.Act.TABLE, Mood.Act.ECHO, Mood.Act.GRAMOPHONE, Mood.Act.ARMOR, Mood.Act.PUPIL,
                Mood.Act.FALL), List.of("hw_terrenos", "hw_comedor", "hw_mazmorras", "hw_ala_este", "hw_patio", "hw_aulas", "hw_torres")
                .stream().map(id -> Mood.of(id).act).toList());
        assertEquals(Mood.Act.TREE, Mood.of("bosque").act);
        assertEquals(Mood.Act.SCARECROW, Mood.of("maizal").act);
        for (String id : List.of("sanatorio", "instituto", "un_mapa_mio")) {
            assertEquals(Mood.Act.LIGHTS, Mood.of(id).act, id);
        }
    }
}
