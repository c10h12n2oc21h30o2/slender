package dev.two.slender.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record Hub(String world, Loc spawn, Zone exit, Map<String, Zone> doors) {
    public Hub(String world, Loc spawn, Zone exit, Map<String, Zone> doors) {
        doors = Collections.unmodifiableMap(new LinkedHashMap<>(doors));
        this.world = world;
        this.spawn = spawn;
        this.exit = exit;
        this.doors = doors;
    }

    public Optional<String> doorAt(double x, double y, double z) {
        for (Map.Entry entry : this.doors.entrySet()) {
            if (((Zone)entry.getValue()).contains(x, y, z)) {
                return Optional.of((String)entry.getKey());
            }
        }

        return Optional.empty();
    }

    public boolean inExit(double x, double y, double z) {
        return this.exit != null && this.exit.contains(x, y, z);
    }

    public Hub withSpawn(Loc spawn) {
        return new Hub(this.world, spawn, this.exit, this.doors);
    }

    public Hub withExit(Zone exit) {
        return new Hub(this.world, this.spawn, exit, this.doors);
    }

    public Hub withDoor(String name, Zone door) {
        LinkedHashMap<String, Zone> doors = new LinkedHashMap<>(this.doors);
        doors.put(name, door);
        return new Hub(this.world, this.spawn, this.exit, doors);
    }

    public Hub withoutDoor(String name) {
        LinkedHashMap<String, Zone> doors = new LinkedHashMap<>(this.doors);
        doors.remove(name);
        return new Hub(this.world, this.spawn, this.exit, doors);
    }

    public Hub withDoorsFrom(Hub other) {
        if (other == null) {
            return this;
        } else {
            LinkedHashMap<String, Zone> doors = new LinkedHashMap<>(this.doors);
            Map<String, Zone> map = other.doors();
            Objects.requireNonNull(doors);
            map.forEach(doors::putIfAbsent);
            return new Hub(this.world, this.spawn, this.exit, doors);
        }
    }

    public Map<String, Object> toMap() {
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        out.put("world", this.world);
        out.put("spawn", this.spawn.serialize());
        if (this.exit != null) {
            out.put("exit", this.exit.serialize());
        }

        ArrayList<String> list = new ArrayList<>();
        this.doors.forEach((text, zone) -> {
            list.add(text + "|" + zone.serialize());
        });
        out.put("doors", list);
        return out;
    }

    public static Hub fromMap(Map<String, ?> m) {
        Object world = m.get("world");
        Object spawn = m.get("spawn");
        Object exit = m.get("exit");
        Object doors = m.get("doors");
        if (world != null && spawn != null) {
            LinkedHashMap<String, Zone> out = new LinkedHashMap<>();
            if (doors instanceof List) {
                List list = (List)doors;
                for (Object o : list) {
                    String[] split = o.toString().split("\\|", 2);
                    if (split.length == 2) {
                        out.put(split[0], Zone.parse(split[1]));
                    }
                }
            }

            return new Hub(world.toString(), Loc.parse(spawn.toString()), exit == null ? null : Zone.parse(exit.toString()), out);
        } else {
            throw new IllegalArgumentException("hub.yml incompleto");
        }
    }

    public String world() {
        return this.world;
    }

    public Loc spawn() {
        return this.spawn;
    }

    public Zone exit() {
        return this.exit;
    }

    public Map<String, Zone> doors() {
        return this.doors;
    }
}
