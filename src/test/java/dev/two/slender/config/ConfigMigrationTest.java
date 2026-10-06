package dev.two.slender.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigMigrationTest {
    /** 1.12: Terrenos está limitado; la escala ×1,8 que dejó la 1.11 en el config se quita (la puesta a mano, no). */
    @Test
    void terrenosTimeScaleOfOneElevenIsRemoved() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("config-version", 3);
        y.set("noche.escala-tiempo.hw_terrenos", 1.8);
        y.set("noche.escala-tiempo.hw_torres", 1.1);
        assertTrue(ConfigMigration.migrate(y));
        assertFalse(y.contains("noche.escala-tiempo.hw_terrenos"));
        assertEquals(1.1, y.getDouble("noche.escala-tiempo.hw_torres"), 1e-9);
        assertEquals(ConfigMigration.VERSION, y.getInt("config-version"));
        assertFalse(ConfigMigration.migrate(y), "una sola vez");

        YamlConfiguration own = new YamlConfiguration();
        own.set("config-version", 3);
        own.set("noche.escala-tiempo.hw_terrenos", 2.5);
        ConfigMigration.migrate(own);
        assertEquals(2.5, own.getDouble("noche.escala-tiempo.hw_terrenos"), 1e-9, "la puesta a mano se respeta");
    }

    @Test
    void jarConfigIsAtTheCurrentVersion() {
        var in = getClass().getClassLoader().getResourceAsStream("config.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        assertEquals(ConfigMigration.VERSION, y.getInt("config-version"));
    }
}
