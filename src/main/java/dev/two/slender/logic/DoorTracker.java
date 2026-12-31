package dev.two.slender.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DoorTracker {
    private final Map<UUID, String> current = new HashMap<>();

    public String update(UUID id, String text) {
        if (text == null) {
            this.current.remove(id);
            return null;
        } else {
            String text2 = this.current.put(id, text);
            return text.equals(text2) ? null : text;
        }
    }

    public void forget(UUID id) {
        this.current.remove(id);
    }
}
