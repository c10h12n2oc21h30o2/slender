package dev.two.slender.logic;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * La forma de Slender (1.18): encorvado, el cuello largo, la máscara ladeada, garras que casi tocan el suelo y ocho
 * tentáculos, todo con cajas estiradas. Los pies en el origen y de frente a +Z. Puro.
 */
public final class FigureShape {
    /** De qué es cada pieza. */
    public enum Stuff {
        CLOTH, COAL, BONE, TENTACLE, MASK
    }

    /** Una pieza lista para un Display: dónde, girada cómo y de qué tamaño (la máscara, una cabeza de jugador). */
    public record Part(Stuff stuff, Vector3f at, Quaternionf turn, Vector3f size) {
    }

    /**
     * @param open  tentáculos: 0 recogidos a la espalda, 1 abiertos (algo más al atacar)
     * @param wave  por dónde va su vaivén
     * @param tilt  grados que ladea la cabeza
     * @param reach 0 con los brazos caídos, 1 con las manos a los lados de lo que tiene delante
     * @param stoop 0 de pie, 1 agachado bajo un techo de dos bloques
     */
    public record Pose(double open, double wave, double tilt, double reach, double stoop) {
        /** Como espera cuando nadie lo mira. */
        public static final Pose FOLDED = new Pose(0.12, 0, 24, 0, 0);
    }

    /** De los pies al centro de la cara, y del eje de los pies a la cara, que va por delante. */
    public static final double FACE_HEIGHT = 2.38;
    public static final double FACE_FORWARD = 0.6;
    /** Lo que baja al agacharse del todo, y el hueco que necesita de pie. */
    private static final double DROP = 0.68;
    private static final double TALL = 2.8;
    private static final Vector3f HEAD = v(0.05, FACE_HEIGHT, 0.41);
    private static final Vector3f HEAD_SIZE = v(0.79, 1.05, 0.79);
    private static final int BENDS = 6;
    /** Por lado: salida, paso y punta de cada tentáculo desde la espalda; ninguno igual que su pareja. */
    private static final double[][] TENTACLES = {
            {.45, .70, -.35, 1.05, 1.25, -.55, 1.75, .55, -.20}, {.70, .30, -.45, 1.35, .75, -.30, 1.95, -.35, .15},
            {.55, -.15, -.40, 1.25, -.20, -.55, 1.45, -1.25, .05}, {.20, .85, -.50, .35, 1.45, -.75, 1.15, 1.55, -.35},
            {.60, .60, -.30, 1.30, 1.00, -.60, 1.60, .10, -.35}, {.75, .10, -.50, 1.55, .45, -.25, 2.05, .75, .05},
            {.45, -.30, -.35, 1.05, -.65, -.60, 1.80, -.85, .10}, {.30, .75, -.55, .75, 1.55, -.60, .55, 1.95, -.10}};
    private static final double TENTACLE_SIZE = 0.9;
    /** Qué piezas van unidas por los extremos, en orden: piernas, brazos y tentáculos. La 0 es la máscara. */
    static final int[][] JOINED = joined();

    private final Pose pose;
    private final List<Part> parts = new ArrayList<>();

    private FigureShape(Pose pose) {
        this.pose = pose;
    }

    /** Las piezas de esa postura: siempre las mismas y en el mismo orden, la máscara la primera. */
    public static List<Part> parts(Pose pose, double scale) {
        FigureShape f = new FigureShape(pose);
        f.mask();
        f.side(-1);
        f.side(1);
        f.trunk();
        for (int i = 0; i < TENTACLES.length; i++) {
            f.tentacle(i);
        }
        float k = (float) scale;
        return f.parts.stream().map(p -> new Part(p.stuff, new Vector3f(p.at).mul(k), p.turn, new Vector3f(p.size).mul(k))).toList();
    }

    /** Cuánto se agacha con ese hueco del suelo al techo. */
    public static double stoop(double room) {
        return Math.max(0, Math.min(1, (TALL - room) / (TALL - 2)));
    }

    private void mask() {
        Quaternionf turn = new Quaternionf().rotateX((float) Math.toRadians(12)).rotateZ((float) Math.toRadians(this.pose.tilt))
                .rotateY((float) Math.PI);
        // una cabeza de jugador cuelga de su punto: se ladea sobre su centro
        Vector3f half = v(0, HEAD_SIZE.y / 4, 0).rotate(turn);
        this.parts.add(new Part(Stuff.MASK, this.down(HEAD).add(half), turn, new Vector3f(HEAD_SIZE)));
    }

    /** Una pierna y un brazo. */
    private void side(int s) {
        Vector3f knee = this.bend(v(s * .16, .72, .16), v(s * .34, .74, .26));
        this.box(Stuff.CLOTH, this.bend(v(s * .11, 1.30, -.12), v(s * .14, .66, -.30)), knee, .13, .15);
        this.box(Stuff.CLOTH, up(knee), this.bend(v(s * .15, .05, -.10), v(s * .19, .05, -.10)), .10, .115);
        this.box(Stuff.COAL, this.bend(v(s * .15, .03, -.13), v(s * .20, .03, -.14)), this.bend(v(s * .17, .03, .16), v(s * .24, .03, .15)), .10, .06);

        Vector3f elbow = this.arm(v(s * .47, 1.30, .02), v(s * .62, .86, .10), v(s * .66, 1.62, .50));
        Vector3f wrist = this.arm(v(s * .40, .62, .34), v(s * .44, .52, .52), v(s * .37, 2.16, .80));
        Vector3f palm = this.arm(v(s * .39, .49, .38), v(s * .42, .42, .58), v(s * .34, 2.24, .92));
        this.box(Stuff.CLOTH, this.down(v(s * .30, 2.02, .16)), elbow, .10, .115);
        this.box(Stuff.CLOTH, up(elbow), wrist, .08, .09);
        this.box(Stuff.BONE, wrist, palm, .075, .09);
        Vector3f along = new Vector3f(palm).sub(wrist).normalize();
        // los dedos se abren de lado a lado de la mano: colgando, hacia delante y atrás; agarrando, de arriba abajo
        Vector3f fan = v(0, this.pose.reach, 1 - this.pose.reach);
        fan.sub(new Vector3f(along).mul(along.dot(fan))).normalize();
        for (int i = 0; i < 4; i++) {
            double k = (i - 1.5) / 1.5;
            Vector3f base = plus(palm, fan, k * .034);
            Vector3f middle = plus(plus(base, along, .22), fan, k * .06);
            this.box(Stuff.BONE, base, middle, .024, .024);
            this.box(Stuff.BONE, middle, plus(plus(middle, along, .18), fan, k * .017), .018, .018);
        }
    }

    private void trunk() {
        Vector3f waist = this.bend(v(0, 1.62, -.10), v(0, .98, -.22));
        this.box(Stuff.CLOTH, this.bend(v(0, 1.24, -.12), v(0, .60, -.30)), waist, .30, .20);
        this.box(Stuff.CLOTH, this.bend(v(0, 1.58, -.11), v(0, .94, -.23)), this.down(v(0, 2.08, .10)), .42, .22);
        this.box(Stuff.CLOTH, this.down(v(-.32, 2.05, .13)), this.down(v(.32, 2.05, .13)), .20, .10);
        this.box(Stuff.COAL, this.down(v(0, 2.02, .12)), this.down(v(0, 2.30, .34)), .10, .10);
        this.box(Stuff.COAL, this.down(v(0, 2.27, .32)), this.down(v(.03, 2.46, .42)), .09, .09);
        // los jirones de la ropa
        for (int i = -3; i <= 3; i++) {
            this.box(Stuff.CLOTH, new Vector3f(waist).add(v(i * .055, 0, -.02)),
                    new Vector3f(waist).add(v(i * .075, -.62 - .12 * (i * i % 3), -.07 - .03 * (i % 2))), .06, .02);
        }
    }

    private void tentacle(int i) {
        double[] k = TENTACLES[i];
        int s = i < 4 ? -1 : 1;
        double open = Math.max(.06, this.pose.open);
        double size = TENTACLE_SIZE * open;
        double f = this.pose.wave + i * 1.7;
        double o = .13 * this.pose.open;
        Vector3f a = this.down(v(s * .07, 2.09 - .09 * (i % 4), 0));
        Vector3f b = new Vector3f(a).add(v(s * k[0] * size, k[1] * size + o * .4 * Math.sin(f), k[2] * size));
        Vector3f c = new Vector3f(a).add(v(s * k[3] * size + o * Math.sin(f * 1.3), k[4] * size + o * Math.cos(f), k[5] * size));
        Vector3f d = new Vector3f(a).add(v(s * k[6] * size + o * 1.8 * Math.cos(f), k[7] * size + o * 2.2 * Math.sin(f * .9),
                k[8] * size + o * Math.sin(f)));
        Vector3f from = a;
        for (int j = 1; j <= BENDS; j++) {
            float t = (float) j / BENDS;
            float u = 1 - t;
            Vector3f to = new Vector3f(a).mul(u * u * u).add(new Vector3f(b).mul(3 * u * u * t)).add(new Vector3f(c).mul(3 * u * t * t))
                    .add(new Vector3f(d).mul(t * t * t));
            double thick = .085 - .065 * (j - 1) / (BENDS - 1);
            this.box(Stuff.TENTACLE, from, to, thick, thick);
            from = to;
        }
    }

    /** Una caja de a a b, con ese ancho y ese fondo. */
    private void box(Stuff stuff, Vector3f a, Vector3f b, double width, double depth) {
        Vector3f y = new Vector3f(b).sub(a);
        float length = Math.max(.01F, y.length());
        y.normalize();
        Vector3f z = new Vector3f(0, 0, 1);
        if (Math.abs(y.dot(z)) > .95F) {
            z.set(0, 1, 0);
        }
        z.sub(new Vector3f(y).mul(y.dot(z))).normalize();
        Quaternionf turn = new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(y).cross(z), y, z)).normalize();
        Vector3f corner = v(-width / 2, 0, -depth / 2).rotate(turn).add(a);
        this.parts.add(new Part(stuff, corner, turn, v(width, length, depth)));
    }

    /** De pie o agachado. */
    private Vector3f bend(Vector3f standing, Vector3f stooped) {
        return standing.lerp(stooped, (float) this.pose.stoop, new Vector3f());
    }

    /** Lo que al agacharse solo baja. */
    private Vector3f down(Vector3f at) {
        return new Vector3f(at).sub(0, (float) (DROP * this.pose.stoop), 0);
    }

    private Vector3f arm(Vector3f standing, Vector3f stooped, Vector3f grabbing) {
        return this.bend(standing, stooped).lerp(this.down(grabbing), (float) this.pose.reach);
    }

    private static Vector3f up(Vector3f joint) {
        return new Vector3f(joint).add(0, .03F, 0);
    }

    private static Vector3f plus(Vector3f at, Vector3f way, double much) {
        return new Vector3f(way).mul((float) much).add(at);
    }

    private static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    private static int[][] joined() {
        int side = 14;
        int tentacles = 1 + 2 * side + 12;
        int[][] out = new int[4 + TENTACLES.length][];
        for (int s = 0; s < 2; s++) {
            int first = 1 + s * side;
            out[s * 2] = new int[]{first, first + 1};
            out[s * 2 + 1] = new int[]{first + 3, first + 4, first + 5};
        }
        for (int i = 0; i < TENTACLES.length; i++) {
            out[4 + i] = new int[BENDS];
            for (int j = 0; j < BENDS; j++) {
                out[4 + i][j] = tentacles + i * BENDS + j;
            }
        }
        return out;
    }
}
