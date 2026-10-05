package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Vec3;
import org.junit.jupiter.api.Test;

class ItemCountersTest {
    @Test
    void lumosWard() {
        ItemCounters c = new ItemCounters(30, 10, 30);
        assertTrue(c.lumosReady(0));
        c.lumosUsed(10);
        assertFalse(c.lumosReady(39));
        assertTrue(c.lumosReady(40));
    }

    @Test
    void dustDoesNotRepeatNearby() {
        ItemCounters c = new ItemCounters(30, 10, 30);
        c.dustUsed(new Vec3(0, 0, 0), 0);
        assertFalse(c.dustAllowed(new Vec3(5, 0, 0), 20));
        assertTrue(c.dustAllowed(new Vec3(11, 0, 0), 20));
        assertTrue(c.dustAllowed(new Vec3(5, 0, 0), 31));
        c.clear();
        assertTrue(c.dustAllowed(new Vec3(5, 0, 0), 20));
    }
}
