package dev.two.slender.night.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ItemSettingsTest {
    private static YamlConfiguration jarConfig() {
        var in = ItemSettingsTest.class.getClassLoader().getResourceAsStream("config.yml");
        return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    @Test
    void defaultsAreTheSpecNumbers() {
        ItemSettings s = ItemSettings.defaults();
        assertEquals(20, s.lumosRange(3));
        assertEquals(15, s.lumosAbsence(3));
        assertEquals(5, s.lumosAbsence(1));
        assertEquals(0.30, s.lumosStatic(), 1e-9);
        assertEquals(30, s.lumosWard());
        assertEquals(40, s.mapSeconds(3));
        assertEquals(1.25, s.mapStatic(), 1e-9);
        assertEquals(1.00, s.chocolateRelief(3), 1e-9);
        assertEquals(7, s.chocolateRadius(2));
        assertEquals(8, s.dustSeconds(1));
        assertEquals(6, s.dustRadius(3));
        assertEquals(10, s.dustSeparation());
        assertEquals(30, s.dustMemory());
        assertEquals(4, s.dustTooClose());
        assertEquals(20, s.capeSeconds());
        assertEquals(8, s.capeBreak());
        assertEquals(15, s.potionSeconds());
        assertEquals(10, s.potionEnd());
        assertEquals(3, s.chests());
        assertEquals(0.10, s.chestRare(), 1e-9);
        assertEquals(0.25, s.courage(2), 1e-9);
        assertEquals(20, s.wit(2));
        assertEquals(4, s.loyaltyRitual(2));
        assertEquals(80, s.loyaltyBattery(2));
        assertEquals(2, s.cunning(1));
        assertEquals(4, s.levelsPerStep());
        assertEquals(0.25, s.powerAggression(), 1e-9);
        assertEquals(0.02, s.powerStatic(), 1e-9);
    }

    @Test
    void jarConfigMatchesDefaults() {
        assertEquals(ItemSettings.defaults(), ItemSettings.from(jarConfig().getConfigurationSection("noche")));
    }

    @Test
    void levelsAreClampedAndShortListsFallBack() {
        ItemSettings s = ItemSettings.defaults();
        assertEquals(20, s.lumosRange(9));
        assertEquals(12, s.lumosRange(0));
        assertEquals(0.15, s.courage(-1), 1e-9);
        YamlConfiguration y = new YamlConfiguration();
        y.set("objetos.lumos.alcance", java.util.List.of(10.0));
        y.set("objetos.baules", 5);
        ItemSettings c = ItemSettings.from(y);
        assertEquals(20, c.lumosRange(3), "lista corta: valores por defecto");
        assertEquals(5, c.chests());
        assertEquals(ItemSettings.defaults(), ItemSettings.from(null));
    }
}
