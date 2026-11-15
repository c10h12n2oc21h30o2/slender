package dev.two.slender.io;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AtomicFilesTest {
    @TempDir
    Path dir;

    @Test
    void writesReplacesAndLeavesNoTemporary() throws IOException {
        File f = this.dir.resolve("sub/carpeta/dato.yml").toFile();
        AtomicFiles.write(f, "uno: 1\n");
        assertEquals("uno: 1\n", Files.readString(f.toPath(), StandardCharsets.UTF_8));
        AtomicFiles.write(f, "dos: ñ\n");
        assertEquals("dos: ñ\n", Files.readString(f.toPath(), StandardCharsets.UTF_8));
        try (var list = Files.list(f.toPath().getParent())) {
            assertEquals(1, list.count(), "solo queda el fichero bueno, sin .tmp");
        }
    }

    @Test
    void aFailedWriteKeepsTheOldFile() throws IOException {
        File f = this.dir.resolve("dato.yml").toFile();
        AtomicFiles.write(f, "bueno\n");
        // El temporal no se puede crear porque en su sitio hay una carpeta: la escritura falla antes del cambio.
        Files.createDirectory(this.dir.resolve("dato.yml.tmp"));
        assertThrows(IOException.class, () -> AtomicFiles.write(f, "nuevo\n"));
        assertEquals("bueno\n", Files.readString(f.toPath(), StandardCharsets.UTF_8), "lo de antes sigue entero");
    }
}
