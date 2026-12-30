package dev.two.slender.logic;

import dev.two.slender.logic.Snow.Layer;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientKindTest {
    /** Los números de protocolo de cada Java, tal como los da ViaVersion. */
    private static final int J1_16_5 = 754, J1_19_3 = 761, J1_19_4 = 762, J1_21_1 = 767, J1_21_2 = 768, J1_21_11 = 774,
            J26_1 = 775, J26_3 = 777;

    /** Quien no conoce las piezas ve el muñeco: si no, Slender sería invisible para él. */
    @Test
    void oldClientsDoNotKnowThePieces() {
        assertFalse(new ClientKind(false, J1_16_5).pieces());
        assertFalse(new ClientKind(false, J1_19_3).pieces());
        assertTrue(new ClientKind(false, J1_19_4).pieces());
        assertTrue(new ClientKind(false, J26_3).pieces());
    }

    @Test
    void theSnowNeedsANewerOne() {
        assertFalse(new ClientKind(false, J1_21_1).overlay());
        assertTrue(new ClientKind(false, J1_21_2).overlay());
        assertTrue(new ClientKind(false, J26_3).overlay());
    }

    /** La 26.1 cambió una textura de carpeta: pidiendo la de la otra versión, un tablero rosa a pantalla completa. */
    @Test
    void asksForEachTextureWhereThatVersionHasIt() {
        assertEquals("entity/guardian_beam", new ClientKind(false, J1_21_2).texture(Layer.BLOCKS));
        assertEquals("entity/guardian_beam", new ClientKind(false, J1_21_11).texture(Layer.BLOCKS));
        assertEquals("entity/guardian/guardian_beam", new ClientKind(false, J26_1).texture(Layer.BLOCKS));
        assertEquals("entity/guardian/guardian_beam", new ClientKind(false, J26_3).texture(Layer.BLOCKS));
        assertEquals("entity/guardian/guardian_beam", new ClientKind(false, ClientKind.UNKNOWN).texture(Layer.BLOCKS));
        for (Layer l : EnumSet.complementOf(EnumSet.of(Layer.BLOCKS))) {
            assertEquals(l.texture(), new ClientKind(false, J1_21_2).texture(l), "esa no se ha movido");
        }
    }

    /** Geyser entra como un Java al día, pero no pinta ni lo uno ni lo otro. */
    @Test
    void bedrockSeesNeither() {
        assertFalse(new ClientKind(true, J26_3).pieces());
        assertFalse(new ClientKind(true, J26_3).overlay());
    }

    /** Sin ViaVersion, o si no sabe decirlo, es que entra con la del servidor. */
    @Test
    void unknownIsUpToDate() {
        assertTrue(new ClientKind(false, ClientKind.UNKNOWN).pieces());
        assertTrue(new ClientKind(false, ClientKind.UNKNOWN).overlay());
        assertFalse(new ClientKind(true, ClientKind.UNKNOWN).pieces());
    }

    /** 1.20: antes de Java 1.20.3 solo cabe un paquete del servidor, y el nuestro le quitaría los demás. */
    @Test
    void onlySendsThePackToThoseWhoCanHaveSeveral() {
        assertFalse(new ClientKind(false, 764).packs());
        assertTrue(new ClientKind(false, 765).packs());
        assertTrue(new ClientKind(false, ClientKind.UNKNOWN).packs());
        assertFalse(new ClientKind(true, ClientKind.UNKNOWN).packs(), "a Bedrock se lo da Geyser");
    }
}
