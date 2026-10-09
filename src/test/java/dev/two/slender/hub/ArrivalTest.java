package dev.two.slender.hub;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.12.1: quien llega al mundo de Slender por un portal (Multiverse) va a la estación, no al spawn del mundo. */
class ArrivalTest {
    @Test
    void portalArrivalGoesToTheStation() {
        assertTrue(Arrival.toStation("slender", "slender", false, false));
    }

    @Test
    void notForOtherWorldsOrPlayersAlreadyPlaced() {
        assertFalse(Arrival.toStation("survival", "slender", false, false), "otro mundo");
        assertFalse(Arrival.toStation("slender", "slender", true, false), "ya en la estación");
        assertFalse(Arrival.toStation("slender", "slender", false, true), "en una partida");
        assertFalse(Arrival.toStation("SLENDER", "slender", false, false), "nombre exacto");
    }
}
