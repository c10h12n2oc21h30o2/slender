package dev.two.slender.stats;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MatchJournalTest {
    @TempDir
    Path dir;
    private final Logger log = Logger.getLogger("test");

    private MatchJournal open(Path file) {
        MatchJournal j = new MatchJournal(file, Runnable::run, Runnable::run, this.log);
        j.load(null);
        return j;
    }

    @Test
    void appendAssignsSequenceAndSurvivesReopen() {
        Path file = this.dir.resolve("registro/partidas.jsonl");
        MatchJournal j = open(file);
        assertTrue(j.ready());
        List<MatchRecord> committed = new ArrayList<>();
        j.append(MatchCodecTest.sample(0), committed::add);
        j.append(MatchCodecTest.sample(0), committed::add);
        assertEquals(List.of(1L, 2L), committed.stream().map(MatchRecord::seq).toList());
        String id = j.journalId();
        assertFalse(id.isBlank());

        MatchJournal again = open(file);
        assertEquals(id, again.journalId(), "el id del diario no cambia al reabrir");
        assertEquals(2, again.size());
        assertEquals(1, (long) again.withTotals(MatchCodecTest.A, t -> t.escapes) / 2, "las dos partidas, plegadas");
        again.append(MatchCodecTest.sample(0), committed::add);
        assertEquals(3L, committed.get(2).seq(), "sigue por donde iba");
    }

    @Test
    void afterPagesInOrder() {
        MatchJournal j = open(this.dir.resolve("p.jsonl"));
        for (int i = 0; i < 5; i++) {
            j.append(MatchCodecTest.sample(0), null);
        }
        assertEquals(List.of(3L, 4L), j.after(2, 2).stream().map(MatchRecord::seq).toList());
        assertEquals(5, j.after(0, 9999).size());
        assertTrue(j.after(5, 10).isEmpty());
    }

    @Test
    void tornLastLineIsDroppedAndNextAppendStartsOnItsOwnLine() throws Exception {
        Path file = this.dir.resolve("roto.jsonl");
        MatchJournal j = open(file);
        j.append(MatchCodecTest.sample(0), null);
        String half = MatchCodec.encode(MatchCodecTest.sample(2));
        Files.writeString(file, half.substring(0, half.length() / 2), StandardCharsets.UTF_8, StandardOpenOption.APPEND);

        MatchJournal again = open(file);
        assertEquals(1, again.size(), "la línea a medias no cuenta");
        again.append(MatchCodecTest.sample(0), null);
        MatchJournal third = open(file);
        assertEquals(2, third.size());
        assertEquals(List.of(1L, 2L), third.after(0, 10).stream().map(MatchRecord::seq).toList());
    }

    @Test
    void playerWithoutMatchesHasNoTotals() {
        MatchJournal j = open(this.dir.resolve("vacio.jsonl"));
        assertNull(j.withTotals(MatchCodecTest.A, t -> t));
    }

    @Test
    void deletedJournalGetsANewId() throws Exception {
        Path file = this.dir.resolve("borrado.jsonl");
        String first = open(file).journalId();
        Files.delete(file);
        assertNotEquals(first, open(file).journalId());
    }
}
