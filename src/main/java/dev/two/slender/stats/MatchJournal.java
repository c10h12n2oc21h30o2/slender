package dev.two.slender.stats;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * El diario de partidas: un fichero al que solo se añade, una línea por partida ({@link MatchCodec}), con su número de
 * secuencia. Leer y escribir va por {@code io} (un solo hilo, así que el orden del fichero es el de las secuencias) y los
 * avisos vuelven por {@code main}; el hilo del servidor nunca toca el disco. Las estadísticas salen de plegar el diario
 * ({@link StatsBook}). La primera línea lleva un id del diario: si alguien lo borra y se empieza otro, quien lo lee lo
 * nota y vuelve a empezar desde el principio.
 */
public final class MatchJournal {
    static final String HEADER = "#slender-diario v1 ";
    public static final int MAX_PAGE = 200;

    private final Path file;
    private final Executor io;
    private final Executor main;
    private final Logger log;
    private final List<MatchRecord> records = new ArrayList<>();
    private final StatsBook stats = new StatsBook();
    private String journalId = "";
    private boolean ready;
    /** Solo lo toca el hilo de {@code io}. */
    private long ioNextSeq = 1;

    public MatchJournal(Path file, Executor io, Executor main, Logger log) {
        this.file = file;
        this.io = io;
        this.main = main;
        this.log = log;
    }

    /** Lee el diario (lo crea si no existe) y avisa por {@code main} cuando ya se puede consultar. */
    public void load(Runnable whenReady) {
        this.io.execute(() -> {
            List<MatchRecord> read = new ArrayList<>();
            String id;
            try {
                id = read(read);
            } catch (IOException | RuntimeException e) {
                this.log.log(Level.SEVERE, "No se pudo leer el diario de partidas; las estadísticas quedan no disponibles", e);
                return;
            }
            this.ioNextSeq = read.isEmpty() ? 1 : read.get(read.size() - 1).seq() + 1;
            this.main.execute(() -> {
                synchronized (this) {
                    this.journalId = id;
                    this.records.addAll(read);
                    read.forEach(this.stats::apply);
                    this.ready = true;
                }
                if (whenReady != null) {
                    whenReady.run();
                }
            });
        });
    }

    private String read(List<MatchRecord> out) throws IOException {
        Files.createDirectories(this.file.getParent());
        if (!Files.exists(this.file)) {
            String id = UUID.randomUUID().toString();
            write(HEADER + id + "\n");
            return id;
        }
        String text = Files.readString(this.file, StandardCharsets.UTF_8);
        String id = null;
        long last = 0;
        int broken = 0;
        for (String line : text.split("\n", -1)) {
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("#")) {
                if (id == null && line.startsWith(HEADER)) {
                    id = line.substring(HEADER.length()).trim();
                }
                continue;
            }
            MatchRecord r = MatchCodec.decode(line).orElse(null);
            if (r == null || r.seq() <= last) {
                broken++;
                continue;
            }
            last = r.seq();
            out.add(r);
        }
        if (broken > 0) {
            this.log.warning("Diario de partidas: " + broken + " línea(s) rota(s) o repetida(s) ignorada(s).");
        }
        StringBuilder fix = new StringBuilder();
        if (!text.isEmpty() && !text.endsWith("\n")) {
            fix.append('\n'); // la última línea quedó a medias: la siguiente no se pega a ella
        }
        if (id == null || id.isBlank()) {
            id = UUID.randomUUID().toString();
            fix.append(HEADER).append(id).append('\n');
        }
        if (fix.length() > 0) {
            write(fix.toString());
        }
        return id;
    }

    private void write(String text) throws IOException {
        try (FileChannel ch = FileChannel.open(this.file, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                StandardOpenOption.APPEND)) {
            ByteBuffer buf = ByteBuffer.wrap(text.getBytes(StandardCharsets.UTF_8));
            while (buf.hasRemaining()) {
                ch.write(buf);
            }
            ch.force(true);
        }
    }

    /**
     * Apunta la partida: le pone su secuencia, la escribe y, ya en disco, la suma a las estadísticas y avisa por
     * {@code main}. Si no se pudo escribir, no cuenta (ni para estadísticas ni para nadie).
     */
    public void append(MatchRecord record, Consumer<MatchRecord> onCommitted) {
        this.io.execute(() -> {
            MatchRecord r = record.withSeq(this.ioNextSeq);
            try {
                write(MatchCodec.encode(r) + "\n");
            } catch (IOException | RuntimeException e) {
                this.log.log(Level.SEVERE, "Partida " + r.matchId() + " sin apuntar en el diario: no contará", e);
                return;
            }
            this.ioNextSeq++;
            this.main.execute(() -> {
                synchronized (this) {
                    this.records.add(r);
                    this.stats.apply(r);
                }
                if (onCommitted != null) {
                    onCommitted.accept(r);
                }
            });
        });
    }

    public synchronized boolean ready() {
        return this.ready;
    }

    public synchronized String journalId() {
        return this.journalId;
    }

    public synchronized int size() {
        return this.records.size();
    }

    /** Las partidas con secuencia mayor que {@code seq}, en orden, como mucho {@code limit} (y {@link #MAX_PAGE}). */
    public synchronized List<MatchRecord> after(long seq, int limit) {
        int max = Math.max(1, Math.min(MAX_PAGE, limit));
        List<MatchRecord> out = new ArrayList<>();
        for (MatchRecord r : this.records) {
            if (r.seq() > seq) {
                out.add(r);
                if (out.size() >= max) {
                    break;
                }
            }
        }
        return out;
    }

    /** Lee las estadísticas de un jugador sin que cambien a media lectura ({@code null} si no tiene). */
    public synchronized <T> T withTotals(UUID id, Function<StatsBook.Totals, T> reader) {
        return reader.apply(this.stats.of(id));
    }
}
