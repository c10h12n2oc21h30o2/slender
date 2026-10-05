package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PassivesTest {
    private final ItemSettings s = ItemSettings.defaults();

    private static Loadout at(House h, int passive) {
        Loadout l = new Loadout(h);
        l.setLevels(1, passive);
        return l;
    }

    @Test
    void eachHouse() {
        assertEquals(0.75, Passives.staticRate(at(House.GRYFFINDOR, 2), this.s), 1e-9);
        assertEquals(0.85, Passives.staticRate(at(House.GRYFFINDOR, 1), this.s), 1e-9);
        assertEquals(1.0, Passives.staticRate(at(House.RAVENCLAW, 2), this.s), 1e-9);
        assertEquals(2, Passives.sprintBonus(at(House.SLYTHERIN, 1), this.s), 1e-9);
        assertEquals(0, Passives.sprintBonus(at(House.HUFFLEPUFF, 2), this.s), 1e-9);
        assertEquals(4, Passives.ritualSeconds(at(House.HUFFLEPUFF, 2), 8, this.s), 1e-9);
        assertEquals(8, Passives.ritualSeconds(at(House.GRYFFINDOR, 2), 8, this.s), 1e-9);
        assertEquals(80, Passives.reviveBattery(at(House.HUFFLEPUFF, 2), 50, this.s), 1e-9);
        assertEquals(50, Passives.reviveBattery(null, 50, this.s), 1e-9);
        assertEquals(12, Passives.sparkles(at(House.RAVENCLAW, 1), this.s, false), 1e-9);
        assertEquals(20, Passives.sparkles(at(House.RAVENCLAW, 2), this.s, true), 1e-9);
        assertEquals(12, Passives.sparkles(at(House.GRYFFINDOR, 1), this.s, true), 1e-9);
        assertEquals(0, Passives.sparkles(at(House.GRYFFINDOR, 1), this.s, false), 1e-9);
    }
}
