package dev.two.slender.logic;

import java.util.Optional;
import java.util.UUID;

/**
 * Lo que el plugin le dice a la extensión de Geyser sin abrir ningún puerto (1.20): va escrito en el identificador de una
 * entidad que solo se le enseña a ese jugador de Bedrock. La usan los dos jar. Puro.
 *
 * @param value de 0 a 255; qué es depende de la clase
 */
public record Mark(Kind kind, int value) {
    /** Qué quiere decir. El orden no se cambia: es lo que viaja. */
    public enum Kind {
        /** ¿Hay alguien ahí? La extensión la quita y contesta por el jugador con /slender movil. */
        HELLO,
        /** Este soporte de armadura es la figura; su postura, en {@link PhonePose}. */
        FIGURE,
        /** La estática, de 0 (nada) a 4. La extensión la quita y pone la bruma. */
        SNOW
    }

    /** «SLENDE», para no confundirla con ninguna de las que el servidor numera al azar. */
    private static final long OURS = 0x534C454E4445L;
    private static final int BYTE = 0xFF;

    public Mark {
        if (value < 0 || value > BYTE) {
            throw new IllegalArgumentException("No cabe en un byte: " + value);
        }
    }

    /** @param unique distinto cada vez: dos entidades no pueden llevar el mismo */
    public UUID id(long unique) {
        return new UUID(OURS << 16 | (long) this.kind.ordinal() << 8 | this.value, unique);
    }

    /** Lo que dice ese identificador, si es de los nuestros. */
    public static Optional<Mark> of(UUID id) {
        long high = id.getMostSignificantBits();
        int kind = (int) (high >>> 8) & BYTE;
        return high >>> 16 != OURS || kind >= Kind.values().length ? Optional.empty()
                : Optional.of(new Mark(Kind.values()[kind], (int) high & BYTE));
    }
}
