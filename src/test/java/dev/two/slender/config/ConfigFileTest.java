package dev.two.slender.config;

import dev.two.slender.logic.Mist;
import dev.two.slender.logic.SoloRules;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import static org.junit.jupiter.api.Assertions.*;

class ConfigFileTest {
    private YamlConfiguration load() {
        var in = getClass().getClassLoader().getResourceAsStream("config.yml");
        assertNotNull(in, "config.yml en el classpath");
        return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    @Test
    void defaultsMatchSpec() {
        SlenderConfig c = new SlenderConfig(load());
        assertEquals("slender", c.world);
        assertEquals(8, c.pages);
        assertEquals(1, c.minPlayers("coop"));
        assertEquals(8, c.maxPlayers("coop"));
        assertEquals(3, c.minPlayers("asim"));
        assertEquals(9, c.maxPlayers("asim"));
        assertEquals(1200, c.timeLimit("coop"));
        assertEquals(840, c.timeLimit("asim"));
        assertEquals(90, c.escapeSeconds);
        assertEquals(1800, dev.two.slender.logic.TimeRules.scaled(c.timeLimit("coop"), 1, c.timeByPlayers), "solo: 30 min");
        assertEquals(1200, dev.two.slender.logic.TimeRules.scaled(c.timeLimit("coop"), 5, c.timeByPlayers));
        assertEquals(2000, c.buildMaxBlocksPerTick);
        assertEquals(15, c.buildMaxMsPerTick);
        assertTrue(c.pagePhrases.size() >= 8);
        assertTrue(c.escapeHint, "pista de la salida en la huida, puesta por defecto");
        assertEquals(120, c.pageHintSeconds, "pista de la página perdida a los 2 min");
        assertFalse(c.permanentDarkness, "1.15: sin el efecto Oscuridad puesto toda la partida");
        assertEquals(8, c.ambientLight, "1.15: luz tenue en Hogwarts");
    }

    /**
     * 1.20.1: al actualizar, en el primer arranque el archivo aún no tiene lo nuevo y solo está en el config del jar, que va detrás.
     * Tiene que leerse lo mismo que en los siguientes (en la 1.20.0, la dirección del paquete salía vacía hasta recargar).
     */
    @Test
    void firstStartAfterUpdatingReadsWhatTheJarBrings() throws IllegalAccessException {
        YamlConfiguration old = new YamlConfiguration();
        old.setDefaults(load());
        old.options().copyDefaults(true); // como lo deja el plugin al cargarlo
        SlenderConfig first = new SlenderConfig(old);
        SlenderConfig then = new SlenderConfig(load());
        List<String> other = new ArrayList<>();
        for (Field f : SlenderConfig.class.getDeclaredFields()) {
            f.setAccessible(true);
            if (!Objects.equals(f.get(then), f.get(first))) {
                other.add(f.getName() + ": " + f.get(first) + " en vez de " + f.get(then));
            }
        }
        assertEquals(List.of(), other);
    }

    /** Avisos del límite de Terrenos: en el agua el lago, en tierra la niebla (1.12). */
    @Test
    void limitMessagesExist() {
        YamlConfiguration y = load();
        for (String k : List.of("lago-aviso", "lago-orilla", "niebla-aviso", "niebla-vuelta", "libro-uso", "libro-dado",
                "libro-sin-jugador")) {
            assertNotNull(y.getString("messages." + k), "falta messages." + k);
        }
    }

    /** 1.19: el ambiente de cada mapa, puesto; y cada cosa se puede quitar. */
    @Test
    void ambienceIsOnByDefault() {
        for (YamlConfiguration y : List.of(load(), new YamlConfiguration())) {
            SlenderConfig c = new SlenderConfig(y);
            assertTrue(c.dusk && c.lampsGoOut && c.doorsMove && c.soundBed && c.ownScares);
            assertEquals(Mist.NORMAL, c.mist);
            assertEquals(5, c.rescueSeconds, 1e-9);
        }
        YamlConfiguration off = load();
        for (String k : List.of("hora", "luces", "puertas", "fondo", "susto-propio")) {
            assertTrue(off.isSet("ambiente." + k), "a la vista en el config.yml: " + k);
            off.set("ambiente." + k, false);
        }
        off.set("ambiente.niebla", "Mucha");
        off.set("ambiente.rescate-segundos", 0);
        SlenderConfig c = new SlenderConfig(off);
        assertFalse(c.dusk || c.lampsGoOut || c.doorsMove || c.soundBed || c.ownScares);
        assertEquals(Mist.MUCHA, c.mist);
        assertEquals(0, c.rescueSeconds, 1e-9);
        off.set("ambiente.rescate-segundos", 1);
        assertEquals(3, new SlenderConfig(off).rescueSeconds, 1e-9, "menos de 3 s sacaría a quien solo pasa");
        assertNotNull(load().getString("messages.rescate"));
    }

    /** 1.18: la figura y la nieve, puestas; y se pueden quitar. */
    @Test
    void figureAndSnowAreOnByDefault() {
        for (YamlConfiguration y : List.of(load(), new YamlConfiguration())) {
            assertTrue(new SlenderConfig(y).slenderFigure);
            assertTrue(new SlenderConfig(y).staticSnow);
        }
        YamlConfiguration off = load();
        off.set("slender.figura", false);
        off.set("static.nieve", false);
        assertFalse(new SlenderConfig(off).slenderFigure);
        assertFalse(new SlenderConfig(off).staticSnow);
        assertTrue(load().isSet("slender.figura") && load().isSet("static.nieve"), "a la vista en el config.yml");
    }

    /** 1.17: cada cuánto se enfada Slender si nadie coge páginas. */
    @Test
    void angerStepDefaults() {
        for (YamlConfiguration y : List.of(load(), new YamlConfiguration())) {
            assertEquals(90, new SlenderConfig(y).angerSeconds, 1e-9);
            assertEquals(125, new SlenderConfig(y).night.angerSeconds(), 1e-9);
        }
        YamlConfiguration bad = load();
        bad.set("game.anger-seconds", 0);
        assertTrue(new SlenderConfig(bad).angerSeconds >= 10, "un 0 no puede enfadarlo del todo al instante");
    }

    @Test
    void escapeHintCanBeTurnedOff() {
        YamlConfiguration y = load();
        y.set("game.escape-hint", false);
        assertFalse(new SlenderConfig(y).escapeHint);
        y.set("game.escape-hint", null);
        assertTrue(new SlenderConfig(y).escapeHint, "sin la clave: puesta");
    }

    /** 1.13: reglas de quien juega solo, y la flecha a la salida. */
    @Test
    void soloRulesAndExitArrowDefaults() {
        SoloRules want = new SoloRules(0.5, false, 8, 6.0, 3.0);
        assertEquals(want, new SlenderConfig(load()).solo);
        assertEquals(want, new SlenderConfig(new YamlConfiguration()).solo, "sin las claves, lo mismo");
        SoloRules two = new SoloRules(0.75, false, 4, 8.0, 5.0);
        assertEquals(two, new SlenderConfig(load()).duo);
        assertEquals(two, new SlenderConfig(new YamlConfiguration()).duo, "sin las claves, lo mismo");
        assertTrue(new SlenderConfig(load()).roundCorners && new SlenderConfig(new YamlConfiguration()).roundCorners);
        YamlConfiguration y = load();
        for (String k : List.of("salida-flecha", "salida-abajo", "salida-arriba")) {
            assertNotNull(y.getString("messages." + k), "falta messages." + k);
        }
    }

    @Test
    void everyMessageKeyUsedInCodeExists() {
        YamlConfiguration y = load();
        List<String> keys = List.of("prefix", "no-permission", "players-only", "unknown-map", "map-not-built",
            "already-in-game", "not-in-game", "game-running", "game-full", "mode-forced", "joined", "left",
            "player-joined", "player-left", "countdown", "countdown-cancelled", "start-coop", "start-asim-survivor",
            "start-asim-slender", "page-collected", "page-title", "escape-start", "escaped", "died",
            "win-survivors", "win-slender", "lose-coop", "time-up", "build-start", "build-progress", "build-done",
            "build-busy", "build-game-running", "reload-done", "list-header", "list-line", "stop-done",
            "bossbar-waiting", "bossbar-countdown", "bossbar-playing", "bossbar-escape", "actionbar-survivor",
            "actionbar-slender", "frozen", "cooldown", "teleport-fail", "no-target", "fake-page", "menu-title",
            "mode-title", "state-waiting", "state-running", "state-not-built", "battery-picked", "battery-dead",
            "item-flashlight", "item-teleport", "item-whisper", "item-apparition", "item-blackout", "item-page",
            "item-battery", "mode-coop", "mode-asim", "slender-left", "spectating", "usage", "tp-done", "start-forced",
            "not-enough-players", "static-glitch", "result-escaped", "result-dead");
        for (String k : keys) assertNotNull(y.getString("messages." + k), "falta messages." + k);
    }

    /** Los textos que se piden por su nombre en cualquier parte del código, sin tener que apuntarlos aquí (1.22). */
    @Test
    void everyLiteralMessageKeyExists() throws java.io.IOException {
        YamlConfiguration y = load();
        java.util.regex.Pattern use = java.util.regex.Pattern.compile(
                "(?:msg|msg\\(\\))\\.(?:send\\([\\w.()]+, |(?:get|raw|fill|prefixed)\\()\"([a-z0-9_-]+)\"(?=[,)])");
        java.util.Set<String> missing = new java.util.TreeSet<>();
        int seen = 0;
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(java.nio.file.Path.of("src/main/java"))) {
            for (java.nio.file.Path f : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                java.util.regex.Matcher m = use.matcher(java.nio.file.Files.readString(f));
                while (m.find()) {
                    seen++;
                    if (y.getString("messages." + m.group(1)) == null) {
                        missing.add(m.group(1) + " (" + f.getFileName() + ")");
                    }
                }
            }
        }
        assertTrue(seen > 150, "solo " + seen);
        assertEquals(java.util.Set.of(), missing);
    }
}
