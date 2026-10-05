package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LoadoutTest {
    @Test
    void startsAtLevelOne() {
        Loadout l = new Loadout(House.RAVENCLAW);
        assertEquals(House.RAVENCLAW, l.house());
        assertEquals(1, l.itemLevel());
        assertEquals(1, l.passiveLevel());
        assertTrue(l.found().isEmpty());
        assertEquals(0, l.charges());
    }

    @Test
    void levelsAreCapped() {
        Loadout l = new Loadout(House.GRYFFINDOR);
        assertTrue(l.upgradeItem());
        assertTrue(l.upgradeItem());
        assertFalse(l.upgradeItem());
        assertEquals(3, l.itemLevel());
        assertTrue(l.upgradePassive());
        assertFalse(l.upgradePassive());
        assertEquals(2, l.passiveLevel());
    }

    @Test
    void atMostTwoFound() {
        Loadout l = new Loadout(House.SLYTHERIN);
        assertTrue(l.addFound(new FoundItem(ItemType.CAPA, 1)));
        assertTrue(l.addFound(new FoundItem(ItemType.MAPA, 2)));
        assertFalse(l.addFound(new FoundItem(ItemType.VARITA, 2)));
        assertEquals(Loadout.MAX_FOUND, l.found().size());
        assertTrue(l.removeFound(0));
        assertEquals(List.of(new FoundItem(ItemType.MAPA, 2)), l.found());
        assertFalse(l.removeFound(3));
    }

    @Test
    void chargesRechargeEachPhase() {
        Loadout l = new Loadout(House.HUFFLEPUFF);
        l.addExtraCharge();
        l.recharge(1);
        assertEquals(3, l.charges());
        assertEquals(0, l.extraCharges());
        assertTrue(l.useCharge());
        assertTrue(l.useCharge());
        assertTrue(l.useCharge());
        assertFalse(l.useCharge());
        l.recharge(0);
        assertEquals(1, l.charges());
    }

    @Test
    void copyIsIndependent() {
        Loadout l = new Loadout(House.GRYFFINDOR);
        l.offer(List.of(RewardCard.UPGRADE_ITEM, RewardCard.RARE, RewardCard.FROGS));
        Loadout c = l.copy();
        c.upgradeItem();
        c.addFound(new FoundItem(ItemType.CAPA, 1));
        c.clearCards();
        c.addExtraCharge();
        assertEquals(1, l.itemLevel());
        assertTrue(l.found().isEmpty());
        assertEquals(3, l.pendingCards().size());
        assertEquals(0, l.extraCharges());
    }
}
