package dev.two.slender.map;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;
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

    /** Lo mismo, sin los que no se ofrecen sueltos (las fases de una noche que no son mapas por su cuenta). */
    public static List<String> offered(List<String> builders, Collection<String> saved, Collection<String> hidden) {
        return ordered(builders, saved).stream().filter(id -> !hidden.contains(id)).toList();
    }

    /** Unos mapas sin tumbar el plugin: si su recurso está roto, se avisa y se sigue con los demás. */
    public static List<MapBuilder> safely(String what, Supplier<List<MapBuilder>> all, Logger log) {
        try {
            return all.get();
        } catch (RuntimeException e) {
            log.severe(what + " no se carga (" + e.getMessage() + "); el resto de mapas sigue.");
            return List.of();
        }
    }
}
