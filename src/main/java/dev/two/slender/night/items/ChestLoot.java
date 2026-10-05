package dev.two.slender.night.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Botín de un baúl (spec B §7.2): a veces un raro; si no, el kit de otra casa a nivel 2. */
public final class ChestLoot {
    private ChestLoot() {
    }

    public static FoundItem roll(House house, double rareChance, Random r) {
        return r.nextDouble() < rareChance ? rare(r) : otherHouse(house, r);
    }

    public static FoundItem rare(Random r) {
        return new FoundItem(r.nextBoolean() ? ItemType.CAPA : ItemType.POCION, 1);
    }

    public static FoundItem otherHouse(House house, Random r) {
        List<House> others = new ArrayList<>(List.of(House.values()));
        others.remove(house);
        return new FoundItem(others.get(r.nextInt(others.size())).kit(), 2);
    }
}
