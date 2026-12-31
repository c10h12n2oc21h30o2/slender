package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;

/** Dónde se despierta sin cabeza (1.21). Puro. */
public final class WakeSpots {
    /** Desde cuántos se mira si se ve la cabeza: cuesta. */
    private static final int LOOKS = 40;

    private WakeSpots() {
    }

    /**
     * @param escape huyendo: el más alejado de la salida, que despertar no sea un premio
     * @param fits   si se cabe y no es agua
     * @param sees   si desde ahí se ve la cabeza: mejor que no
     */
    public static Optional<WayOut.Cell> pick(List<WayOut.Cell> cells, boolean escape, Predicate<WayOut.Cell> fits, Predicate<WayOut.Cell> sees,
            Random rnd) {
        List<WayOut.Cell> order = new ArrayList<>(cells);
        Collections.shuffle(order, rnd);
        if (escape) {
            order.sort(Comparator.comparingDouble(WayOut.Cell::toExit).reversed());
            return order.stream().filter(fits).findFirst();
        }
        List<WayOut.Cell> fine = order.stream().filter(fits).limit(LOOKS).toList();
        return fine.stream().filter(sees.negate()).findFirst().or(() -> fine.stream().findFirst());
    }
}
