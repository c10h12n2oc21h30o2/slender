package dev.two.slender.logic;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class EscapeLedger {
    private final Set<UUID> escaped = new HashSet<>();

    public void escaped(UUID id) {
        this.escaped.add(id);
    }

    public boolean hasEscaped(UUID id) {
        return this.escaped.contains(id);
    }

    public boolean anyEscaped() {
        return !this.escaped.isEmpty();
    }

    public int count() {
        return this.escaped.size();
    }

    public void clear() {
        this.escaped.clear();
    }
}
