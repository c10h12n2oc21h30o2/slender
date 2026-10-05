package dev.two.slender.night.items;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** El Sombrero Seleccionador: al azar entre las casas libres; si no quedan, entre las menos repetidas (spec B §4.1). */
public final class SortingHat {
    private SortingHat() {
    }

    public static House assign(Collection<House> taken, Random r) {
        Map<House, Integer> count = new EnumMap<>(House.class);
        for (House h : House.values()) {
            count.put(h, 0);
        }
        for (House h : taken) {
            count.merge(h, 1, Integer::sum);
        }
        int min = count.values().stream().mapToInt(Integer::intValue).min().orElse(0);
        List<House> pick = new ArrayList<>();
        count.forEach((h, n) -> {
            if (n == min) {
                pick.add(h);
            }
        });
        return pick.get(r.nextInt(pick.size()));
    }
}
