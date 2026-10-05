package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SortingHatTest {
    @Test
    void freeHousesFirstAtRandom() {
        // un solo Random, como en el servidor (semillas seguidas dan el mismo primer nextInt(4))
        Set<House> seen = EnumSet.noneOf(House.class);
        Random r = new Random(7);
        for (int i = 0; i < 200; i++) {
            seen.add(SortingHat.assign(List.of(), r));
        }
        assertEquals(EnumSet.allOf(House.class), seen);
        for (int seed = 0; seed < 50; seed++) {
            assertEquals(House.SLYTHERIN, SortingHat.assign(List.of(House.GRYFFINDOR, House.RAVENCLAW, House.HUFFLEPUFF),
                    new Random(seed)));
        }
    }

    @Test
    void thenTheLeastRepeated() {
        List<House> taken = List.of(House.GRYFFINDOR, House.RAVENCLAW, House.HUFFLEPUFF, House.SLYTHERIN, House.GRYFFINDOR);
        Random r = new Random(3);
        for (int i = 0; i < 100; i++) {
            assertNotEquals(House.GRYFFINDOR, SortingHat.assign(taken, r));
        }
    }
}
