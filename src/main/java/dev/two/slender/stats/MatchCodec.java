package dev.two.slender.stats;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.CRC32;

/**
 * Una partida ↔ una línea del diario: {@code <crc32 en 8 hex> <json>}. El CRC delata una línea a medio escribir (un
 * apagón): esa línea se descarta al leer y lo demás sigue valiendo. Puro.
 */
public final class MatchCodec {
    public static final int VERSION = 1;

    private MatchCodec() {
    }

    public static String encode(MatchRecord r) {
        JsonObject o = new JsonObject();
        o.addProperty("v", VERSION);
        o.addProperty("seq", r.seq());
        o.addProperty("id", r.matchId());
        o.addProperty("kind", r.kind());
        o.addProperty("map", r.map());
        o.addProperty("mode", r.mode());
        o.addProperty("start", r.startedAtMs());
        o.addProperty("end", r.endedAtMs());
        o.addProperty("ticks", r.durationTicks());
        o.addProperty("winner", r.winner());
        o.addProperty("aborted", r.aborted());
        o.addProperty("forced", r.forcedStart());
        o.addProperty("startPlayers", r.startPlayers());
        o.addProperty("totalPages", r.totalPages());
        o.addProperty("pages", r.pagesCollected());
        o.addProperty("nightPhase", r.nightPhase());
        JsonArray players = new JsonArray();
        for (PlayerResult p : r.players()) {
            JsonObject j = new JsonObject();
            j.addProperty("id", p.id().toString());
            j.addProperty("name", p.name());
            j.addProperty("role", p.role());
            j.addProperty("result", p.result());
            j.addProperty("pages", p.pages());
            j.addProperty("alive", p.aliveTicks());
            j.addProperty("escape", p.escapeTicks());
            players.add(j);
        }
        o.add("players", players);
        String json = o.toString();
        return crc(json) + " " + json;
    }

    /** La partida de la línea, o vacío si está rota, cortada o es de una versión que no se entiende. */
    public static Optional<MatchRecord> decode(String line) {
        if (line == null || line.length() < 10 || line.charAt(8) != ' ') {
            return Optional.empty();
        }
        String json = line.substring(9);
        if (!crc(json).equals(line.substring(0, 8))) {
            return Optional.empty();
        }
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (o.get("v").getAsInt() != VERSION) {
                return Optional.empty();
            }
            List<PlayerResult> players = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("players")) {
                JsonObject j = e.getAsJsonObject();
                players.add(new PlayerResult(UUID.fromString(j.get("id").getAsString()), j.get("name").getAsString(),
                        j.get("role").getAsString(), j.get("result").getAsString(), j.get("pages").getAsInt(),
                        j.get("alive").getAsLong(), j.get("escape").getAsLong()));
            }
            return Optional.of(new MatchRecord(o.get("seq").getAsLong(), o.get("id").getAsString(),
                    o.get("kind").getAsString(), o.get("map").getAsString(), o.get("mode").getAsString(),
                    o.get("start").getAsLong(), o.get("end").getAsLong(), o.get("ticks").getAsLong(),
                    o.get("winner").getAsString(), o.get("aborted").getAsBoolean(), o.get("forced").getAsBoolean(),
                    o.get("startPlayers").getAsInt(), o.get("totalPages").getAsInt(), o.get("pages").getAsInt(),
                    o.get("nightPhase").getAsInt(), players));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    static String crc(String text) {
        CRC32 c = new CRC32();
        c.update(text.getBytes(StandardCharsets.UTF_8));
        return String.format("%08x", c.getValue());
    }
}
