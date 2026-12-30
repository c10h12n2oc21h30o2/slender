package dev.two.slender.logic;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Los sonidos del paquete propio (1.20): cómo se llama cada uno, cuántas versiones tiene, lo que dura y lo fuerte que está.
 * La lista la escribe tools/paquete/lista.py midiendo los archivos. Puro.
 */
public final class Tones {
    /** Los que trae el paquete de esta versión. */
    public static final Tones PACK = pack();

    private final Map<String, Tone> all;

    private Tones(Map<String, Tone> all) {
        this.all = Collections.unmodifiableMap(all);
    }

    /**
     * @param seconds lo que dura la versión más larga
     * @param level su medio segundo más fuerte, en dB, como en {@link Loudness}
     * @param said cuándo ha dicho ya lo suyo y solo queda el eco (s)
     */
    public record Tone(String name, int versions, double seconds, double level, double said) {
        /** El volumen con el que llega a esos dB desde esos bloques. */
        public double volume(double wanted, double blocks) {
            return Loudness.volume(this.level, wanted, blocks);
        }

        public long ticks() {
            return (long) Math.ceil(this.seconds * 20);
        }

        /** Lo que tarda en decirlo (ticks): hasta entonces, nada encima. */
        public long saying() {
            return (long) Math.ceil(this.said * 20);
        }
    }

    /** Una línea por sonido: nombre, versiones, segundos, dB y hasta cuándo habla, separados por tabuladores. */
    public static Tones read(String table) {
        Map<String, Tone> out = new LinkedHashMap<>();
        table.lines().filter(l -> !l.isBlank()).map(l -> l.split("\t")).forEach(c ->
                out.put(c[0], new Tone(c[0], Integer.parseInt(c[1]), Double.parseDouble(c[2]), Double.parseDouble(c[3]), Double.parseDouble(c[4]))));
        return new Tones(out);
    }

    private static Tones pack() {
        try (InputStream in = Tones.class.getResourceAsStream("/paquete/sonidos.tsv")) {
            return read(in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Optional<Tone> get(String name) {
        return Optional.ofNullable(this.all.get(name));
    }

    public List<String> names() {
        return List.copyOf(this.all.keySet());
    }

    /** Todos los de una clase: «susurro», «radio»… */
    public List<String> group(String kind) {
        return this.all.keySet().stream().filter(n -> n.startsWith(kind + ".")).toList();
    }

    /** Las clases que hay, y los que van sueltos. */
    public List<String> groups() {
        return this.all.keySet().stream().map(n -> n.split("\\.", 2)[0]).distinct().toList();
    }

    /** La voz que lee esa página; una frase que no es de las de siempre no tiene. */
    public Optional<Tone> page(String phrase) {
        return this.get("pagina." + key(phrase));
    }

    /** El nombre del archivo que lee una frase: igual que clave() en tools/paquete/textos.py. */
    public static String key(String phrase) {
        return Normalizer.normalize(phrase.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
    }
}
