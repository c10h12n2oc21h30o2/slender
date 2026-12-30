package dev.two.slender.logic;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.two.slender.logic.PhonePose.Angles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * La figura de packs/bedrock tal como la monta un móvil: huesos, animación y guiones. En los archivos la cara mira a −Z y su
 * derecha es −X; un giro (a, b, c) es Rz(−c)·Ry(b)·Rx(−a), y el de la animación se suma, número a número, al del hueso.
 */
final class PhoneFigure {
    /** Una caja, en bloques y con los ejes de {@link FigureShape}: el centro de su base, el de su punta, a lo ancho y al frente. */
    record Box(String bone, boolean pale, Vector3f base, Vector3f tip, Vector3f wide, Vector3f front, Vector3f size) {
    }

    static final Path PACK = Path.of("packs/bedrock");
    private static final float PIXELS = 16;
    final JsonObject entity = json("entity/hueco.entity.json").getAsJsonObject("minecraft:client_entity").getAsJsonObject("description");
    final Map<String, JsonObject> geometries = new LinkedHashMap<>();
    final JsonObject animations = json("animations/hueco.animation.json").getAsJsonObject("animations");
    final JsonObject controllers = json("render_controllers/hueco.render_controllers.json").getAsJsonObject("render_controllers");
    final Molang molang = new Molang();

    PhoneFigure() {
        for (JsonElement g : json("models/entity/hueco.geo.json").getAsJsonArray("minecraft:geometry")) {
            this.geometries.put(g.getAsJsonObject().getAsJsonObject("description").get("identifier").getAsString(), g.getAsJsonObject());
        }
        this.query("target_y_rotation", 0);
        this.query("life_time", 0);
        this.query("delta_time", 1 / 60F);
        this.query("mark_variant", 0);
        this.query("variant", 0);
        this.script("initialize");
    }

    static JsonObject json(String file) {
        try {
            return JsonParser.parseString(Files.readString(PACK.resolve(file))).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void query(String name, float value) {
        this.molang.values.put("query." + name, value);
    }

    private void script(String when) {
        for (JsonElement line : this.entity.getAsJsonObject("scripts").getAsJsonArray(when)) {
            this.molang.run(line.getAsString());
        }
    }

    /** Le llega esa postura. */
    void news(Angles head, Angles body) {
        this.query("mark_variant", head.number());
        this.query("variant", body.number());
    }

    /** Pinta un fotograma, tantos segundos después del anterior. */
    List<Box> frame(float seconds) {
        this.query("delta_time", seconds);
        this.query("life_time", this.molang.values.get("query.life_time") + seconds);
        this.script("pre_animation");
        return this.boxes();
    }

    List<Box> boxes() {
        List<Box> out = new ArrayList<>();
        this.geometries.forEach((id, g) -> this.boxes(g, id.endsWith("palido"), out));
        return out;
    }

    private void boxes(JsonObject geometry, boolean pale, List<Box> out) {
        Map<String, Matrix4f> bones = new LinkedHashMap<>();
        for (JsonElement e : geometry.getAsJsonArray("bones")) {
            JsonObject bone = e.getAsJsonObject();
            String name = bone.get("name").getAsString();
            Vector3f pivot = vector(bone, "pivot", 0);
            Vector3f turn = vector(bone, "rotation", 0).add(this.channel(name, "rotation", 0));
            Vector3f moved = new Vector3f(pivot).add(this.channel(name, "position", 0));
            Matrix4f m = bone.has("parent") ? new Matrix4f(bones.get(bone.get("parent").getAsString())) : new Matrix4f();
            m.translate(moved).scale(this.channel(name, "scale", 1)).mul(rotation(turn)).translate(pivot.negate());
            bones.put(name, m);
            if (bone.has("cubes")) {
                bone.getAsJsonArray("cubes").forEach(c -> out.add(box(name, pale, m, c.getAsJsonObject())));
            }
        }
    }

    private static Box box(String bone, boolean pale, Matrix4f parent, JsonObject cube) {
        Vector3f pivot = vector(cube, "pivot", 0);
        Matrix4f m = new Matrix4f(parent).translate(pivot).mul(rotation(vector(cube, "rotation", 0))).translate(new Vector3f(pivot).negate());
        Vector3f origin = vector(cube, "origin", 0);
        Vector3f size = vector(cube, "size", 0);
        Vector3f base = m.transformPosition(new Vector3f(origin.x + size.x / 2, origin.y, origin.z + size.z / 2));
        Vector3f tip = m.transformPosition(new Vector3f(origin.x + size.x / 2, origin.y + size.y, origin.z + size.z / 2));
        Vector3f wide = m.transformDirection(new Vector3f(size.x, 0, 0));
        Vector3f front = m.transformDirection(new Vector3f(0, 0, -size.z));
        Vector3f real = new Vector3f(wide.length(), tip.distance(base), front.length()).div(PIXELS);
        return new Box(bone, pale, java(base).div(PIXELS), java(tip).div(PIXELS), java(wide).normalize(), java(front).normalize(), real);
    }

    /** De los ejes del archivo a los de {@link FigureShape}, que mira a +Z. */
    private static Vector3f java(Vector3f v) {
        v.z = -v.z;
        return v;
    }

    private static Matrix4f rotation(Vector3f file) {
        return new Matrix4f().rotateZ((float) Math.toRadians(-file.z)).rotateY((float) Math.toRadians(file.y)).rotateX((float) Math.toRadians(-file.x));
    }

    /** Lo que le hace la animación a ese hueso. */
    Vector3f channel(String bone, String channel, float nothing) {
        Vector3f out = new Vector3f(nothing);
        for (JsonElement id : this.entity.getAsJsonObject("scripts").getAsJsonArray("animate")) {
            JsonObject bones = this.animations.getAsJsonObject(this.entity.getAsJsonObject("animations").get(id.getAsString()).getAsString())
                    .getAsJsonObject("bones");
            if (bones.has(bone) && bones.getAsJsonObject(bone).has(channel)) {
                JsonElement v = bones.getAsJsonObject(bone).get(channel);
                for (int i = 0; i < 3; i++) {
                    JsonElement one = v.isJsonArray() ? v.getAsJsonArray().get(i) : v;
                    out.setComponent(i, one.getAsJsonPrimitive().isNumber() ? one.getAsFloat() : this.molang.run(one.getAsString()));
                }
            }
        }
        return out;
    }

    static Vector3f vector(JsonObject from, String key, float nothing) {
        JsonArray a = from.getAsJsonArray(key);
        return a == null ? new Vector3f(nothing) : new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }
}
