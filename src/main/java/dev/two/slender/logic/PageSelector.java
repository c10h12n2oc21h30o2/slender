package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public final class PageSelector {
    private PageSelector() {
    }

    public static <T> List<T> choose(List<T> spots, int howMany, Random random) {
        ArrayList out = new ArrayList<>(spots);
        Collections.shuffle(out, random);
        return List.copyOf(out.subList(0, Math.min(howMany, out.size())));
    }
}
