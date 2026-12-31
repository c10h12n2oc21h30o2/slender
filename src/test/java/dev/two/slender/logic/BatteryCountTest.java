package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 1.22: en un mapa el triple de grande, las mismas seis pilas no se encuentran. */
class BatteryCountTest {
    @Test
    void theUsualMapsKeepTheirs() {
        assertEquals(6, BatteryCount.of(6, 16, 161, 171), "bosque");
        assertEquals(6, BatteryCount.of(6, 19, 153, 163), "maizal y sanatorio");
        assertEquals(6, BatteryCount.of(6, 10, 140, 199), "Mazmorras");
    }

    @Test
    void aBigMapGetsMore() {
        assertEquals(11, BatteryCount.of(6, 21, 300, 444), "instituto");
    }

    /** Si salieran casi todas, siempre estarían en los mismos sitios. */
    @Test
    void neverMoreThanHalfTheSpots() {
        assertEquals(6, BatteryCount.of(6, 9, 387, 417), "Terrenos, casi todo lago");
        assertEquals(7, BatteryCount.of(6, 14, 300, 444));
    }

    @Test
    void whatTheConfigSaysIsTheLeast() {
        assertEquals(15, BatteryCount.of(15, 21, 300, 444));
        assertEquals(0, BatteryCount.of(0, 21, 300, 444));
        assertEquals(24, BatteryCount.of(12, 60, 2000, 2000), "como mucho, el doble");
    }
}
