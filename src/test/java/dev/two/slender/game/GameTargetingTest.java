package dev.two.slender.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Capa, Poción y Polvo: quien no es objetivo no entra en la lista del Director (Review Focus 1). */
class GameTargetingTest {
    @Test
    void untargetableAreLeftOut() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        assertEquals(List.of(a, c), Targeting.filterIds(List.of(a, b, c), id -> !id.equals(b)));
        assertTrue(Targeting.filterIds(List.of(a, b), id -> false).isEmpty());
    }
}
