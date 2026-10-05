package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class GroupPowerTest {
    private static Loadout maxed(House h) {
        Loadout l = new Loadout(h);
        l.upgradeItem();
        l.upgradeItem();
        l.upgradePassive();
        return l;
    }

    @Test
    void specExample() {
        List<Loadout> three = List.of(maxed(House.GRYFFINDOR), maxed(House.RAVENCLAW), maxed(House.SLYTHERIN));
        int steps = GroupPower.steps(three, 4);
        assertEquals(2, steps);
        assertEquals(0.5, GroupPower.aggression(steps, 0.25), 1e-9);
        assertEquals(1.04, GroupPower.staticFactor(steps, 0.02), 1e-9);
    }

    @Test
    void newPlayersAddNothing() {
        assertEquals(0, GroupPower.steps(List.of(new Loadout(House.GRYFFINDOR), new Loadout(House.HUFFLEPUFF)), 4));
        assertEquals(0, GroupPower.aggression(0, 0.25), 1e-9);
        assertEquals(1.0, GroupPower.staticFactor(0, 0.02), 1e-9);
    }
}
