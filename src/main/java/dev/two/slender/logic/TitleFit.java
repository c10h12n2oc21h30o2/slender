package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Reparte un rótulo para que quepa (1.17): el título va a ×4 y el subtítulo a ×2, y la ventana normal del juego tiene
 * 427 px de interfaz, así que en grande caben 106 y debajo 213. Puro.
 */
public final class TitleFit {
    private static final int BIG = 106;
    private static final int SMALL = 213;

    private TitleFit() {
    }

    /** Un rótulo: qué frase va en grande y cuál debajo (−1 = ninguna). */
    public record Card(int big, int small) {
    }

    /** Ancho en la letra del juego, sin negrita. */
    public static int width(String s) {
        return s.chars().map(c -> switch (c) {
            case 'i', '.', ',', ':', ';', '!', '¡', '|', '\'' -> 2;
            case 'l', 'í' -> 3;
            case ' ', 't', 'I', 'Í', '"', '(', ')', '*', '[', ']' -> 4;
            case 'f', 'k' -> 5;
            default -> 6;
        }).sum();
    }

    public static boolean big(String s) {
        return big(s, false);
    }

    /** La negrita ensancha 1 px cada letra. */
    public static boolean big(String s, boolean bold) {
        return width(s) + (bold ? s.length() : 0) <= BIG;
    }

    public static boolean small(String s) {
        return width(s) <= SMALL;
    }

    public static List<String> sentences(String text) {
        return Arrays.stream(text.split("(?<=[.!?…])\\s+(?=[¿¡\\p{Lu}\\d])")).map(String::strip).filter(s -> !s.isEmpty()).toList();
    }

    /** Las frases en orden: la que cabe en grande arriba, la larga debajo; cuando no caben más, otro rótulo detrás. */
    public static List<Card> cards(List<String> sentences) {
        List<Card> out = new ArrayList<>();
        int big = -1;
        int small = -1;
        for (int i = 0; i < sentences.size(); i++) {
            boolean fits = big(sentences.get(i));
            if (fits ? big >= 0 : small >= 0) {
                out.add(new Card(big, small));
                big = -1;
                small = -1;
            }
            if (fits) {
                big = i;
            } else {
                small = i;
            }
        }
        if (big >= 0 || small >= 0) {
            out.add(new Card(big, small));
        }
        return out;
    }
}
