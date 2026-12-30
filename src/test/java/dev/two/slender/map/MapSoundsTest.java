package dev.two.slender.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.logic.Loudness;
import dev.two.slender.map.builders.asylum.AsylumLayout;
import dev.two.slender.map.builders.cornfield.CornfieldLayout;
import dev.two.slender.map.builders.forest.ForestLayout;
import dev.two.slender.map.builders.hogwarts.HogwartsSections;
import dev.two.slender.map.builders.instituto.InstitutoLayout;
import dev.two.slender.map.schem.SchematicReader;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.17: los ruidos propios de cada mapa. La mitad llegaba a menos de -42 dB: nadie los ha oído nunca. */
class MapSoundsTest {
    private static List<SoundZone> all() {
        Heightmap flat = new Heightmap(100, -1);
        List<SoundZone> out = new ArrayList<>();
        out.addAll(ForestLayout.ambience(flat).sounds());
        out.addAll(AsylumLayout.ambience(flat).sounds());
        out.addAll(CornfieldLayout.ambience(flat).sounds());
        out.addAll(InstitutoLayout.ambience(SchematicReader.resource("maps/instituto.schem")).sounds());
        HogwartsSections.resource().forEach(s -> out.addAll(s.ambience().sounds()));
        return out;
    }

    @Test
    void everyMapSoundIsHeard() {
        List<SoundZone> zones = all();
        assertTrue(zones.size() >= 70, "" + zones.size());
        for (SoundZone z : zones) {
            assertTrue(Loudness.known(z.sound()), "mide " + z.sound() + " antes de usarlo");
            for (double blocks : new double[]{4, 7, 10}) {
                Loudness.Placing how = Loudness.audible(z.sound(), z.volume(), blocks);
                double level = Loudness.reach(Loudness.of(how.sound()), how.volume(), how.blocks());
                assertTrue(level >= Loudness.FLOOR - 0.5, z.sound() + " a " + blocks + " bloques llega a " + level);
                assertTrue(how.volume() <= 1 && how.blocks() <= blocks && how.blocks() >= 0, z.sound());
            }
        }
    }

    @Test
    void whatWasAlreadyHeardStaysTheSame() {
        assertEquals(new Loudness.Placing("BLOCK_BELL_USE", 0.4, 7), Loudness.audible("BLOCK_BELL_USE", 0.4, 7));
        assertEquals(new Loudness.Placing("UN_SONIDO_NUEVO", 0.4, 7), Loudness.audible("UN_SONIDO_NUEVO", 0.4, 7));
    }

    /** Los que el juego trae casi mudos no hay volumen que los levante: suena otro parecido. */
    @Test
    void theHopelessOnesAreReplaced() {
        assertEquals("ENTITY_ENDER_DRAGON_FLAP", Loudness.audible("ENTITY_PARROT_FLY", 0.3, 7).sound());
    }
}
