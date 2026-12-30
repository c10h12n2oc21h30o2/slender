package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipFile;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 1.20.2: el móvil guarda el paquete por su versión. Si la de uno nuevo no sube, puede seguir con el que tenía. Se prueba con la
 * herramienta del repo, que hace de verdad uno pequeño.
 */
class BedrockPackTest {
    /** La que salió con la 1.20.0: ya la tiene quien haya entrado con el móvil. */
    private static final int[] FIRST = {1, 10886, 14141};

    @TempDir
    Path repo;

    private int[] pack(String plugin, String contents) throws Exception {
        Files.writeString(Files.createDirectories(this.repo.resolve("src/main/resources")).resolve("plugin.yml"), "name: Slender\nversion: " + plugin + "\n");
        Files.writeString(Files.createDirectories(this.repo.resolve("packs/java")).resolve("pack.mcmeta"), "{}");
        Path bedrock = Files.createDirectories(this.repo.resolve("packs/bedrock"));
        Files.copy(Path.of("packs/bedrock/manifest.json"), bedrock.resolve("manifest.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(bedrock.resolve("algo.txt"), contents);
        Path tool = Files.createDirectories(this.repo.resolve("herramienta"));
        if (Files.notExists(tool.resolve("Empaqueta.class"))) {
            assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-encoding", "UTF-8", "-d", tool.toString(), "tools/paquete/Empaqueta.java"));
        }
        try (URLClassLoader loader = new URLClassLoader(new URL[] {tool.toUri().toURL()})) {
            loader.loadClass("Empaqueta").getMethod("main", String[].class)
                    .invoke(null, (Object) new String[] {this.repo.toString(), this.repo.resolve("clases").toString(), this.repo.resolve("salida").toString()});
        }
        try (ZipFile zip = new ZipFile(this.repo.resolve("salida/Slender.mcpack").toFile())) {
            JsonObject manifest = JsonParser.parseString(new String(zip.getInputStream(zip.getEntry("manifest.json")).readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray header = manifest.getAsJsonObject("header").getAsJsonArray("version");
            assertEquals(header, manifest.getAsJsonArray("modules").get(0).getAsJsonObject().getAsJsonArray("version"));
            return header.asList().stream().mapToInt(n -> n.getAsInt()).toArray();
        }
    }

    @Test
    void theVersionGrowsWithEveryRelease() throws Exception {
        int[] before = FIRST;
        for (String plugin : List.of("1.20.2", "1.20.10", "1.21.0", "2.0.0")) {
            int[] now = pack(plugin, "lo mismo");
            assertTrue(Arrays.compare(now, before) > 0, plugin + ": " + Arrays.toString(now) + " no pasa de " + Arrays.toString(before));
            before = now;
        }
    }

    @Test
    void otherContentsAreAnotherVersion() throws Exception {
        assertTrue(!Arrays.equals(pack("1.20.2", "una voz"), pack("1.20.2", "otra voz")));
    }
}
