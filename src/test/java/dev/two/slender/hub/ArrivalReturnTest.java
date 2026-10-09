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
}
