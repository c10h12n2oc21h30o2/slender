package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.TitleFit;
import dev.two.slender.map.builders.hogwarts.HogwartsBuilder;
import dev.two.slender.map.builders.hogwarts.HogwartsSections;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class NightSettingsTest {
    private static YamlConfiguration jarConfig() {
        var in = NightSettingsTest.class.getClassLoader().getResourceAsStream("config.yml");
        assertNotNull(in);
        return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    @Test
    void defaultsFromSpec() {
        NightSettings d = NightSettings.defaults();
        assertEquals(List.of(3, 4, 5, 5, 6, 7, 8), d.pagesBase());
        assertEquals(0.75, d.playerFactor().floorEntry(1).getValue());
        assertEquals(1.0, d.playerFactor().floorEntry(3).getValue());
        assertEquals(1.25, d.playerFactor().floorEntry(5).getValue());
        assertEquals(1.5, d.playerFactor().floorEntry(9).getValue());
        assertEquals(2, d.pagesMin());
        assertEquals(12, d.pagesMax());
        assertEquals(240, d.timeBase());
        assertEquals(90, d.timePerPage());
        assertEquals(2, d.candlesStart());
        assertEquals(4, d.candlesMax());
        assertEquals(8.0, d.altar().seconds());
        assertEquals(3.5, d.chase().speed());
        assertEquals(1.2, d.snitch().catchDist());
        assertEquals(java.util.Map.of("hw_torres", 1.1), d.timeScale());
        assertEquals(new NightSettings.Headless(30, 18, 32), d.headless());
        assertEquals(new NightSettings.Lookalike(120, 0.03, 22, 4, 2, 30, 30), d.lookalike());
    }

    /** 1.21: se puede quitar, y unas distancias al revés no dejan la fase sin sitio donde despertar. */
    @Test
    void headlessFromConfig() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("sin-cabeza.segundos", 0);
        assertFalse(NightSettings.from(y).headless().on());
        assertTrue(NightSettings.defaults().headless().on());
        y.set("sin-cabeza.segundos", 45);
        y.set("sin-cabeza.cerca", 40);
        y.set("sin-cabeza.lejos", 10);
        NightSettings.Headless h = NightSettings.from(y).headless();
        assertTrue(NightSettings.defaults().lookalike().on());
        y.set("doble.prob", 0);
        assertFalse(NightSettings.from(y).lookalike().on());
        assertEquals(45, h.seconds());
        assertTrue(h.on() && h.near() == 10 && h.far() == 40, "" + h);
    }

    /** escala-tiempo del config: la lista entera; lo que no sea un número positivo se ignora. */
    @Test
    void timeScaleFromConfig() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("escala-tiempo.hw_terrenos", 2.0);
        y.set("escala-tiempo.hw_aulas", 1.2);
        y.set("escala-tiempo.hw_patio", -1);
        y.set("escala-tiempo.hw_comedor", "mucho");
        assertEquals(java.util.Map.of("hw_terrenos", 2.0, "hw_aulas", 1.2), NightSettings.from(y).timeScale());
    }

    @Test
    void missingKeysFallBackToDefaults() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("noche.velas-inicio", 3);
        y.set("noche.caldero.segundos", 5);
        NightSettings s = NightSettings.from(y.getConfigurationSection("noche"));
        assertEquals(3, s.candlesStart());
        assertEquals(5.0, s.altar().seconds());
        assertEquals(60.0, s.altar().cooldown());
        assertEquals(NightSettings.defaults().pagesBase(), s.pagesBase());
        assertEquals(NightSettings.defaults(), NightSettings.from(null));
    }

    @Test
    void jarConfigMatchesDefaults() {
        assertEquals(NightSettings.defaults(), NightSettings.from(jarConfig().getConfigurationSection("noche")));
    }

    @Test
    void nightMessagesExist() {
        YamlConfiguration y = jarConfig();
        List<String> keys = List.of("noche-premisa", "noche-diario-1", "noche-diario-2", "noche-diario-3", "noche-diario-4",
                "noche-diario-5", "noche-diario-6", "noche-diario-7", "noche-final-bueno", "noche-final-malo",
                "noche-fase-numero", "noche-fase-lugar", "noche-menu-titulo", "noche-menu-nueva", "noche-menu-continuar", "noche-menu-unirse",
                "noche-ocupada", "noche-sin-hogwarts", "noche-esperando", "noche-listos", "noche-vela-gastada",
                "noche-velas", "noche-fase-ganada", "noche-fase-perdida", "noche-te-oigo", "noche-cabeza-robada",
                "noche-cabeza", "noche-ritual", "noche-revivido", "noche-mision-norris", "noche-mision-cromos",
                "noche-mision-braseros", "noche-mision-hecha", "noche-mision-fallida", "noche-snitch", "noche-perdido",
                "noche-estado", "noche-sin-cabeza", "noche-sin-cabeza-rastro", "noche-sin-cabeza-no",
                "noche-cabeza-puesta", "noche-cabeza-tarde", "noche-doble", "noche-doble-barra");
        for (String k : keys) {
            assertNotNull(y.getString("messages." + k), "falta messages." + k);
        }
    }

    /** En una sola línea, el título de la fase salía cortado por los lados (1.21). */
    @Test
    void thePhaseTitleFitsOnTheScreen() {
        YamlConfiguration y = jarConfig();
        assertTrue(TitleFit.big(shown(y, "noche-fase-numero").replace("{n}", "7")));
        for (HogwartsSections.Section s : HogwartsSections.resource()) {
            String where = shown(y, "noche-fase-lugar").replace("{name}", new HogwartsBuilder(s).displayName());
            assertTrue(where.contains(s.name()) && TitleFit.small(where), where);
        }
    }

    private static String shown(YamlConfiguration y, String key) {
        return y.getString("messages." + key, "").replaceAll("<[^>]+>", "");
    }

    /** Pendiente 6: un factor-jugadores mal escrito no rompe el arranque y siempre hay factor para 1 jugador. */
    @Test
    void badPlayerFactorKeysAreSkipped() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("factor-jugadores.dos", 1.0);
        y.set("factor-jugadores.3", 1.2);
        y.set("max-miembros", 6);
        NightSettings s = NightSettings.from(y);
        org.junit.jupiter.api.Assertions.assertFalse(s.playerFactor().containsKey(2));
        org.junit.jupiter.api.Assertions.assertEquals(1.2, s.playerFactor().floorEntry(1).getValue(), 1e-9);
        org.junit.jupiter.api.Assertions.assertEquals(6, s.maxMembers());
        org.junit.jupiter.api.Assertions.assertEquals(8, NightSettings.defaults().maxMembers());
        YamlConfiguration bad = new YamlConfiguration();
        bad.set("factor-jugadores.uno", 2.0);
        org.junit.jupiter.api.Assertions.assertEquals(0.75, NightSettings.from(bad).playerFactor().floorEntry(1).getValue(), 1e-9);
    }
}
