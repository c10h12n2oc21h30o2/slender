package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.two.slender.logic.FreshChunks.Chunk;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FreshChunksTest {
    private final UUID ana = new UUID(0, 1);
    private final UUID blas = new UUID(0, 2);
    private final FreshChunks fresh = new FreshChunks();

    @Test
    void cadaTrozoSeRepasaUnaSolaVezCuandoHaPasadoElRato() {
        this.fresh.sent(this.ana, 3, -2, 100);
        assertEquals(List.of(), this.fresh.due(this.ana, 100 + FreshChunks.SETTLE - 1));
        assertEquals(List.of(new Chunk(3, -2)), this.fresh.due(this.ana, 100 + FreshChunks.SETTLE));
        assertEquals(List.of(), this.fresh.due(this.ana, 100 + FreshChunks.SETTLE + 1));
    }

    @Test
    void salenEnElOrdenEnQueLlegaronYLosNuevosEsperan() {
        this.fresh.sent(this.ana, 0, 0, 10);
        this.fresh.sent(this.ana, 0, 1, 12);
        this.fresh.sent(this.ana, 0, 2, 40);
        assertEquals(List.of(new Chunk(0, 0), new Chunk(0, 1)), this.fresh.due(this.ana, 12 + FreshChunks.SETTLE));
        assertEquals(List.of(new Chunk(0, 2)), this.fresh.due(this.ana, 40 + FreshChunks.SETTLE));
    }

    @Test
    void cadaJugadorTieneLosSuyosYAlIrseNoQuedaNada() {
        this.fresh.sent(this.ana, 1, 1, 0);
        this.fresh.sent(this.blas, 2, 2, 0);
        assertEquals(List.of(new Chunk(2, 2)), this.fresh.due(this.blas, 1000));
        this.fresh.forget(this.ana);
        assertEquals(List.of(), this.fresh.due(this.ana, 1000));
    }
}
