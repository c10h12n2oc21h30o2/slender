package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.two.slender.logic.Mark.Kind;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MarkTest {
    @Test
    void comesBackAsItWent() {
        for (Kind k : Kind.values()) {
            for (int v : new int[]{0, 1, 4, 127, 128, 255}) {
                assertEquals(Optional.of(new Mark(k, v)), Mark.of(new Mark(k, v).id(7)));
            }
        }
    }

    @Test
    void everyOneIsDifferent() {
        assertNotEquals(new Mark(Kind.SNOW, 3).id(1), new Mark(Kind.SNOW, 3).id(2));
    }

    /** Las entidades del servidor llevan uno al azar: ninguna puede pasar por nuestra. */
    @Test
    void nobodyElsesIsTaken() {
        Random rnd = new Random(1);
        for (int i = 0; i < 100_000; i++) {
            assertEquals(Optional.empty(), Mark.of(new UUID(rnd.nextLong(), rnd.nextLong())));
        }
        UUID ours = new Mark(Kind.HELLO, 0).id(1);
        long unknown = ours.getMostSignificantBits() & ~0xFF00L | 0x7F00L;
        assertEquals(Optional.empty(), Mark.of(new UUID(unknown, 1)));
    }

    /** Los que hace el servidor son de la versión 4; los nuestros, de ninguna. */
    @Test
    void neverLooksLikeARandomOne() {
        for (Kind k : Kind.values()) {
            assertEquals(0, new Mark(k, 255).id(-1).version());
        }
    }

    @Test
    void theValueFitsInAByte() {
        assertThrows(IllegalArgumentException.class, () -> new Mark(Kind.SNOW, 256));
        assertThrows(IllegalArgumentException.class, () -> new Mark(Kind.SNOW, -1));
    }
}
