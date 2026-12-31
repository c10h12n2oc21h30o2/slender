package dev.two.slender.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.two.slender.map.Hub;
import dev.two.slender.map.Loc;
import dev.two.slender.map.Zone;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 1.22: borrar un mapa quita su puerta de la estación, pero su arco sigue ahí: al volver a construirlo, se abre. */
class ArchDoorTest {
    private static final Hub STATION = new Hub("slender", Loc.parse("-1999.5,66.0,3.5,0.0"), null,
            Map.of("bosque", Zone.parse("-2016,65,18;-2014,67,19")));

    /** Las que tiene guardadas el servidor desde que se construyó la estación. */
    @Test
    void theArchesAreWhereTheStationHasThem() {
        assertEquals(Zone.parse("-2016,65,18;-2014,67,19"), HubBuilder.arch("bosque").orElseThrow());
        assertEquals(Zone.parse("-2006,65,18;-2004,67,19"), HubBuilder.arch("sanatorio").orElseThrow());
        assertEquals(Zone.parse("-1996,65,18;-1994,67,19"), HubBuilder.arch("maizal").orElseThrow());
        assertEquals(Zone.parse("-1986,65,18;-1984,67,19"), HubBuilder.arch("instituto").orElseThrow());
    }

    @Test
    void aMapThatIsBuiltOpensItsArch() {
        Hub open = HubBuilder.opened(STATION, "instituto");
        assertEquals(Set.of("bosque", "instituto"), open.doors().keySet());
        assertEquals("instituto", open.doorAt(-1984.5, 65, 18.5).orElseThrow());
    }

    @Test
    void aDoorThatIsAlreadyThereStaysWhereItIs() {
        Hub moved = STATION.withDoor("instituto", Zone.parse("-1970,65,0;-1969,67,1"));
        assertEquals(moved, HubBuilder.opened(moved, "instituto"));
    }

    @Test
    void mapsWithoutAnArchGetNoDoor() {
        assertEquals(STATION, HubBuilder.opened(STATION, "hw_patio"));
        assertEquals(STATION, HubBuilder.opened(STATION, "mimapa"));
    }
}
