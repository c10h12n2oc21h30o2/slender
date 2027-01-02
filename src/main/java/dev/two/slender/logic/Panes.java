package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Las ventanas con agua al otro lado en las que cabe alguien de pie mirando hacia dentro. Puro. */
public final class Panes {
    /** A cuántos bloques de la ventana, como poco y como mucho, y cuánto de canto puede verse (coseno). */
    public static final double LEAST = 4.5;
    public static final double MOST = 12;
    private static final double FACING = 0.55;
    /** Los ojos de quien mira; la cara del otro, y media cara. */
    private static final double EYE = 1.62;
    private static final double FACE = 1.6;
    private static final double HALF_FACE = 0.25;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Qué hay en una celda: ' ' nada, 'w' agua, 'g' cristal, '#' lo demás. */
    public interface Cells {
        char at(int x, int y, int z);
    }

    /** El cristal de abajo de una ventana, y hacia dónde queda el agua. */
    public record Pane(int x, int y, int z, int dx, int dz) {
        /** Los pies de quien está detrás: pegado a la ventana, sin atravesarla. */
        public double[] feet() {
            return new double[]{this.x + 0.5 + this.dx * 1.1, this.y - 1, this.z + 0.5 + this.dz * 1.1};
        }

        /** Las dos casillas en las que está. Con agua entre él y el cristal no se le distingue, ni con luz. */
        public List<int[]> hollow() {
            return List.of(new int[]{this.x + this.dx, this.y - 1, this.z + this.dz}, new int[]{this.x + this.dx, this.y, this.z + this.dz});
        }

        /** La cara de dentro, entre los dos cristales. */
        public double[] inside() {
            return new double[]{this.x + 0.5 - this.dx * 0.6, this.y + 1, this.z + 0.5 - this.dz * 0.6};
        }
    }

    private Panes() {
    }

    /** Cómo cuenta ese bloque, por su nombre y por si se puede atravesar. */
    public static char kind(String name, boolean passable) {
        return name.endsWith("glass_pane") || name.equals("glass") ? 'g' : name.equals("water") ? 'w' : passable ? ' ' : '#';
    }

    /** Las que se ven desde esos pies, en su misma planta; la más cercana, primero. */
    public static List<Pane> around(Cells c, double px, double py, double pz, double least, double most) {
        int y = (int) Math.floor(py + 0.01) + 1;
        List<Pane> out = new ArrayList<>();
        for (int x = (int) Math.floor(px - most); x <= Math.floor(px + most); x++) {
            for (int z = (int) Math.floor(pz - most); z <= Math.floor(pz + most); z++) {
                double ax = x + 0.5 - px;
                double az = z + 0.5 - pz;
                double away = Math.hypot(ax, az);
                if (away < least || away > most || c.at(x, y, z) != 'g' || c.at(x, y + 1, z) != 'g') {
                    continue;
                }
                for (int[] s : SIDES) {
                    if ((ax * s[0] + az * s[1]) / away >= FACING && free(c, x - s[0], y, z - s[1]) && deep(c, x, y, z, s)) {
                        Pane pane = new Pane(x, y, z, s[0], s[1]);
                        if (seen(c, px, py + EYE, pz, pane)) {
                            out.add(pane);
                        }
                    }
                }
            }
        }
        out.sort(Comparator.comparingDouble(p -> Math.hypot(p.x() + 0.5 - px, p.z() + 0.5 - pz)));
        return out;
    }

    /** ¿Se le ve la cara, de un lado al otro? Está un paso por detrás del cristal: desde un costado lo tapa la pared. */
    private static boolean seen(Cells c, double ex, double ey, double ez, Pane pane) {
        double[] feet = pane.feet();
        for (int side = -1; side <= 1; side += 2) {
            double dx = feet[0] + side * HALF_FACE * pane.dz() - ex;
            double dy = feet[1] + FACE - ey;
            double dz = feet[2] + side * HALF_FACE * pane.dx() - ez;
            int steps = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 10);
            for (int i = 1; i < steps; i++) {
                double k = (double) i / steps;
                if (c.at((int) Math.floor(ex + dx * k), (int) Math.floor(ey + dy * k), (int) Math.floor(ez + dz * k)) == '#') {
                    return false;
                }
            }
        }
        return true;
    }

    /** Por dentro no hay nada que lo tape. */
    private static boolean free(Cells c, int x, int y, int z) {
        return c.at(x, y, z) == ' ' && c.at(x, y + 1, z) == ' ';
    }

    /** Por fuera, agua de los pies a la cabeza. */
    private static boolean deep(Cells c, int x, int y, int z, int[] s) {
        for (int out = 1; out <= 2; out++) {
            for (int up = -1; up <= 1; up++) {
                if (c.at(x + s[0] * out, y + up, z + s[1] * out) != 'w') {
                    return false;
                }
            }
        }
        return true;
    }
}
