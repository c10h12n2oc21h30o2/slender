package dev.two.slender.book;

import java.util.ArrayList;
import java.util.List;

/**
 * Libro del servidor (1.12.4) leído de libros/&lt;id&gt;.txt: "Título del libro:" y "Autor:" en la cabecera, y cada
 * página tras una línea "----- Página N -----". Puro.
 */
public record BookText(String title, String author, List<String> pages) {
    public static final List<String> IDS = List.of("guia", "noche", "instituto");

    public static BookText parse(String text) {
        String title = "Libro";
        String author = "Servidor";
        List<String> pages = new ArrayList<>();
        StringBuilder cur = null;
        for (String line : text.replace("\r", "").split("\n", -1)) {
            if (line.startsWith("----- Página")) {
                if (cur != null) {
                    pages.add(cur.toString().strip());
                }
                cur = new StringBuilder();
            } else if (cur != null) {
                cur.append(line).append('\n');
            } else if (line.startsWith("Título del libro:")) {
                title = line.substring("Título del libro:".length()).strip();
            } else if (line.startsWith("Autor:")) {
                author = line.substring("Autor:".length()).strip();
            }
        }
        if (cur != null) {
            pages.add(cur.toString().strip());
        }
        return new BookText(title, author, List.copyOf(pages));
    }
}
