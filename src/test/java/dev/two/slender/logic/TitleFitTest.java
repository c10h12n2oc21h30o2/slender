package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.17: los rótulos caben en la ventana de siempre (427 px): el del principio se cortaba por los dos lados. */
class TitleFitTest {
    @Test
    void widthsAreThoseOfTheGameFont() {
        assertEquals(6 + 6 + 2, TitleFit.width("ab."));
        assertEquals(2 + 3 + 4 + 4, TitleFit.width("ilt "));
    }

    @Test
    void whatFitsInBig() {
        assertTrue(TitleFit.big("No le mires."));
        assertTrue(TitleFit.big("NO MIRES O TE LLEVA"));
        assertTrue(TitleFit.big("Nadie ha escapado."));
        assertFalse(TitleFit.big("Nadie ha escapado.", true), "en negrita se sale");
        assertTrue(TitleFit.big("Slender gana.", true));
        assertFalse(TitleFit.big("LOS ÁRBOLES OBSERVAN"));
        assertFalse(TitleFit.big("Encontrad las 8 páginas y escapad."));
        assertTrue(TitleFit.small("Encontrad las 8 páginas y escapad."));
    }

    @Test
    void theRuleGoesInBigAndTheJobBelow() {
        List<String> s = TitleFit.sentences("Encontrad las 8 páginas y escapad. No le mires.");
        assertEquals(List.of("Encontrad las 8 páginas y escapad.", "No le mires."), s);
        assertEquals(List.of(new TitleFit.Card(1, 0)), TitleFit.cards(s));
    }

    @Test
    void whatDoesNotFitAtOnceGoesInTwoCards() {
        assertEquals(List.of(new TitleFit.Card(0, 1), new TitleFit.Card(2, -1)), TitleFit.cards(
                TitleFit.sentences("Eres Slender. No puedes moverte si te miran. Que no escape nadie.")));
        assertEquals(List.of(new TitleFit.Card(-1, 0), new TitleFit.Card(-1, 1)), TitleFit.cards(
                TitleFit.sentences("Uno de vosotros es Slender. Encontrad las 8 páginas y escapad.")));
    }

    @Test
    void theDotsOfASuspenseDoNotCutIt() {
        assertEquals(List.of("El lago no te deja ir..."), TitleFit.sentences("El lago no te deja ir..."));
        assertEquals(List.of("¿Quién anda ahí?", "¡Corre!"), TitleFit.sentences("¿Quién anda ahí? ¡Corre!"));
    }
}
