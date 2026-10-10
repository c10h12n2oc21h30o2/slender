package dev.two.slender.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Libros del servidor (1.12.4): el texto se parte en páginas por las líneas "----- Página N -----". */
class BookTextTest {
    private static String res(String name) throws IOException {
        try (InputStream in = BookTextTest.class.getClassLoader().getResourceAsStream("libros/" + name + ".txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void splitsOnPageMarkersAndDropsTheHeader() {
        BookText b = BookText.parse("cabecera\nTítulo del libro: Hola\nAutor: Yo\n----- Página 1 -----\nA\nB\n\n----- Página 2 -----\nC\n");
        assertEquals("Hola", b.title());
        assertEquals("Yo", b.author());
        assertEquals(List.of("A\nB", "C"), b.pages());
    }

    @Test
    void bothBooksFitAWrittenBook() throws IOException {
        for (String id : BookText.IDS) {
            BookText b = BookText.parse(res(id));
            assertTrue(b.pages().size() >= 10 && b.pages().size() <= 100, id + ": " + b.pages().size());
            assertTrue(b.title().length() <= 32 && !b.title().isBlank(), id);
            for (String p : b.pages()) {
                assertTrue(p.length() <= 320, id + " página larga: " + p.length());
                assertTrue(p.split("\n", -1).length <= 14, id + " página de más de 14 líneas:\n" + p);
            }
        }
        assertEquals(18, BookText.parse(res("guia")).pages().size());
        assertEquals(77, BookText.parse(res("noche")).pages().size());
    }
}
