package dev.two.slender.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.TitleFit;
import dev.two.slender.night.NightStory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/** Libros del servidor (1.12.4): el texto se parte en páginas por las líneas "----- Página N -----". */
class BookTextTest {
    private static String res(String name) throws IOException {
        return file("libros/" + name + ".txt");
    }

    private static String file(String path) throws IOException {
        try (InputStream in = BookTextTest.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Las versiones con nota en el libro de la noche, en el orden en que salen. */
    private static List<String> noted() throws IOException {
        List<String> pages = BookText.parse(res("noche")).pages();
        int from = 0;
        while (!pages.get(from).startsWith("NOTAS DEL PARCHE")) {
            from++;
        }
        return pages.subList(from, pages.size()).stream().flatMap(String::lines).filter(l -> l.matches("\\d+(\\.\\d+)+")).toList();
    }

    private static int[] numbers(String version) {
        return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
    }

    @Test
    void splitsOnPageMarkersAndDropsTheHeader() {
        BookText b = BookText.parse("cabecera\nTítulo del libro: Hola\nAutor: Yo\n----- Página 1 -----\nA\nB\n\n----- Página 2 -----\nC\n");
        assertEquals("Hola", b.title());
        assertEquals("Yo", b.author());
        assertEquals(List.of("A\nB", "C"), b.pages());
    }

    @Test
    void everyBookFitsAWrittenBook() throws IOException {
        for (String id : BookText.IDS) {
            BookText b = BookText.parse(res(id));
            assertTrue(b.pages().size() >= 10 && b.pages().size() <= 100, id + ": " + b.pages().size());
            assertTrue(b.title().length() <= 32 && !b.title().isBlank(), id);
            for (String p : b.pages()) {
                assertTrue(p.length() <= 320, id + " página larga: " + p.length());
                assertTrue(p.split("\n", -1).length <= 14, id + " página de más de 14 líneas:\n" + p);
            }
        }
        assertEquals(List.of("guia", "noche", "instituto"), BookText.IDS);
    }

    /** El número de la raya es el de la página: se escribe a mano y al meter una por medio se descuadra. */
    @Test
    void pageMarkersCountUp() throws IOException {
        for (String id : BookText.IDS) {
            List<String> marks = res(id).lines().filter(l -> l.startsWith("----- Página")).toList();
            for (int i = 0; i < marks.size(); i++) {
                assertEquals("----- Página " + (i + 1) + " -----", marks.get(i).strip(), id);
            }
        }
    }

    /** Un libro que no sale en la ayuda no lo pide nadie. */
    @Test
    void theHelpNamesEveryBook() throws IOException {
        String use = file("config.yml").lines().filter(l -> l.startsWith("  libro-uso:")).findFirst().orElseThrow();
        for (String id : BookText.IDS) {
            assertTrue(use.contains(id), id + " no está en: " + use);
        }
    }

    /** Lo que el libro del instituto dice de cada fase es lo que hay en la noche. */
    @Test
    void instituteBookTellsTheRealPages() throws IOException {
        String all = String.join(" ", BookText.parse(res("instituto")).pages()).replaceAll("\\s+", " ");
        int[] pages = {3, 5, 5, 7, 8};
        assertEquals(pages.length, NightStory.INSTITUTO.phases());
        for (int f = 1; f <= pages.length; f++) {
            assertTrue(all.contains("F" + f + ": " + pages[f - 1]), "F" + f);
        }
        assertTrue(all.contains("Reunir " + NightStory.INSTITUTO.cromos().goal()), "fotos de la orla");
        assertTrue(all.contains("las " + NightStory.INSTITUTO.braseros().goal() + " velas"), "velas de la romería");
    }

    /** Del instituto no se habla con palabras de Hogwarts, salvo para mandar a su libro. */
    @Test
    void instituteBookKeepsHogwartsOut() throws IOException {
        String all = String.join("\n", BookText.parse(res("instituto")).pages());
        for (String word : List.of("Filch", "Snitch", "Gryffindor", "Ravenclaw", "Hufflepuff", "Slytherin", "Varita", "Chocolate", "Norris", "castillo")) {
            assertTrue(!all.toLowerCase(Locale.ROOT).contains(word.toLowerCase(Locale.ROOT)), word);
        }
    }

    /** La hoja mide 114 px de ancho: una línea más larga se parte sola y empuja el final fuera de la página. */
    @Test
    void everyLineFitsTheWidthOfAPage() throws IOException {
        List<String> wide = new ArrayList<>();
        for (String id : BookText.IDS) {
            for (String p : BookText.parse(res(id)).pages()) {
                p.lines().filter(l -> TitleFit.width(l) > 114).forEach(l -> wide.add(id + ": " + l));
            }
        }
        assertEquals(List.of(), wide);
    }

    /** El índice manda a la página donde empieza cada parte, también después de meter páginas por medio. */
    @Test
    void indexesPointAtTheRightPages() throws IOException {
        assertIndex("noche", 13);
        assertIndex("instituto", 12);
    }

    private static void assertIndex(String id, int size) throws IOException {
        List<String> pages = BookText.parse(res(id)).pages();
        List<String> entries = pages.get(1).lines().filter(l -> l.matches("\\d+ .+")).toList();
        assertEquals(size, entries.size(), id);
        for (String entry : entries) {
            String[] e = entry.split(" ", 2);
            String head = pages.get(Integer.parseInt(e[0]) - 1).lines().findFirst().orElseThrow();
            String name = e[1].toUpperCase(Locale.ROOT);
            assertTrue(head.contains(name) || Arrays.stream(name.split(" ")).anyMatch(w -> w.length() >= 4 && head.contains(w)),
                    entry + " → " + head);
        }
    }

    /** De la 1.14 a la 1.20 salieron versiones sin su nota: el libro tiene que llegar a la de este jar. */
    @Test
    void theNewestPatchNoteIsOfThisVersion() throws IOException {
        String version = file("plugin.yml").lines().filter(l -> l.startsWith("version:")).findFirst().orElseThrow()
                .replaceAll("[^0-9.]", "");
        int[] mine = numbers(version);
        int[] newest = numbers(noted().getFirst());
        assertEquals(mine[0] + "." + mine[1], newest[0] + "." + newest[1], "falta la nota de la " + version);
        assertEquals(noted().stream().sorted(Comparator.comparing(BookTextTest::numbers, Arrays::compare).reversed()).toList(), noted());
    }
}
