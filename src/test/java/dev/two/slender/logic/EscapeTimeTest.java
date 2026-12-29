package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 1.16: la huida se alarga cuando andando la salida queda lejos. */
class EscapeTimeTest {
    @Test
    void aLongWalkGetsMoreTimeAndNeverLess() {
        assertEquals(146, EscapeTime.seconds(90, 55, 365), "lejos andando");
        assertEquals(112, EscapeTime.seconds(90, 200, 100), "nunca menos que en línea recta");
        assertEquals(90, EscapeTime.seconds(90, 30, 100), "cerca: el mínimo");
        assertEquals(90, EscapeTime.seconds(90, 30, 0), "sin camino conocido, como antes");
    }
}
