package dev.two.slender.map;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ArenaMap(String id, String displayName, String world, BlockPos origin, BlockPos min, BlockPos max, Loc lobby, List<Loc> spawns, List<PageSpot> pageSpots, List<BlockPos> batterySpots, List<BlockPos> gate, String gateBlock, BlockPos exitMin, BlockPos exitMax, long seed, Ambience ambience) {
    public static final BlockPos UNSET = new BlockPos(0, -9999, 0);

    public ArenaMap(String id, String displayName, String world, BlockPos origin, BlockPos min, BlockPos max, Loc lobby, List<Loc> spawns, List<PageSpot> pageSpots, List<BlockPos> batterySpots, List<BlockPos> gate, String gateBlock, BlockPos exitMin, BlockPos exitMax, long seed, Ambience ambience) {
        spawns = List.copyOf(spawns);
        pageSpots = List.copyOf(pageSpots);
        batterySpots = List.copyOf(batterySpots);
        gate = List.copyOf(gate);
        if (ambience == null) {
            ambience = Ambience.NONE;
        }

        this.id = id;
        this.displayName = displayName;
        this.world = world;
        this.origin = origin;
        this.min = min;
        this.max = max;
        this.lobby = lobby;
        this.spawns = spawns;
        this.pageSpots = pageSpots;
        this.batterySpots = batterySpots;
        this.gate = gate;
        this.gateBlock = gateBlock;
        this.exitMin = exitMin;
        this.exitMax = exitMax;
        this.seed = seed;
        this.ambience = ambience;
    }

    public ArenaMap(String id, String displayName, String world, BlockPos origin, BlockPos min, BlockPos max, Loc lobby, List<Loc> spawns, List<PageSpot> pageSpots, List<BlockPos> batterySpots, List<BlockPos> gate, String gateBlock, BlockPos exitMin, BlockPos exitMax, long seed) {
        this(id, displayName, world, origin, min, max, lobby, spawns, pageSpots, batterySpots, gate, gateBlock, exitMin, exitMax, seed, Ambience.NONE);
    }

    public static ArenaMap draft(String id, String name, String world, BlockPos origin) {
        return new ArenaMap(id, name, world, origin, origin.offset(-60, -20, -60), origin.offset(60, 60, 60), new Loc(origin.x() + 0.5, (double)origin.y(), origin.z() + 0.5, 0.0F), List.of(), List.of(), List.of(), List.of(), "minecraft:air", UNSET, UNSET, 0L);
    }

    public int fallY() {
        return Math.min(this.min.y(), this.origin.y() - 12);
    }

    public Zone roamArea() {
        int minX = this.min.x() + 2;
        int minZ = this.min.z() + 2;
        int maxX = this.max.x() - 2;
        int maxZ = this.max.z() - 2;
        if (!this.gate.isEmpty()) {
            int gateX = this.gate.get(0).x();
            int gateZ = this.gate.get(0).z();
            boolean alongX = this.gate.stream().allMatch((pos) -> {
                return pos.z() == gateZ;
            });
            boolean alongZ = this.gate.stream().allMatch((pos) -> {
                return pos.x() == gateX;
            });
            int z = Math.min(this.max.z() - gateZ, gateZ - this.min.z());
            int x = Math.min(this.max.x() - gateX, gateX - this.min.x());
            if (alongX && (!alongZ || z <= x) && z <= 12) {
                if (gateZ * 2 > this.min.z() + this.max.z()) {
                    maxZ = Math.min(maxZ, gateZ - 1);
                } else {
                    minZ = Math.max(minZ, gateZ + 1);
                }
            } else if (alongZ && x <= 12) {
                if (gateX * 2 > this.min.x() + this.max.x()) {
                    maxX = Math.min(maxX, gateX - 1);
                } else {
                    minX = Math.max(minX, gateX + 1);
                }
            }
        }

        return new Zone(new BlockPos(minX, this.min.y(), minZ), new BlockPos(maxX, this.max.y(), maxZ));
    }

    public boolean inRoam(double x, double z) {
        Zone roamArea = this.roamArea();
        return x >= roamArea.min().x() && x < (roamArea.max().x() + 1) && z >= roamArea.min().z() && z < (roamArea.max().z() + 1);
    }

    public boolean hasExit() {
        return !this.exitMin.equals(UNSET);
    }

    public Zone bounds() {
        return new Zone(this.min, this.max);
    }

    public double farthestPageFromExit() {
        if (!this.hasExit()) {
            return 0.0;
        } else {
            int x = Math.min(this.exitMin.x(), this.exitMax.x());
            int n = Math.max(this.exitMin.x(), this.exitMax.x());
            int z = Math.min(this.exitMin.z(), this.exitMax.z());
            int z2 = Math.max(this.exitMin.z(), this.exitMax.z());
            double farthest = 0;
            for (PageSpot spot : this.pageSpots) {
                int dx = Math.max(0, Math.max(x - spot.pos().x(), spot.pos().x() - n));
                int dz = Math.max(0, Math.max(z - spot.pos().z(), spot.pos().z() - z2));
                farthest = Math.max(farthest, Math.hypot(dx, dz));
            }
            return farthest;
        }
    }

    public ArenaMap withDisplayName(String name) {
        return new ArenaMap(this.id, name, this.world, this.origin, this.min, this.max, this.lobby, this.spawns, this.pageSpots, this.batterySpots, this.gate, this.gateBlock, this.exitMin, this.exitMax, this.seed, this.ambience);
    }

    public ArenaMap withSpawns(List<Loc> spawns) {
        return new ArenaMap(this.id, this.displayName, this.world, this.origin, this.min, this.max, this.lobby, spawns, this.pageSpots, this.batterySpots, this.gate, this.gateBlock, this.exitMin, this.exitMax, this.seed, this.ambience);
    }

    public ArenaMap withPages(List<PageSpot> pages) {
        return new ArenaMap(this.id, this.displayName, this.world, this.origin, this.min, this.max, this.lobby, this.spawns, pages, this.batterySpots, this.gate, this.gateBlock, this.exitMin, this.exitMax, this.seed, this.ambience);
    }

    public ArenaMap withBatteries(List<BlockPos> batteries) {
        return new ArenaMap(this.id, this.displayName, this.world, this.origin, this.min, this.max, this.lobby, this.spawns, this.pageSpots, batteries, this.gate, this.gateBlock, this.exitMin, this.exitMax, this.seed, this.ambience);
    }

    public ArenaMap withGate(List<BlockPos> gate, String block) {
        return new ArenaMap(this.id, this.displayName, this.world, this.origin, this.min, this.max, this.lobby, this.spawns, this.pageSpots, this.batterySpots, gate, block, this.exitMin, this.exitMax, this.seed, this.ambience);
    }

    public ArenaMap withExit(Zone exit) {
        return new ArenaMap(this.id, this.displayName, this.world, this.origin, this.min, this.max, this.lobby, this.spawns, this.pageSpots, this.batterySpots, this.gate, this.gateBlock, exit.min(), exit.max(), this.seed, this.ambience);
    }

    public ArenaMap withBounds(Zone bounds) {
        return new ArenaMap(this.id, this.displayName, this.world, this.origin, bounds.min(), bounds.max(), this.lobby, this.spawns, this.pageSpots, this.batterySpots, this.gate, this.gateBlock, this.exitMin, this.exitMax, this.seed, this.ambience);
    }

    public boolean inBounds(double x, double z) {
        return x >= (this.min.x() - 1) && x <= (this.max.x() + 1) && z >= (this.min.z() - 1) && z <= (this.max.z() + 1);
    }

    public boolean inExit(double x, double y, double z) {
        if (!this.hasExit()) {
            return false;
        } else {
            return x >= this.exitMin.x() && x <= (this.exitMax.x() + 1) && y >= this.exitMin.y() && y <= (this.exitMax.y() + 1) && z >= this.exitMin.z() && z <= (this.exitMax.z() + 1);
        }
    }

    public Map<String, Object> toMap() {
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        out.put("id", this.id);
        out.put("name", this.displayName);
        out.put("world", this.world);
        out.put("origin", this.origin.serialize());
        out.put("min", this.min.serialize());
        out.put("max", this.max.serialize());
        out.put("lobby", this.lobby.serialize());
        out.put("spawns", this.spawns.stream().map(Loc::serialize).toList());
        out.put("pages", this.pageSpots.stream().map(PageSpot::serialize).toList());
        out.put("batteries", this.batterySpots.stream().map(BlockPos::serialize).toList());
        out.put("gate", this.gate.stream().map(BlockPos::serialize).toList());
        out.put("gate-block", this.gateBlock);
        out.put("exit-min", this.exitMin.serialize());
        out.put("exit-max", this.exitMax.serialize());
        out.put("seed", this.seed);
        this.ambience.writeTo(out);
        return out;
    }

    public static ArenaMap fromMap(Map<String, ?> m) {
        return new ArenaMap(str(m, "id"), str(m, "name"), str(m, "world"), BlockPos.parse(str(m, "origin")), BlockPos.parse(str(m, "min")), BlockPos.parse(str(m, "max")), Loc.parse(str(m, "lobby")), list(m, "spawns").stream().map(Loc::parse).toList(), list(m, "pages").stream().map(PageSpot::parse).toList(), list(m, "batteries").stream().map(BlockPos::parse).toList(), list(m, "gate").stream().map(BlockPos::parse).toList(), str(m, "gate-block"), BlockPos.parse(str(m, "exit-min")), BlockPos.parse(str(m, "exit-max")), ((Number)m.get("seed")).longValue(), Ambience.readFrom(m));
    }

    private static String str(Map<String, ?> m, String key) {
        Object o = m.get(key);
        if (o == null) {
            throw new IllegalArgumentException("Falta '" + key + "' en el mapa");
        } else {
            return o.toString();
        }
    }

    private static List<String> list(Map<String, ?> m, String key) {
        Object o = m.get(key);
        if (o instanceof List list) {
            return list.stream().map(Object::toString).toList();
        } else {
            return List.of();
        }
    }

    public String id() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public String world() {
        return this.world;
    }

    public BlockPos origin() {
        return this.origin;
    }

    public BlockPos min() {
        return this.min;
    }

    public BlockPos max() {
        return this.max;
    }

    public Loc lobby() {
        return this.lobby;
    }

    public List<Loc> spawns() {
        return this.spawns;
    }

    public List<PageSpot> pageSpots() {
        return this.pageSpots;
    }

    public List<BlockPos> batterySpots() {
        return this.batterySpots;
    }

    public List<BlockPos> gate() {
        return this.gate;
    }

    public String gateBlock() {
        return this.gateBlock;
    }

    public BlockPos exitMin() {
        return this.exitMin;
    }

    public BlockPos exitMax() {
        return this.exitMax;
    }

    public long seed() {
        return this.seed;
    }

    public Ambience ambience() {
        return this.ambience;
    }
}
