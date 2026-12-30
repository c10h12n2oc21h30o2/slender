package dev.two.slender.logic;

import dev.two.slender.logic.FigureShape.Part;
import dev.two.slender.logic.FigureShape.Pose;
import dev.two.slender.logic.FigureShape.Stuff;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import static org.junit.jupiter.api.Assertions.*;

class FigureShapeTest {
    private static final Pose STANDING = new Pose(1, 0, 24, 0, 0);

    private static List<Pose> poses() {
        Random r = new Random(7);
        List<Pose> out = new ArrayList<>(List.of(STANDING, Pose.FOLDED, new Pose(1.2, 3, -30, 1, 0), new Pose(0, 0, 0, 1, 1)));
        for (int i = 0; i < 300; i++) {
            out.add(new Pose(r.nextDouble() * 1.3, r.nextDouble() * 20, r.nextDouble() * 80 - 40, r.nextDouble(), r.nextDouble()));
        }
        return out;
    }

    /** Un punto de la pieza: x, y, z de 0 a 1 dentro de su caja. */
    private static Vector3f point(Part p, double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z).mul(p.size()).rotate(p.turn()).add(p.at());
    }

    private static Vector3f start(Part p) {
        return point(p, 0.5, 0, 0.5);
    }

    private static Vector3f end(Part p) {
        return point(p, 0.5, 1, 0.5);
    }

    private static double[] rangeY(List<Part> parts, Predicate<Part> which) {
        double low = 99;
        double high = -99;
        for (Part p : parts) {
            if (which.test(p)) {
                for (int i = 0; i < 8; i++) {
                    // la cabeza de jugador cuelga de su punto: de -0,5 a 0 de alto y centrada
                    Vector3f v = p.stuff() == Stuff.MASK ? point(p, (i & 1) - 0.5 == 0 ? 0 : ((i & 1) - 0.5) / 2, (i & 2) / 2 * -0.5, ((i & 4) / 4 - 0.5) / 2)
                            : point(p, i & 1, (i & 2) / 2, (i & 4) / 4);
                    low = Math.min(low, v.y);
                    high = Math.max(high, v.y);
                }
            }
        }
        return new double[]{low, high};
    }

    private static boolean body(Part p) {
        return p.stuff() != Stuff.TENTACLE;
    }

    @Test
    void samePiecesInTheSameOrderWhateverThePose() {
        List<Stuff> first = FigureShape.parts(STANDING, 1).stream().map(Part::stuff).toList();
        assertTrue(first.size() <= 90, "una entidad por pieza: " + first.size());
        assertEquals(1, first.stream().filter(s -> s == Stuff.MASK).count());
        for (Pose p : poses()) {
            assertEquals(first, FigureShape.parts(p, 1).stream().map(Part::stuff).toList());
        }
    }

    @Test
    void everyPieceCanBeDrawn() {
        for (Pose pose : poses()) {
            for (Part p : FigureShape.parts(pose, 1)) {
                assertTrue(p.at().isFinite() && p.size().isFinite() && p.turn().isFinite(), pose + " " + p);
                assertTrue(p.size().x > 0.005 && p.size().y > 0.005 && p.size().z > 0.005, "sin grosor: " + pose + " " + p);
                assertEquals(1, p.turn().lengthSquared(), 1e-3);
            }
        }
    }

    /** Los sustos solo lo ponen donde hay 2,65 libres, y no puede hundirse en el suelo. */
    @Test
    void standsWithinItsHeight() {
        for (Pose p : poses()) {
            double[] y = rangeY(FigureShape.parts(new Pose(p.open(), p.wave(), p.tilt(), p.reach(), 0), 1), FigureShapeTest::body);
            assertTrue(y[0] >= -0.03, "bajo el suelo: " + y[0] + " " + p);
            assertTrue(y[1] <= 2.78, "demasiado alto: " + y[1] + " " + p);
        }
    }

    @Test
    void stoopsUnderATwoBlockCeiling() {
        for (Pose p : poses()) {
            double[] y = rangeY(FigureShape.parts(new Pose(p.open(), p.wave(), p.tilt(), 0, 1), 1), FigureShapeTest::body);
            assertTrue(y[0] >= -0.03, "bajo el suelo: " + y[0] + " " + p);
            assertTrue(y[1] <= 2.08, "da en el techo: " + y[1] + " " + p);
        }
    }

    /** La muerte y el susto en la cara ponen sus ojos a la altura de los del jugador. */
    @Test
    void theFaceIsWhereTheScenesExpectIt() {
        Part mask = FigureShape.parts(STANDING, 1).stream().filter(p -> p.stuff() == Stuff.MASK).findFirst().orElseThrow();
        Vector3f middle = point(mask, 0, -0.25, 0);
        assertEquals(FigureShape.FACE_HEIGHT, middle.y, 0.04);
        // girada media vuelta: la cara de una cabeza de jugador mira a su -Z
        Vector3f front = point(mask, 0, -0.25, -0.25);
        assertEquals(FigureShape.FACE_FORWARD, front.z, 0.05);
        assertEquals(0, middle.x, 0.15);
    }

    @Test
    void limbsStayJoined() {
        for (Pose pose : poses()) {
            List<Part> parts = FigureShape.parts(pose, 1);
            for (int[] chain : FigureShape.JOINED) {
                for (int i = 0; i + 1 < chain.length; i++) {
                    double gap = end(parts.get(chain[i])).distance(start(parts.get(chain[i + 1])));
                    assertTrue(gap < 0.09, "hueco de " + gap + " entre " + chain[i] + " y " + chain[i + 1] + " " + pose);
                }
            }
        }
        assertTrue(FigureShape.JOINED.length >= 12, "dos brazos, dos piernas y ocho tentáculos");
    }

    @Test
    void tentaclesFoldAndUnfold() {
        assertTrue(width(new Pose(0, 0, 24, 0, 0)) < 0.45, "recogidos: " + width(new Pose(0, 0, 24, 0, 0)));
        assertTrue(width(Pose.FOLDED) < 0.7, "recogidos: " + width(Pose.FOLDED));
        assertTrue(width(STANDING) > 1.5, "abiertos: " + width(STANDING));
    }

    private static double width(Pose pose) {
        return FigureShape.parts(pose, 1).stream().filter(p -> p.stuff() == Stuff.TENTACLE)
                .mapToDouble(p -> Math.max(Math.abs(start(p).x), Math.abs(end(p).x))).max().orElseThrow();
    }

    /** Se lanza a por ti: las garras pasan a los lados de tu cabeza, a la altura de la suya. */
    @Test
    void reachesForWhatIsInFront() {
        List<Part> hands = FigureShape.parts(new Pose(1, 0, 24, 1, 0), 1).stream().filter(p -> p.stuff() == Stuff.BONE).toList();
        double far = hands.stream().mapToDouble(p -> end(p).z).max().orElseThrow();
        assertTrue(far > 1.05, "no llega: " + far);
        for (Part p : hands) {
            assertTrue(Math.abs(end(p).x) > 0.16, "le tapa la cara: " + end(p));
            assertEquals(FigureShape.FACE_HEIGHT, end(p).y, 0.45);
        }
        List<Part> hanging = FigureShape.parts(STANDING, 1).stream().filter(p -> p.stuff() == Stuff.BONE).toList();
        assertTrue(hanging.stream().allMatch(p -> end(p).y < 0.55), "de pie le cuelgan casi hasta el suelo");
    }

    @Test
    void scalesAsAWhole() {
        List<Part> one = FigureShape.parts(STANDING, 1);
        List<Part> two = FigureShape.parts(STANDING, 2);
        for (int i = 0; i < one.size(); i++) {
            assertEquals(0, new Vector3f(one.get(i).at()).mul(2).distance(two.get(i).at()), 1e-4);
            assertEquals(0, new Vector3f(one.get(i).size()).mul(2).distance(two.get(i).size()), 1e-4);
        }
    }

    /** Cuánto se agacha según el hueco que tenga encima. */
    @Test
    void stoopFollowsTheCeiling() {
        assertEquals(0, FigureShape.stoop(3), 1e-9);
        assertEquals(0, FigureShape.stoop(2.8), 1e-9);
        assertEquals(1, FigureShape.stoop(2), 1e-9);
        assertEquals(1, FigureShape.stoop(1.5), 1e-9);
        assertTrue(FigureShape.stoop(2.5) > 0 && FigureShape.stoop(2.5) < 1);
    }
}
