package dev.two.slender.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Quién le está hablando a cada uno (1.20): una sola voz cada vez, y la última que empieza calla a la otra. Puro. */
public final class Speech {
    /** @param until cuándo acaba de decirlo; lo que quede de eco ya no estorba (ticks) */
    private record Line(String tone, long until) {
    }

    private final Map<UUID, Line> lines = new HashMap<>();

    /** Empieza a decirle eso, y tarda esos ticks. Devuelve lo que le estaban diciendo, que hay que cortar. */
    public Optional<String> begin(UUID who, String tone, long now, long ticks) {
        Optional<String> before = this.end(who, now);
        this.lines.put(who, new Line(tone, now + ticks));
        return before;
    }

    /** Que se callen. Devuelve lo que le estaban diciendo, que hay que cortar. */
    public Optional<String> end(UUID who, long now) {
        return Optional.ofNullable(this.lines.remove(who)).filter(l -> now < l.until).map(Line::tone);
    }

    public boolean busy(UUID who, long now) {
        Line l = this.lines.get(who);
        return l != null && now < l.until;
    }
}
