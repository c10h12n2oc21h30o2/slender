package dev.two.slender.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.player.PlayerSnapshot;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.12.2: la salida de la estación devuelve a donde estabas ANTES del portal, no al spawn del mundo de Slender. */
class ArrivalReturnTest {
    @Test
    void onlyTeleportsIntoTheSlenderWorldFromAnotherAreRemembered() {
        assertTrue(Arrival.remembersReturn("survival", "slender", "slender"));
        assertFalse(Arrival.remembersReturn("slender", "slender", "slender"), "dentro del mismo mundo");
        assertFalse(Arrival.remembersReturn("survival", "survival_nether", "slender"), "no va a Slender");
    }

    @Test
    void returnLocationReplacesOnlyTheLocation() {
        PlayerSnapshot s = new PlayerSnapshot("items", 3, 0.5F, 18.0, 17, 2F, "SURVIVAL", 0.2F, 0.1F, false, List.of("x"),
                "slender,0.0,64.0,0.0,0.0,0.0", 10, 10);
        PlayerSnapshot r = s.withLocation(Arrival.locationText("survival", 10.5, 70, -3.25, 90F, 5F));
        assertEquals("survival,10.5,70.0,-3.25,90.0,5.0", r.location());
        assertEquals(s.itemsBase64(), r.itemsBase64());
        assertEquals(s.level(), r.level());
        assertEquals(s.gameMode(), r.gameMode());
        assertEquals(s.viewDistance(), r.viewDistance());
    }

    /**
     * 1.12.3: con Multiverse-Inventories el inventario cambia al cambiar de mundo; la foto se hace en el teletransporte,
     * antes del cambio (aún con lo de survival y en su sitio), y solo si no hay ya una (/slender la hace antes).
     */
    @Test
    void snapshotIsTakenBeforeTheWorldChange() {
        assertTrue(Arrival.snapshotAtTeleport("survival", "slender", "slender", false));
        assertFalse(Arrival.snapshotAtTeleport("survival", "slender", "slender", true), "ya hay foto (/slender)");
        assertFalse(Arrival.snapshotAtTeleport("slender", "slender", "slender", false), "dentro del mundo");
        assertFalse(Arrival.snapshotAtTeleport("slender", "survival", "slender", false), "saliendo");
    }

    /** 1.12.5: la vuelta no puede ser dentro del portal (te volvería a meter): unos bloques atrás, mirando hacia fuera. */
    @Test
    void returnStepsBackOutOfThePortal() {
        // mirando al sur (yaw 0 → +z): atrás es −z
        double[] b = Arrival.stepBack(10.5, 20.5, 0F, 3);
        assertEquals(10.5, b[0], 1e-9);
        assertEquals(17.5, b[1], 1e-9);
        assertEquals(180F, (float) b[2], 1e-4, "da la espalda al portal");
        // mirando al oeste (yaw 90 → −x): atrás es +x
        double[] w = Arrival.stepBack(0, 0, 90F, 2);
        assertEquals(2, w[0], 1e-9);
        assertEquals(0, w[1], 1e-9);
        assertEquals(270F, (float) w[2], 1e-4);
    }
}
