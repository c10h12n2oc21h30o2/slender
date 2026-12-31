package dev.two.slender.player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SnapshotCodec {
    private SnapshotCodec() {
    }

    public static Map<String, Object> toMap(PlayerSnapshot snapshot) {
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        out.put("items", snapshot.itemsBase64());
        out.put("level", snapshot.level());
        out.put("exp", (double)snapshot.exp());
        out.put("health", snapshot.health());
        out.put("food", snapshot.food());
        out.put("saturation", (double)snapshot.saturation());
        out.put("game-mode", snapshot.gameMode());
        out.put("walk-speed", (double)snapshot.walkSpeed());
        out.put("fly-speed", (double)snapshot.flySpeed());
        out.put("allow-flight", snapshot.allowFlight());
        out.put("effects", new ArrayList<>(snapshot.effects()));
        out.put("location", snapshot.location());
        out.put("view-distance", snapshot.viewDistance());
        out.put("send-view-distance", snapshot.sendViewDistance());
        return out;
    }

    public static PlayerSnapshot fromMap(Map<String, ?> map) {
        Object o = map.get("effects");
        List<String> effects = o instanceof List<?> x ? x.stream().map(Object::toString).toList() : List.of();
        return new PlayerSnapshot(String.valueOf(map.get("items")), num(map, "level", 0).intValue(),
                num(map, "exp", 0).floatValue(), num(map, "health", 20).doubleValue(), num(map, "food", 20).intValue(),
                num(map, "saturation", 5).floatValue(),
                map.get("game-mode") == null ? "SURVIVAL" : String.valueOf(map.get("game-mode")),
                num(map, "walk-speed", 0.2).floatValue(), num(map, "fly-speed", 0.1).floatValue(),
                Boolean.TRUE.equals(map.get("allow-flight")), effects, String.valueOf(map.get("location")),
                num(map, "view-distance", -1).intValue(), num(map, "send-view-distance", -1).intValue());
    }

    private static Number num(Map<String, ?> map, String key, Number fallback) {
        Object o = map.get(key);
        Number out;
        if (o instanceof Number number) {
            out = number;
        } else {
            out = fallback;
        }

        return out;
    }
}
