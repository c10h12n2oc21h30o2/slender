package dev.two.slender.map;

import java.util.Set;
import java.util.regex.Pattern;

public final class MapIds {
    private static final Pattern SLUG = Pattern.compile("[a-z0-9_]{2,20}");
    private static final Set<String> RESERVED = Set.of("all", "vestibulo", "list", "create", "hogwarts", "noche", "garita");

    private MapIds() {
    }

    public static boolean valid(String id) {
        return id != null && SLUG.matcher(id).matches() && !RESERVED.contains(id);
    }
}
