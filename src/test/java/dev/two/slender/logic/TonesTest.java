package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** 1.20: los sonidos propios. La lista que lee el plugin tiene que decir lo mismo que los archivos de los dos paquetes. */
class TonesTest {
    private static final Path JAVA = Path.of("packs/java/assets/slender");
    private static final Path BEDROCK = Path.of("packs/bedrock/sounds/sound_definitions.json");

    private static JsonObject json(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    private static List<String> files(JsonElement event) {
        List<String> out = new ArrayList<>();
        JsonArray sounds = event.getAsJsonObject().getAsJsonArray("sounds");
        sounds.forEach(s -> out.add(s.getAsJsonObject().get("name").getAsString()));
        return out;
    }

    @Test
    void readsNameVersionsLengthLevelAndWhenItIsSaid() {
        Tones t = Tones.read("golpe.1\t1\t4.61\t-9.8\t1.90\nrespira\t3\t2.55\t-16.1\t2.40\n");
        assertEquals(new Tones.Tone("respira", 3, 2.55, -16.1, 2.4), t.get("respira").orElseThrow());
        assertEquals(Optional.empty(), t.get("golpe.2"));
        assertEquals(List.of("golpe.1", "respira"), t.names());
    }

    @Test
    void theListMatchesTheFilesOfThePack() throws IOException {
        JsonObject events = json(JAVA.resolve("sounds.json"));
        assertEquals(new TreeSet<>(events.keySet()), new TreeSet<>(Tones.PACK.names()));
        Set<String> used = new TreeSet<>();
        for (String name : Tones.PACK.names()) {
            List<String> own = files(events.get(name));
            assertEquals(Tones.PACK.get(name).orElseThrow().versions(), own.size(), name);
            own.forEach(f -> assertTrue(used.add(f), "dos veces: " + f));
        }
        try (Stream<Path> all = Files.walk(JAVA.resolve("sounds"))) {
            Set<String> onDisk = new TreeSet<>(all.filter(p -> p.toString().endsWith(".ogg"))
                    .map(p -> "slender:" + JAVA.resolve("sounds").relativize(p).toString().replace('\\', '/').replace(".ogg", "")).toList());
            assertEquals(onDisk, used);
        }
    }

    /** Uno en estéreo se oiría dentro de la cabeza y no desde donde está. */
    @Test
    void theyAreAllMonoAndLastWhatTheListSays() throws IOException {
        JsonObject events = json(JAVA.resolve("sounds.json"));
        for (String name : Tones.PACK.names()) {
            double longest = 0;
            for (String f : files(events.get(name))) {
                ByteBuffer ogg = ByteBuffer.wrap(Files.readAllBytes(JAVA.resolve("sounds/" + f.substring("slender:".length()) + ".ogg")))
                        .order(ByteOrder.LITTLE_ENDIAN);
                assertEquals(1, ogg.get(39), "canales de " + f);
                assertEquals(44100, ogg.getInt(40), "muestras por segundo de " + f);
                int last = ogg.capacity() - 4;
                while (ogg.getInt(last) != 0x5367674F) {
                    last--;
                }
                longest = Math.max(longest, ogg.getLong(last + 6) / 44100.0);
            }
            assertEquals(longest, Tones.PACK.get(name).orElseThrow().seconds(), 0.06, name);
        }
    }

    @Test
    void thePhoneHasTheSameOnes() throws IOException {
        JsonObject java = json(JAVA.resolve("sounds.json"));
        JsonObject phone = json(BEDROCK).getAsJsonObject("sound_definitions");
        assertEquals(java.size(), phone.size());
        for (String name : Tones.PACK.names()) {
            assertEquals(files(java.get(name)).stream().map(f -> f.replace("slender:", "sounds/slender/")).toList(), files(phone.get("slender:" + name)));
        }
    }

    /** Las del config, las de las secciones de Hogwarts y las que lleva cada mapa en su Layout. */
    @Test
    void everyPageHasItsVoice() throws Exception {
        List<String> phrases = new ArrayList<>(YamlConfiguration.loadConfiguration(Path.of("src/main/resources/config.yml").toFile())
                .getStringList("page-phrases"));
        phrases(json(Path.of("src/main/resources/maps/hogwarts/secciones.json")), phrases);
        assertEquals(80, phrases.size());
        for (Class<?> layout : layouts()) {
            List<?> own = (List<?>) layout.getField("PHRASES").get(null);
            assertEquals(12, own.size(), layout.getSimpleName());
            own.forEach(p -> phrases.add((String) p));
        }
        assertEquals(List.of(), phrases.stream().distinct().filter(p -> Tones.PACK.page(p).isEmpty()).toList(), "sin voz");
    }

    private static List<Class<?>> layouts() throws Exception {
        Path code = Path.of("src/main/java");
        List<Class<?>> out = new ArrayList<>();
        try (Stream<Path> all = Files.walk(code.resolve("dev/two/slender/map/builders"))) {
            for (Path p : all.filter(p -> p.toString().endsWith("Layout.java")).toList()) {
                out.add(Class.forName(code.relativize(p).toString().replace(".java", "").replaceAll("[/\\\\]", ".")));
            }
        }
        assertTrue(out.size() >= 4, out.toString());
        return out;
    }

    private static void phrases(JsonElement e, List<String> out) {
        if (e.isJsonObject()) {
            e.getAsJsonObject().entrySet().forEach(x -> {
                if (List.of("frases", "phrases").contains(x.getKey())) {
                    x.getValue().getAsJsonArray().forEach(f -> out.add(f.getAsString()));
                } else {
                    phrases(x.getValue(), out);
                }
            });
        } else if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> phrases(x, out));
        }
    }

    /** Uno mal escrito no daría ningún error: sonaría el del juego y nadie se enteraría. */
    @Test
    void everySoundTheCodeAsksForExists() throws IOException {
        Pattern own = Pattern.compile("\"((?:" + String.join("|", Tones.PACK.groups()) + ")(?:\\.[a-z0-9_]*)?)\"");
        Set<String> asked = new TreeSet<>();
        try (Stream<Path> all = Files.walk(Path.of("src/main/java"))) {
            for (Path p : all.filter(p -> p.toString().endsWith(".java")).toList()) {
                own.matcher(Files.readString(p)).results().forEach(m -> asked.add(m.group(1)));
            }
        }
        assertTrue(asked.size() >= 30, asked.toString());
        assertEquals(List.of(), asked.stream().filter(n -> Tones.PACK.names().stream().noneMatch(t -> t.equals(n) || t.startsWith(n.endsWith(".") ? n : n + ".")))
                .toList());
    }

    /** Una frase cambiada en el config no puede leerse con la voz de otra. */
    @Test
    void aPhraseOfTheirOwnHasNoVoice() {
        assertEquals("el_bano_del_2_nino", Tones.key("¡El baño del 2º, niño!"), "igual que textos.clave");
        assertEquals(Optional.empty(), Tones.PACK.page("una que se ha inventado el admin"));
    }

    @Test
    void aGroupIsAllTheOnesOfAKind() {
        assertEquals(14, Tones.PACK.group("susurro").size());
        assertEquals(8, Tones.PACK.group("radio").size());
        assertEquals(List.of(), Tones.PACK.group("susu"));
        assertEquals(List.of("golpe", "respira"), Tones.read("golpe.1\t1\t2\t-9\t1\ngolpe.cara\t1\t2\t-9\t1\nrespira\t3\t1\t-16\t1\n").groups());
    }

    /** Los del juego a los que sustituyen llegan a -9 dB: si los propios fueran más flojos, el susto iría a peor. */
    @Test
    void theOnesThatHitAreAsLoudAsTheGames() {
        for (String name : List.of("golpe.1", "golpe.2", "golpe.3", "golpe.cara", "grito.muerte")) {
            double level = Tones.PACK.get(name).orElseThrow().level();
            assertTrue(level >= -10 && level <= -6, name + " " + level);
        }
        for (String name : Tones.PACK.names()) {
            assertTrue(Tones.PACK.get(name).orElseThrow().level() >= -17, name);
        }
    }

    @Test
    void theVolumeBringsItToTheWantedLevel() {
        Tones.Tone t = new Tones.Tone("x", 1, 2, -16, 1.02);
        assertEquals(-26, Loudness.reach(t.level(), t.volume(-26, 5), 5), 0.01);
        assertEquals(1, t.volume(0, 0), 1e-9, "más de lo que da, no");
        assertEquals(40, t.ticks());
        assertEquals(21, t.saying(), "un tick empezado cuenta entero");
    }

    /** Hasta entonces no se le puede poner nada encima; la cola del eco ya no cuenta. */
    @Test
    void everyLineSaysWhenItIsOver() {
        for (String name : Tones.PACK.names()) {
            Tones.Tone t = Tones.PACK.get(name).orElseThrow();
            assertTrue(t.said() > 0 && t.said() <= t.seconds() + 0.02, name + " " + t.said());
        }
        for (String kind : List.of("voz", "pagina", "susurro", "radio")) {
            Tones.PACK.group(kind).forEach(n -> assertTrue(Tones.PACK.get(n).orElseThrow().said() >= 0.5, n));
        }
        // «Siéntate» lleva casi tres segundos de sala detrás
        Tones.Tone table = Tones.PACK.get("voz.table").orElseThrow();
        assertTrue(table.said() > 1.9 && table.said() < 2.4, "" + table.said());
    }
}
