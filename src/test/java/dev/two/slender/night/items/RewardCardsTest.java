package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RewardCardsTest {
    @Test
    void newPlayerGetsTheFirstThree() {
        assertEquals(List.of(RewardCard.UPGRADE_ITEM, RewardCard.UPGRADE_PASSIVE, RewardCard.RARE),
                RewardCards.draw(new Loadout(House.HUFFLEPUFF)));
    }

    @Test
    void skipsWhatDoesNotApply() {
        Loadout l = new Loadout(House.HUFFLEPUFF);
        l.upgradeItem();
        l.upgradeItem();
        assertEquals(List.of(RewardCard.UPGRADE_PASSIVE, RewardCard.RARE, RewardCard.OTHER_ITEM), RewardCards.draw(l));
        l.upgradePassive();
        l.addFound(new FoundItem(ItemType.CAPA, 1));
        l.addFound(new FoundItem(ItemType.POCION, 1));
        assertEquals(List.of(RewardCard.FROGS, RewardCard.FROGS, RewardCard.FROGS), RewardCards.draw(l));
    }

    @Test
    void applyEachCard() {
        Random r = new Random(5);
        Loadout l = new Loadout(House.SLYTHERIN);
        l.offer(RewardCards.draw(l));
        assertEquals(Optional.empty(), RewardCards.apply(l, RewardCard.UPGRADE_ITEM, r));
        assertEquals(2, l.itemLevel());
        assertTrue(l.pendingCards().isEmpty());
        RewardCards.apply(l, RewardCard.FROGS, r);
        assertEquals(1, l.extraCharges());
        Optional<FoundItem> rare = RewardCards.apply(l, RewardCard.RARE, r);
        assertTrue(rare.isPresent() && rare.get().type().rare());
        assertEquals(List.of(rare.get()), l.found());
        Optional<FoundItem> other = RewardCards.apply(l, RewardCard.OTHER_ITEM, r);
        assertTrue(other.isPresent() && !other.get().type().rare() && other.get().type() != ItemType.POLVO);
        assertEquals(2, other.get().level());
        RewardCards.apply(l, RewardCard.UPGRADE_PASSIVE, r);
        assertEquals(2, l.passiveLevel());
    }
}
