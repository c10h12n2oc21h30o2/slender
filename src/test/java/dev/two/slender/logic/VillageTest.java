package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** «El pueblo se enciende»: una casa por página, y con la última, todas. */
class VillageTest {
    @Test
    void aHouseForEveryPage() {
        assertEquals(0, Village.lit(0, 6, 12));
        for (int i = 1; i < 6; i++) {
            assertEquals(i, Village.lit(i, 6, 12));
        }
        assertEquals(12, Village.lit(6, 6, 12));
        assertEquals(11, Village.lit(11, 12, 12));
        assertEquals(12, Village.lit(12, 12, 12));
    }

    @Test
    void neverMoreThanThereAre() {
        assertEquals(12, Village.lit(14, 17, 12));
        assertEquals(0, Village.lit(0, 0, 12), "antes de repartir las páginas");
    }

    /** Cada cosa se enciende como es: la lámpara, la lumbre de la chimenea. */
    @Test
    void litAsItIs() {
        assertEquals("minecraft:redstone_lamp[lit=true]", Village.on("minecraft:redstone_lamp[lit=false]"));
        assertEquals("minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]",
                Village.on("minecraft:campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]"));
        assertEquals("minecraft:stone", Village.on("minecraft:stone"));
    }

    /** Seis toques, espaciados. */
    @Test
    void theBellTolls() {
        int n = 0;
        for (long t = 0; t < 600; t += 2) {
            n += Village.tolls(t) ? 1 : 0;
        }
        assertEquals(6, n);
        assertEquals(true, Village.tolls(0));
    }
}
