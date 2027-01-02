package dev.two.slender.map.builders.instituto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.Blueprint;
import org.junit.jupiter.api.Test;

/** El instituto suelto no cambia: lo que se construye, bloque a bloque, es lo de la 1.22.0 (sacado antes de tocar nada). */
class InstitutoSameTest {
    @Test
    void theLooseMapIsBuiltExactlyAsIn122() {
        InstitutoBuilder map = new InstitutoBuilder();
        Blueprint.World world = new Blueprint.World();
        ArenaMap arena = map.build(new Blueprint(world, 200, 1, 218, Blueprint.random("instituto")), "slender", Blueprint.seed("instituto"));
        assertEquals("501518 bloques 7d298c522965c7d5, 546 carteles fffff976870c9113", world.print());
        assertEquals("0 fuera, mapa 5e577b4f", world.outside.size() + " fuera, mapa " + Integer.toHexString(arena.toMap().toString().hashCode()));
    }
}
