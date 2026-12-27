package dev.two.slender.stats;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MatchCodecTest {
    static final UUID A = UUID.fromString("a0000000-0000-4000-8000-000000000001");
    static final UUID B = UUID.fromString("b0000000-0000-4000-8000-000000000002");

    static MatchRecord sample(long seq) {
        return new MatchRecord(seq, "11111111-2222-4333-8444-555555555555", MatchRecord.CLASSIC, "bosque", "coop",
                1_000_000L, 1_600_000L, 12_000, "SURVIVORS", false, false, 2, 8, 8,
                0, List.of(new PlayerResult(A, "Ana «la rápida»", PlayerResult.SURVIVOR, PlayerResult.ESCAPED, 5, 11_000, 11_000),
                        new PlayerResult(B, "Beto", PlayerResult.SURVIVOR, PlayerResult.DEAD, 3, 4_000, -1)));
    }

    @Test
    void roundTripKeepsEveryField() {
        MatchRecord r = sample(7);
        assertEquals(r, MatchCodec.decode(MatchCodec.encode(r)).orElseThrow());
    }

    @Test
    void tornOrTamperedLineIsRejected() {
        String line = MatchCodec.encode(sample(1));
        assertTrue(MatchCodec.decode(line.substring(0, line.length() - 7)).isEmpty(), "línea cortada");
        assertTrue(MatchCodec.decode(line.replace("\"pages\":8", "\"pages\":9")).isEmpty(), "línea tocada");
        assertTrue(MatchCodec.decode("").isEmpty());
        assertTrue(MatchCodec.decode(null).isEmpty());
        assertTrue(MatchCodec.decode("no es una línea del diario").isEmpty());
    }

    @Test
    void unknownVersionIsIgnoredNotGuessed() {
        String json = MatchCodec.encode(sample(1)).substring(9).replace("\"v\":1", "\"v\":2");
        assertTrue(MatchCodec.decode(MatchCodec.crc(json) + " " + json).isEmpty());
    }

    @Test
    void recordsRejectNonsense() {
        assertThrows(IllegalArgumentException.class, () -> new PlayerResult(A, "x", "GHOST", PlayerResult.DEAD, 0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new PlayerResult(A, "x", PlayerResult.SURVIVOR, PlayerResult.DEAD, -1, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new MatchRecord(0, "id", "classic", "bosque", "coop", 10, 5, 0,
                "SURVIVORS", false, false, 1, 8, 0, 0, List.of()), "acaba antes de empezar");
        assertThrows(IllegalArgumentException.class, () -> new MatchRecord(0, "id", "classic", "bosque", "duo", 5, 10, 0,
                "SURVIVORS", false, false, 1, 8, 0, 0, List.of()), "modo desconocido");
    }
}
