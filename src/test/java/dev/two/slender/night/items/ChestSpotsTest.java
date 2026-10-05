package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ChestSpotsTest {
    private static double d(BlockPos a, BlockPos b) {
        return Math.hypot(a.x() - b.x(), a.z() - b.z());
    }

    @Test
    void farFromSpawnAndApart() {
        List<BlockPos> line = new ArrayList<>();
        for (int x = 0; x <= 200; x += 5) {
            line.add(new BlockPos(x, 64, 0));
        }
        BlockPos spawn = new BlockPos(0, 64, 0);
        List<BlockPos> got = ChestSpots.pick(3, line, 20, List.of(spawn), 15, new Random(1));
        assertEquals(3, got.size());
        for (int i = 0; i < got.size(); i++) {
            assertTrue(d(got.get(i), spawn) >= 20);
            for (int j = i + 1; j < got.size(); j++) {
                assertTrue(d(got.get(i), got.get(j)) >= 15);
            }
        }
    }

    @Test
    void fewerWhenTheyDoNotFit() {
        List<BlockPos> few = List.of(new BlockPos(30, 64, 0), new BlockPos(35, 64, 0), new BlockPos(40, 64, 0));
        List<BlockPos> got = ChestSpots.pick(3, few, 20, List.of(new BlockPos(0, 64, 0)), 15, new Random(2));
        assertEquals(1, got.size());
        assertTrue(ChestSpots.pick(3, List.of(), 20, List.of(), 15, new Random(3)).isEmpty());
    }
}
