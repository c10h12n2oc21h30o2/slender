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

    /** 1.15: más tiempo y la pila dura más; lo que el admin haya cambiado a mano se queda como está. */
    @Test
    void timesAndBatteryOfBeforeAreRaised() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("config-version", 4);
        y.set("game.coop.time-limit-seconds", 900);
        y.set("game.asim.time-limit-seconds", 600);
        y.set("game.escape-seconds", 60);
        y.set("noche.tiempo-base", 180);
        y.set("noche.tiempo-por-pagina", 60);
        y.set("flashlight.battery-drain-per-second", 0.2);
        assertTrue(ConfigMigration.migrate(y));
        assertEquals(1200, y.getInt("game.coop.time-limit-seconds"));
        assertEquals(840, y.getInt("game.asim.time-limit-seconds"));
        assertEquals(90, y.getInt("game.escape-seconds"));
        assertEquals(240, y.getInt("noche.tiempo-base"));
        assertEquals(90, y.getInt("noche.tiempo-por-pagina"));
        assertEquals(0.15, y.getDouble("flashlight.battery-drain-per-second"), 1e-9);

        YamlConfiguration own = new YamlConfiguration();
        own.set("config-version", 4);
        own.set("game.coop.time-limit-seconds", 1000);
        own.set("noche.tiempo-base", 300);
        ConfigMigration.migrate(own);
        assertEquals(1000, own.getInt("game.coop.time-limit-seconds"), "lo puesto a mano se respeta");
        assertEquals(300, own.getInt("noche.tiempo-base"), "lo puesto a mano se respeta");
    }

    /** 1.23: las ayudas de las órdenes que han cambiado se ponen al día; un config guardado se las quedaría viejas para siempre. */
    @Test
    void oldHelpTextsGiveWayToTheNewOnes() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("config-version", 5);
        y.set("messages.libro-uso", "<gray>Uso: <white>/slender libro guia|noche [jugador]</white></gray>");
        y.set("messages.noche-uso", "<gray>Uso: <white>/slender noche estado | terminar | fase N</white> (N de 1 a 7; solo con la noche esperando en la sala)</gray>");
        y.set("messages.usage", "<gray>Uso: <white>/slender [join <mapa> [coop|asim] | leave | list]</white></gray>");
        assertTrue(ConfigMigration.migrate(y));
        for (String key : new String[]{"libro-uso", "noche-uso", "usage"}) {
            assertFalse(y.contains("messages." + key), key + ": se queda el texto viejo");
        }

        YamlConfiguration own = new YamlConfiguration();
        own.set("config-version", 5);
        own.set("messages.libro-uso", "Pide el libro a Two");
        ConfigMigration.migrate(own);
        assertEquals("Pide el libro a Two", own.getString("messages.libro-uso"), "lo escrito a mano se respeta");
    }

    @Test
    void jarConfigIsAtTheCurrentVersion() {
        var in = getClass().getClassLoader().getResourceAsStream("config.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        assertEquals(ConfigMigration.VERSION, y.getInt("config-version"));
    }
}
