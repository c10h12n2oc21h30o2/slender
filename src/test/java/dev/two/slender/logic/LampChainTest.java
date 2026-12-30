package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.BlockPos;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** 1.19: las luces que se apagan una a una hacia ti. */
class LampChainTest {
    /** Un pasillo hacia +z (yaw 0), con una lámpara cada cuatro bloques. */
    private static final List<BlockPos> CORRIDOR = IntStream.rangeClosed(1, 6).mapToObj(i -> new BlockPos(0, 67, 4 * i)).toList();

    @Test
    void fromTheFarthestToTheNearest() {
        assertEquals(List.of(5, 4, 3, 2, 1, 0), LampChain.pick(CORRIDOR, 0.5, 64, 0.5, 0));
    }

    @Test
    void theOnesBehindOnlyIfThereAreNoneAhead() {
        List<BlockPos> both = List.of(new BlockPos(0, 67, 8), new BlockPos(0, 67, 12), new BlockPos(0, 67, 16), new BlockPos(0, 67, -14),
                new BlockPos(0, 67, -10));
        assertEquals(List.of(2, 1, 0), LampChain.pick(both, 0.5, 64, 0.5, 0));
        assertEquals(List.of(5, 4, 3, 2, 1, 0), LampChain.pick(CORRIDOR, 0.5, 64, 0.5, 180), "de espaldas al pasillo, esas valen");
    }

    @Test
    void noneIfThereAreTooFewOrTheyAreFarOrOnAnotherFloor() {
        assertTrue(LampChain.pick(CORRIDOR.subList(0, 1), 0.5, 64, 0.5, 0).isEmpty());
        assertEquals(List.of(1, 0), LampChain.pick(CORRIDOR.subList(0, 2), 0.5, 64, 0.5, 0), "con dos que se vean ya viene la oscuridad");
        assertTrue(LampChain.pick(CORRIDOR, 0.5, 64, 100, 0).isEmpty());
        assertTrue(LampChain.pick(CORRIDOR, 0.5, 50, 0.5, 0).isEmpty());
        assertTrue(LampChain.pick(CORRIDOR, 0.5, 75, 0.5, 0).isEmpty());
    }

    /** Un salón con cien velas no puede tardar un minuto. */
    @Test
    void neverTooMany() {
        List<BlockPos> hall = IntStream.range(0, 100).mapToObj(i -> new BlockPos(i % 10 - 5, 68, 3 + i / 5)).toList();
        List<Integer> chain = LampChain.pick(hall, 0.5, 64, 0.5, 0);
        assertEquals(100, chain.size(), "se apagan todas");
        int last = LampChain.at(chain.size() - 1, chain.size());
        assertTrue(last >= 50 && last <= 110, "en unos cuatro segundos: " + last);
        assertEquals(0, LampChain.at(0, chain.size()));
        for (int i = 1; i < chain.size(); i++) {
            assertTrue(LampChain.at(i, 100) >= LampChain.at(i - 1, 100));
        }
    }

    @Test
    void fewLampsTakeTheirTime() {
        assertTrue(LampChain.at(0, 2) == 0 && LampChain.at(1, 2) >= 10);
        assertTrue(LampChain.at(1, 3) >= 10 && LampChain.at(2, 3) >= 20 && LampChain.at(2, 3) <= 40);
    }

    /** Las velas del Comedor flotan entre 6 y 15 bloques por encima; las de otra planta, más arriba, no cuentan. */
    @Test
    void highCandlesCountButNotTheNextFloor() {
        List<BlockPos> candles = List.of(new BlockPos(0, 70, 5), new BlockPos(1, 75, 9), new BlockPos(-2, 79, 12), new BlockPos(0, 81, 8));
        assertEquals(List.of(2, 1, 0), LampChain.pick(candles, 0.5, 64, 0.5, 0));
        assertTrue(LampChain.reaches(candles.get(2), 0.5, 64, 0.5));
        assertFalse(LampChain.reaches(candles.get(3), 0.5, 64, 0.5));
        assertFalse(LampChain.reaches(candles.get(0), 40.5, 64, 0.5), "lejos");
    }
}
