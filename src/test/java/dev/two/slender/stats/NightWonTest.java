package dev.two.slender.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.two.slender.night.NightStory;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** La noche superada, en el diario de partidas: de ahí salen el pago y el título en TwoEconomy. */
class NightWonTest {
    private static Player player(UUID id, String name) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class}, (p, m, a) -> switch (m.getName()) {
            case "getUniqueId" -> id;
            case "getName" -> name;
            default -> throw new UnsupportedOperationException(m.getName());
        });
    }

    private static MatchRecorder recorder(MatchJournal j) {
        return new MatchRecorder(j, Logger.getLogger("test"), () -> true, null, null);
    }

    private static MatchJournal journal(Path dir) {
        MatchJournal j = new MatchJournal(dir.resolve("partidas.jsonl"), Runnable::run, Runnable::run, Logger.getLogger("test"));
        j.load(null);
        return j;
    }

    private static String line(MatchRecord r) {
        return r.kind() + " " + r.map() + " " + r.mode() + " fase " + r.nightPhase() + " " + r.winner() + " "
                + r.players().stream().map(p -> p.name() + ":" + p.role() + ":" + p.result()).toList();
    }

    @Test
    void hogwarts(@TempDir Path dir) {
        MatchJournal j = journal(dir);
        recorder(j).nightWon(List.of(player(new UUID(0, 1), "Ana"), player(new UUID(0, 2), "Bea")), NightStory.HOGWARTS);
        assertEquals("night_won hogwarts coop fase 7 SURVIVORS [Ana:SURVIVOR:ALIVE, Bea:SURVIVOR:ALIVE]", line(j.after(0, 10).get(0)));
    }

    /** Cada noche se apunta con su nombre y con las fases que tiene. */
    @Test
    void instituto(@TempDir Path dir) {
        MatchJournal j = journal(dir);
        recorder(j).nightWon(List.of(player(new UUID(0, 1), "Ana")), NightStory.INSTITUTO);
        assertEquals("night_won instituto coop fase 5 SURVIVORS [Ana:SURVIVOR:ALIVE]", line(j.after(0, 10).get(0)));
    }
}
