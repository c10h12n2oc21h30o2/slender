package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.logic.Panes.Pane;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** «Detrás del cristal»: qué ventanas valen. */
class PanesTest {
    private final Map<List<Integer>, Character> world = new HashMap<>();

    /** Un pasillo de x = 0 a 9, pies en y = 2, con una pared al este (x = 10) y agua detrás. */
    PanesTest() {
        for (int z = -6; z <= 6; z++) {
            for (int y = 2; y <= 4; y++) {
                this.world.put(List.of(10, y, z), '#');
                this.world.put(List.of(11, y, z), 'w');
                this.world.put(List.of(12, y, z), 'w');
            }
        }
        this.glass(10, 0);
    }

    private void glass(int x, int z) {
        this.world.put(List.of(x, 3, z), 'g');
        this.world.put(List.of(x, 4, z), 'g');
    }

    private List<Pane> from(double x, double z) {
        return Panes.around((a, b, c) -> this.world.getOrDefault(List.of(a, b, c), ' '), x, 2, z, 4, 12);
    }

    @Test
    void theOneWithWaterBehind() {
        assertEquals(List.of(new Pane(10, 3, 0, 1, 0)), this.from(3.5, 0.5));
        Pane p = new Pane(10, 3, 0, 1, 0);
        double[] feet = p.feet();
        assertTrue(feet[0] > 11.3 && feet[0] < 11.75 && feet[1] == 2 && feet[2] == 0.5, "sin atravesar la pared ni salirse de su hueco");
        assertEquals(List.of(List.of(11, 2, 0), List.of(11, 3, 0)), p.hollow().stream().map(c -> List.of(c[0], c[1], c[2])).toList(), "de los pies a la cabeza");
        assertTrue(p.inside()[0] < 10, "y la cara de dentro, del lado de quien mira");
    }

    /** La que queda más cerca, primero: a doce pasos, tras el agua, casi no se le ve. */
    @Test
    void theNearestFirst() {
        for (int z = -6; z <= 6; z++) {
            this.glass(10, z);
        }
        assertEquals(List.of(0, 1, -1, 2, -2), this.from(3.5, 0.6).stream().map(Pane::z).limit(5).toList());
    }

    /** Está un paso por detrás del cristal: de lado, la ventana se ve, pero a él lo tapa la pared. */
    @Test
    void heIsSeenThroughTheGlass() {
        assertEquals(List.of(), this.from(5, 4.5));
        for (int z = 1; z <= 3; z++) {
            this.glass(10, z);
        }
        assertTrue(this.from(5, 4.5).stream().anyMatch(p -> p.z() == 0), "con la ventana más ancha, sí");
    }

    @Test
    void notJustAnyOne() {
        assertEquals(List.of(), this.from(8, 0.5), "demasiado cerca");
        assertEquals(List.of(), this.from(-5, 0.5), "demasiado lejos");
        assertEquals(List.of(), this.from(9.5, 6), "de canto");
        this.world.put(List.of(12, 2, 0), '#');
        assertEquals(List.of(), this.from(3.5, 0.5), "no cabe de pie");
        this.world.put(List.of(12, 2, 0), 'w');
        this.world.put(List.of(11, 4, 0), ' ');
        assertEquals(List.of(), this.from(3.5, 0.5), "el agua no lo tapa");
        this.world.put(List.of(11, 4, 0), 'w');
        this.world.put(List.of(9, 3, 0), '#');
        assertEquals(List.of(), this.from(3.5, 0.5), "con un armario delante");
        this.world.remove(List.of(9, 3, 0));
        this.world.put(List.of(10, 4, 0), '#');
        assertEquals(List.of(), this.from(3.5, 0.5), "media ventana");
    }

    /** Quien está fuera, en el agua, no ve a nadie dentro. */
    @Test
    void onlyFromTheDrySide() {
        assertEquals(List.of(), this.from(16, 0.5));
    }
}
