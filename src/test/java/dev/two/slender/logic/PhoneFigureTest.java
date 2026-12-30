package dev.two.slender.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.two.slender.logic.FigureShape.Part;
import dev.two.slender.logic.FigureShape.Pose;
import dev.two.slender.logic.FigureShape.Stuff;
import dev.two.slender.logic.PhoneFigure.Box;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** La figura del móvil, leída de los archivos del paquete, contra la de Java. */
class PhoneFigureTest {
    private static final String SWAY = "variable.mece";

    /** En esa postura, recién llegado y sin mecerse. */
    private static List<Box> still(Pose p) {
        PhoneFigure f = new PhoneFigure();
        f.news(PhonePose.head(p), PhonePose.body(p, 0));
        f.frame(0.016F);
        f.molang.values.put(SWAY, 0F);
        return f.boxes();
    }

    /** Las de Java, dichas igual. */
    private static List<Box> java(Pose p) {
        List<Box> out = new ArrayList<>();
        for (Part part : FigureShape.parts(p, 1)) {
            Vector3f size = new Vector3f(part.size());
            Vector3f up = new Vector3f(0, 1, 0).rotate(part.turn());
            Vector3f wide = new Vector3f(1, 0, 0).rotate(part.turn());
            Vector3f front = new Vector3f(0, 0, 1).rotate(part.turn());
            Vector3f base;
            if (part.stuff() == Stuff.MASK) {
                // la cabeza de jugador cuelga de su punto, mide la mitad y mira hacia atrás
                size.div(2);
                front.negate();
                base = new Vector3f(part.at()).sub(new Vector3f(up).mul(size.y));
            } else {
                base = new Vector3f(size.x / 2, 0, size.z / 2).rotate(part.turn()).add(part.at());
            }
            out.add(new Box(part.stuff().name(), part.stuff() == Stuff.MASK || part.stuff() == Stuff.BONE, base,
                    new Vector3f(up).mul(size.y).add(base), wide, front, size));
        }
        return out;
    }

    /** Lo más que se separa una caja de la suya; cada una del móvil hace de una sola de Java. */
    private static double worst(Pose p, List<Box> phone) {
        List<Box> left = new ArrayList<>(phone);
        double worst = 0;
        for (Box j : java(p)) {
            Box best = null;
            double least = 9;
            for (Box b : left) {
                // la palma del móvil no encoge: si le sobra, se mete dentro del antebrazo, y ahí no se ve
                boolean palm = b.bone().startsWith("mano") && b.size().x > 0.07;
                double off = Math.max(palm ? 0 : b.base().distance(j.base()), b.tip().distance(j.tip()));
                if (off < least && b.pale() == j.pale()) {
                    least = off;
                    best = b;
                }
            }
            assertTrue(best != null, "sin pareja: " + j);
            left.remove(best);
            worst = Math.max(worst, least);
            assertEquals(j.size().x, best.size().x, 0.01, best.bone());
            assertEquals(j.size().z, best.size().z, 0.01, best.bone());
            if (Math.abs(j.size().x - j.size().z) > 0.02) {
                assertTrue(Math.abs(best.wide().dot(j.wide())) > 0.97, best.bone() + " va girada: " + best.wide() + " y no " + j.wide());
            }
        }
        // de más, solo el gorro de la máscara
        left.removeIf(b -> b.bone().equals("mascara"));
        assertEquals(List.of(), left);
        return worst;
    }

    @Test
    void measuresTheSameInEveryPosture() {
        for (double stoop : new double[]{0, 1}) {
            for (double reach : new double[]{0, 0.5, 1}) {
                Pose p = new Pose(1, 0, 0, reach, stoop);
                assertEquals(0, worst(p, still(p)), 0.025, "se separa en " + p);
            }
        }
    }

    @Test
    void measuresTheSameOnTheWay() {
        for (double stoop : new double[]{0, 0.375, 0.7, 1}) {
            for (double reach : new double[]{0, 0.2, 0.35, 0.65, 0.8, 1}) {
                Pose p = new Pose(1, 0, 0, reach, stoop);
                assertEquals(0, worst(p, still(p)), 0.04, "se separa en " + p);
            }
        }
    }

    @Test
    void foldsItsTentacles() {
        assertEquals(0, worst(new Pose(0.12, 0, 0, 0, 0), thick(still(new Pose(0.12, 0, 0, 0, 0)))), 0.03);
    }

    /** Recogidos, en el móvil también adelgazan: eso no se mira. */
    private static List<Box> thick(List<Box> boxes) {
        return boxes.stream().map(b -> !b.bone().startsWith("tentaculo") ? b
                : new Box(b.bone(), b.pale(), b.base(), b.tip(), b.wide(), b.front(), new Vector3f(b.size()).div(0.12F))).toList();
    }

    @Test
    void tiltsItsHeadToTheSameSide() {
        for (double tilt : new double[]{-36, -14, 24}) {
            for (double stoop : new double[]{0, 1}) {
                Pose p = new Pose(1, 0, tilt, 0, stoop);
                Box mine = still(p).stream().filter(b -> b.bone().equals("mascara")).findFirst().orElseThrow();
                Box theirs = java(p).get(0);
                assertEquals(0, mine.base().distance(theirs.base()), 0.015, "ladeada " + tilt);
                assertEquals(1, mine.front().dot(theirs.front()), 1e-3, "mira a otro lado: " + mine.front() + " y no " + theirs.front());
                assertEquals(1, new Vector3f(mine.tip()).sub(mine.base()).normalize().dot(new Vector3f(theirs.tip()).sub(theirs.base()).normalize()), 1e-3);
            }
        }
    }

    /** Hasta que llega la primera postura no se pinta: si no, saldría de golpe con otra. */
    @Test
    void nothingBeforeTheFirstNews() {
        PhoneFigure f = new PhoneFigure();
        f.frame(0.016F).forEach(b -> assertEquals(0, b.size().length(), 1e-6));
        f.news(PhonePose.head(Pose.FOLDED), PhonePose.body(Pose.FOLDED, 0));
        assertTrue(f.frame(0.016F).get(0).size().length() > 0.05);
    }

    /** Llega en los ticks que se le dicen, sin pasarse, vaya el móvil fino o a tirones. */
    @Test
    void glidesToTheNextPosture() {
        for (int fps : new int[]{12, 30, 60}) {
            PhoneFigure f = new PhoneFigure();
            f.news(PhonePose.head(new Pose(0, 0, 0, 0, 0)), PhonePose.body(new Pose(0, 0, 0, 0, 0), 0));
            f.frame(1F / fps);
            f.news(PhonePose.head(new Pose(1, 0, 0, 1, 0)), PhonePose.body(new Pose(1, 0, 0, 1, 0), 14));
            double before = 0;
            for (int i = 0; i < Math.ceil(0.7 * fps); i++) {
                f.frame(1F / fps);
                double now = f.molang.values.get("variable.alarga");
                assertTrue(now >= before && now <= 1.0001, fps + " fotogramas: " + before + " → " + now);
                before = now;
            }
            assertTrue(before > 0.9, "a " + fps + " fotogramas no llega: " + before);
        }
    }

    /** En el móvil, un hueso que gira y se estira a la vez se estira en los ejes de su padre: se tuerce. */
    @Test
    void neverTurnsAndStretchesTheSameBone() {
        PhoneFigure f = new PhoneFigure();
        f.news(PhonePose.head(new Pose(1, 0, 9, 0.7, 0.6)), PhonePose.body(new Pose(1, 0, 9, 0.7, 0.6), 0));
        f.frame(0.016F);
        for (JsonObject g : f.geometries.values()) {
            for (JsonElement e : g.getAsJsonArray("bones")) {
                String name = e.getAsJsonObject().get("name").getAsString();
                Vector3f s = f.channel(name, "scale", 1);
                boolean even = Math.abs(s.x - s.y) < 1e-5 && Math.abs(s.y - s.z) < 1e-5;
                Vector3f turn = PhoneFigure.vector(e.getAsJsonObject(), "rotation", 0).add(f.channel(name, "rotation", 0));
                assertTrue(even || turn.length() < 1e-6, name);
            }
        }
    }

    /** Se mecen, sin soltarse por las juntas. */
    @Test
    void sways() {
        PhoneFigure f = new PhoneFigure();
        f.news(PhonePose.head(Pose.FOLDED), PhonePose.body(new Pose(1, 0, 0, 0, 0), 0));
        List<Vector3f> tips = new ArrayList<>();
        double most = 0;
        for (int i = 0; i < 60; i++) {
            List<Box> arm = f.frame(0.05F).stream().filter(b -> b.bone().startsWith("tentaculo_1")).toList();
            assertEquals(6, arm.size());
            for (int j = 1; j < 6; j++) {
                assertEquals(0, arm.get(j).base().distance(arm.get(j - 1).tip()), 1e-3);
            }
            Vector3f tip = arm.get(5).tip();
            most = Math.max(most, tips.stream().mapToDouble(tip::distance).max().orElse(0));
            tips.add(tip);
        }
        assertTrue(most > 0.15 && most < 0.9, "la punta se mueve " + most + " bloques");
    }

    /** Si algo cae fuera de la caja que se declara, el móvil deja de pintarlo entero cuando esa caja no se ve. */
    @Test
    void fitsInItsBounds() {
        PhoneFigure f = new PhoneFigure();
        Pose p = new Pose(1.2, 0, 0, 1, 0);
        f.news(PhonePose.head(p), PhonePose.body(p, 0));
        for (JsonObject g : f.geometries.values()) {
            JsonObject d = g.getAsJsonObject("description");
            double half = d.get("visible_bounds_width").getAsDouble() / 2;
            double high = d.get("visible_bounds_height").getAsDouble() / 2;
            double middle = PhoneFigure.vector(d, "visible_bounds_offset", 0).y;
            for (int i = 0; i < 40; i++) {
                for (Box b : f.frame(0.05F)) {
                    assertTrue(Math.hypot(b.tip().x, b.tip().z) < half && Math.abs(b.tip().y - middle) < high, b.toString());
                }
            }
        }
    }

    /** Un nombre mal puesto no da error en el móvil: simplemente no se ve. */
    @Test
    void everyNameIsThere() {
        PhoneFigure f = new PhoneFigure();
        assertEquals("slender:hueco", f.entity.get("identifier").getAsString());
        f.entity.getAsJsonObject("geometry").entrySet().forEach(e -> assertTrue(f.geometries.containsKey(e.getValue().getAsString()), e.toString()));
        f.entity.getAsJsonObject("animations").entrySet().forEach(e -> assertTrue(f.animations.has(e.getValue().getAsString()), e.toString()));
        f.entity.getAsJsonArray("render_controllers").forEach(c -> assertTrue(f.controllers.has(c.getAsString()), c.toString()));
        for (Map.Entry<String, JsonElement> e : f.entity.getAsJsonObject("textures").entrySet()) {
            assertTrue(Files.exists(PhoneFigure.PACK.resolve(e.getValue().getAsString() + ".png")), e.toString());
        }
        for (Map.Entry<String, JsonElement> c : f.controllers.entrySet()) {
            JsonObject o = c.getValue().getAsJsonObject();
            assertTrue(f.entity.getAsJsonObject("geometry").has(o.get("geometry").getAsString().replace("Geometry.", "")), c.toString());
        }
        for (JsonElement id : f.entity.getAsJsonObject("scripts").getAsJsonArray("animate")) {
            JsonObject bones = f.animations.getAsJsonObject(f.entity.getAsJsonObject("animations").get(id.getAsString()).getAsString()).getAsJsonObject("bones");
            List<String> names = new ArrayList<>();
            for (JsonObject g : f.geometries.values()) {
                g.getAsJsonArray("bones").forEach(b -> names.add(b.getAsJsonObject().get("name").getAsString()));
            }
            assertTrue(names.containsAll(bones.keySet()), "la animación mueve huesos que no hay: " + bones.keySet());
        }
    }
}
