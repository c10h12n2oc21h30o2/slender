package dev.two.slender.map;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public final class MapCatalog {
    private MapCatalog() {
    }

    public static List<String> ordered(List<String> lines, Collection<String> lines2) {
        ArrayList<String> out = new ArrayList<>(lines);
        Stream<String> sorted = lines2.stream().filter((text) -> {
            return !lines.contains(text);
        }).sorted();
        Objects.requireNonNull(out);
        sorted.forEach(out::add);
        return out;
    }
}
