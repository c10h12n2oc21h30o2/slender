package dev.two.slender.night.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Las 3 cartas de un jugador al ganar una fase y aplicar la elegida (spec B §7.3). */
public final class RewardCards {
    private RewardCards() {
    }

    public static List<RewardCard> draw(Loadout l) {
        List<RewardCard> out = new ArrayList<>();
        boolean room = l.found().size() < Loadout.MAX_FOUND;
        if (l.itemLevel() < Loadout.MAX_ITEM) {
            out.add(RewardCard.UPGRADE_ITEM);
        }
        if (l.passiveLevel() < Loadout.MAX_PASSIVE) {
            out.add(RewardCard.UPGRADE_PASSIVE);
        }
        if (room) {
            out.add(RewardCard.RARE);
            out.add(RewardCard.OTHER_ITEM);
        }
        while (out.size() < 3) {
            out.add(RewardCard.FROGS);
        }
        return List.copyOf(out.subList(0, 3));
    }

    /** Aplica la carta, limpia las pendientes y devuelve el objeto guardado si la carta da uno. */
    public static Optional<FoundItem> apply(Loadout l, RewardCard c, Random r) {
        l.clearCards();
        switch (c) {
            case UPGRADE_ITEM -> l.upgradeItem();
            case UPGRADE_PASSIVE -> l.upgradePassive();
            case FROGS -> l.addExtraCharge();
            case RARE, OTHER_ITEM -> {
                FoundItem f = c == RewardCard.RARE ? ChestLoot.rare(r) : ChestLoot.otherHouse(l.house(), r);
                return l.addFound(f) ? Optional.of(f) : Optional.empty();
            }
        }
        return Optional.empty();
    }
}
