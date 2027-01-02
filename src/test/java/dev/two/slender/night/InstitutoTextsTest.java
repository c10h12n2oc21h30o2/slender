package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.config.Msg;
import dev.two.slender.map.builders.instituto.InstitutoSections;
import dev.two.slender.night.items.House;
import dev.two.slender.night.items.ItemType;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Lo que se lee en la noche del instituto: ni una palabra de Hogwarts, y todo cabe en su cartel. */
class InstitutoTextsTest {
    private static final String PREFIX = NightStory.INSTITUTO.texts();
    private static final ConfigurationSection ALL = YamlConfiguration.loadConfiguration(new InputStreamReader(
            InstitutoTextsTest.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)).getConfigurationSection("messages");
    private static final Msg MSG = new Msg(ALL).under(PREFIX);
    /** Lo que solo existe en Hogwarts. */
    private static final Pattern THERE = Pattern.compile("(?iu)\\b(hogwarts|filch|norris|sombrero|seleccionador|gryffindor|ravenclaw|hufflepuff|slytherin|varitas?|lumos|merodeador|chocolate|peruano"
            + "|capa|poci[oó]n|multijugos|ranas?|cromos?|snitch|castillo|expreso|casas?|braseros?|menesteres|armaduras?|gram[oó]fono|puerta 8|8\\.ª)\\b");
    private static final Pattern HOLE = Pattern.compile("\\{\\w+}");

    /** Las claves de los textos que salen durante una noche. */
    private static Set<String> keys() {
        Set<String> out = new TreeSet<>();
        for (String k : ALL.getKeys(false)) {
            // los dos últimos diarios son de fases que aquí no hay; lo de administrar habla de las dos noches
            if ((k.startsWith("noche-") || k.startsWith("objeto-") || k.startsWith("timbre-") || k.startsWith("pueblo-") || k.startsWith("lista-"))
                    && !Set.of("noche-diario-6", "noche-diario-7", "noche-uso").contains(k)) {
                out.add(k);
            }
        }
        return out;
    }

    private static String plain(String key) {
        return PlainTextComponentSerializer.plainText().serialize(MSG.get(key));
    }

    @Test
    void nothingFromHogwarts() {
        Map<String, String> wrong = new TreeMap<>();
        for (String k : keys()) {
            String s = ALL.getString(PREFIX + k, ALL.getString(k));
            if (THERE.matcher(s).find()) {
                wrong.put(k, s);
            }
        }
        assertEquals(Map.of(), wrong);
        assertTrue(keys().size() > 90, "solo " + keys().size());
    }

    /** Cada texto propio sustituye a uno que existe, y dice lo mismo que él: los mismos huecos. */
    @Test
    void everyOneReplacesARealOne() {
        int own = 0;
        for (String k : ALL.getKeys(false)) {
            if (!k.startsWith(PREFIX)) {
                continue;
            }
            own++;
            String base = ALL.getString(k.substring(PREFIX.length()));
            assertNotNull(base, k + " no sustituye a nada");
            assertTrue(holes(base).containsAll(holes(ALL.getString(k))), k + " pide algo que no se le da");
        }
        assertTrue(own >= 40, own + " textos propios");
    }

    private static Set<String> holes(String s) {
        Set<String> out = new TreeSet<>();
        Matcher m = HOLE.matcher(s);
        while (m.find()) {
            out.add(m.group());
        }
        return out;
    }

    /** La historia, palabra por palabra como se aprobó. */
    @Test
    void theStory() {
        assertTrue(plain("noche-premisa").endsWith("El último autobús os deja a las 22:40. La verja está abierta y la garita, encendida. Xosé Lamas salió a hacer la ronda y no ha "
                + "fichado a la vuelta. Su linterna sigue haciendo la ronda sola."), plain("noche-premisa"));
        List<String> parte = List.of("El pabellón, abierto. Hay agua en la pista y no ha llovido.",
                "Ha sonado el timbre. A estas horas no suena. Si suena, me quedo quieto hasta que pasa.",
                "Alguien pasa lista. Ha dicho mi nombre, y han contestado por mí.",
                "Las máquinas del taller, en marcha. Por la ventana ya no se ve el patio. Se ve agua. Y alguien de pie.",
                "Subo, que abajo ya no hay abajo. Arriba no hay clases desde hace años. Hay luz.");
        List<String> hours = List.of("22:45", "23:30", "1:10", "3:00", "5:20");
        for (int i = 0; i < 5; i++) {
            String s = plain("noche-diario-" + (i + 1));
            assertTrue(s.contains("Parte de ronda, " + hours.get(i) + ": "), s);
            assertEquals(parte.get(i), NightMenu.entry(s));
        }
        assertTrue(plain("noche-final-bueno").contains("Amanece. El agua baja."));
        assertTrue(plain("noche-final-bueno").endsWith("En la última línea hay sitio para vuestros nombres. No firméis."));
        assertTrue(plain("noche-final-malo").endsWith("La última vela se apaga. A las ocho suena el timbre. En la lista de clase hay nombres nuevos, y todos contestan."));
    }

    /** El tablón: tres líneas para el sitio y la misión, y quince para el parte. */
    @Test
    void theBoardHoldsThemAll() {
        for (int t = 1; t <= 5; t++) {
            String name = InstitutoSections.all().get(t - 1).displayName();
            assertTrue(NightMenu.wrap(name, NightMenu.SIGN_WIDTH).size() <= 3, name);
            List<String> text = NightMenu.wrap(NightMenu.entry(plain("noche-diario-" + t)), NightMenu.SIGN_WIDTH);
            assertTrue(text.size() <= 15, text.size() + " líneas: " + text);
        }
        for (MissionType m : MissionType.values()) {
            String s = plain("noche-mision-" + m.name().toLowerCase());
            assertTrue(NightMenu.wrap(s, NightMenu.SIGN_WIDTH).size() <= 3, s);
        }
        assertTrue(plain("noche-diario-titulo").length() <= NightMenu.SIGN_WIDTH);
    }

    /** Lo que pone en los objetos y en las taquillas. */
    @Test
    void itemsAndLockers() {
        assertEquals("Linterna de Xosé", MSG.raw("objeto-" + ItemType.VARITA.key()));
        assertEquals("Plano de evacuación", MSG.raw("objeto-" + ItemType.MAPA.key()));
        assertEquals("Termo de café", MSG.raw("objeto-" + ItemType.CHOCOLATE.key()));
        assertEquals("Extintor", MSG.raw("objeto-" + ItemType.POLVO.key()));
        assertEquals("Bata del conserje", MSG.raw("objeto-" + ItemType.CAPA.key()));
        assertEquals("Careta sin cara", MSG.raw("objeto-" + ItemType.POCION.key()));
        assertEquals(List.of("roja", "azul", "amarilla", "verde"), java.util.Arrays.stream(House.values()).map(h -> MSG.raw("objeto-casa-" + h.key())).toList());
        assertEquals(NightStory.INSTITUTO.cromos().goal(), number("noche-mision-cromos"));
        assertEquals(NightStory.INSTITUTO.braseros().goal(), number("noche-mision-braseros"));
    }

    private static int number(String key) {
        return Integer.parseInt(plain(key).replaceAll("\\D+", ""));
    }
}
