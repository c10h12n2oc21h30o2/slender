package dev.two.slender.logic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Los trozos de mapa que le acaban de llegar a cada jugador (1.19). El cliente coloca los bloques de un trozo al momento,
 * pero su luz la aplica más tarde, en cola: lo que se le cambie entre medias queda bien puesto y mal alumbrado. Por eso
 * cada trozo se repasa un rato después. Puro.
 */
public final class FreshChunks {
    /** Lo que se espera a que el cliente haya puesto la luz del trozo. */
    public static final int SETTLE = 40;

    public record Chunk(int x, int z) {
    }

    private record Sent(Chunk chunk, long tick) {
    }

    private final Map<UUID, Deque<Sent>> sent = new HashMap<>();

    public void sent(UUID who, int x, int z, long tick) {
        this.sent.computeIfAbsent(who, k -> new ArrayDeque<>()).add(new Sent(new Chunk(x, z), tick));
    }

    /** Los que ya toca repasar; cada uno sale una vez. */
    public List<Chunk> due(UUID who, long tick) {
        Deque<Sent> mine = this.sent.get(who);
        List<Chunk> out = new ArrayList<>();
        while (mine != null && !mine.isEmpty() && tick - mine.peek().tick() >= SETTLE) {
            out.add(mine.poll().chunk());
        }
        return out;
    }

    public void forget(UUID who) {
        this.sent.remove(who);
    }
}
