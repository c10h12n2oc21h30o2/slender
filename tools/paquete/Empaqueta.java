import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Hace los dos paquetes propios, y siempre igual: con los mismos archivos sale la misma huella, se haga donde se haga.
 *
 * <pre>java tools/paquete/Empaqueta.java &lt;repo&gt; &lt;clases del plugin&gt; &lt;salida&gt;</pre>
 *
 * En la salida quedan Slender-&lt;sha1&gt;.zip, el de Java, que es el que se publica en la carpeta paquete/ del repo, y Slender.mcpack, el
 * de Bedrock, con los mismos sonidos. En las clases, paquete/sha1.txt: por esa huella pide el plugin el suyo.
 */
public final class Empaqueta {
    /** Cualquiera vale, pero siempre la misma. */
    private static final LocalDateTime DATE = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final String SOUNDS = "assets/slender/sounds/";

    public static void main(String[] a) throws Exception {
        Path repo = Path.of(a[0]);
        Path out = Files.createDirectories(Path.of(a[2]));

        TreeMap<String, byte[]> java = read(repo.resolve("packs/java"));
        byte[] zip = zip(java);
        String sha1 = hash(zip);
        Files.write(out.resolve("Slender-" + sha1 + ".zip"), zip);
        Files.writeString(Files.createDirectories(Path.of(a[1]).resolve("paquete")).resolve("sha1.txt"), sha1 + "\n");

        TreeMap<String, byte[]> bedrock = read(repo.resolve("packs/bedrock"));
        java.forEach((name, data) -> {
            if (name.startsWith(SOUNDS)) {
                bedrock.put("sounds/slender/" + name.substring(SOUNDS.length()), data);
            }
        });
        version(bedrock, Files.readString(repo.resolve("src/main/resources/plugin.yml")));
        Files.write(out.resolve("Slender.mcpack"), zip(bedrock));

        System.out.printf("Paquete de Java %s (%d archivos, %d KB)%n", sha1, java.size(), zip.length / 1024);
        if (Files.notExists(repo.resolve("paquete/Slender-" + sha1 + ".zip"))) {
            System.out.println("OJO: aún no está en paquete/. Sin publicarlo ahí, el plugin no se lo manda a nadie.");
        }
    }

    /**
     * El móvil guarda los que ya tiene por su versión, y con una más baja puede quedarse con el viejo. El segundo número sale del plugin,
     * así que sube en cada entrega; el tercero, del contenido. El 2 pasa por encima de los que salieron con la 1.20.0, que no subían.
     */
    private static void version(TreeMap<String, byte[]> pack, String pluginYml) throws Exception {
        byte[] manifest = pack.get("manifest.json");
        if (manifest == null) {
            return;
        }
        Matcher v = Pattern.compile("(?m)^version: *(\\d+)\\.(\\d+)\\.(\\d+)").matcher(pluginYml);
        if (!v.find()) {
            throw new IllegalStateException("plugin.yml no dice la versión");
        }
        int release = Integer.parseInt(v.group(1)) * 10000 + Integer.parseInt(v.group(2)) * 100 + Integer.parseInt(v.group(3));
        int h = Integer.parseUnsignedInt(hash(zip(pack)).substring(0, 8), 16);
        pack.put("manifest.json", new String(manifest, StandardCharsets.UTF_8)
                .replaceAll("\"version\"\\s*:\\s*\\[[^\\]]*]", "\"version\": [2, " + release + ", " + (h & 0x7FFF) + "]").getBytes(StandardCharsets.UTF_8));
    }

    private static TreeMap<String, byte[]> read(Path folder) throws IOException {
        TreeMap<String, byte[]> out = new TreeMap<>();
        try (Stream<Path> all = Files.walk(folder)) {
            all.filter(Files::isRegularFile).forEach(f -> {
                try {
                    out.put(folder.relativize(f).toString().replace('\\', '/'), Files.readAllBytes(f));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
        return out;
    }

    /** Sin comprimir: casi todo ya lo está, y así no depende de con qué Java se haga. */
    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> f : files.entrySet()) {
                CRC32 crc = new CRC32();
                crc.update(f.getValue());
                ZipEntry e = new ZipEntry(f.getKey());
                e.setMethod(ZipEntry.STORED);
                e.setSize(f.getValue().length);
                e.setCompressedSize(f.getValue().length);
                e.setCrc(crc.getValue());
                e.setTimeLocal(DATE);
                z.putNextEntry(e);
                z.write(f.getValue());
                z.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private static String hash(byte[] data) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
    }
}
