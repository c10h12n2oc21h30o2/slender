package dev.two.slender.game;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.logic.ChunkArea;
import dev.two.slender.logic.DoorSlam;
import dev.two.slender.logic.Lamps;
import dev.two.slender.logic.WayOut;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.LakeZone;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapLight;
import dev.two.slender.map.Zone;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Busca el camino a la salida de un mapa sin parar el servidor (1.16): fotografía sus trozos (la partida ya los tiene
 * cargados) repartidos entre ticks y calcula fuera del hilo principal, con la verja como quedará al abrirse. De la misma foto
 * saca las lámparas y las puertas que hay por donde se anda (1.19).
 */
final class WayOutLoader {
    /** Lo que se gasta por tick fotografiando trozos. */
    private static final long BUDGET_NANOS = 3_000_000L;

    private WayOutLoader() {
    }

    /**
     * @param lamps las luces que se pueden apagar, con su estado (sin las del mapa, que van a su aire)
     * @param doors la mitad de abajo de las puertas que se abren con la mano
     */
    record Found(WayOut way, Map<BlockPos, String> lamps, List<BlockPos> doors) {
    }

    /**
     * @param lake  la zona de juego de Terrenos, o null
     * @param ready se llama en el hilo principal; si algo falla, no se llama y la flecha sigue en línea recta
     * @return la tarea que fotografía, por si la partida acaba antes
     */
    static BukkitTask load(Plugin plugin, World world, ArenaMap map, LakeZone lake, Consumer<Found> ready) {
        Zone bounds = new Zone(new BlockPos(map.min().x() - 1, map.fallY(), map.min().z() - 1),
                new BlockPos(map.max().x() + 1, map.max().y(), map.max().z() + 1));
        Zone exit = Zone.of(map.exitMin(), map.exitMax());
        WayOut.Columns allowed = lake == null ? (x, z) -> true : (x, z) -> lake.contains(x + 0.5, z + 0.5);
        List<BlockPos> starts = map.spawns().stream().map(WayOutLoader::cell).toList();
        ArrayDeque<int[]> pending = new ArrayDeque<>();
        for (int[] c : ChunkArea.chunks(bounds.min().x(), bounds.min().z(), bounds.max().x(), bounds.max().z())) {
            if (any(c[0], c[1], allowed)) {
                pending.add(c);
            }
        }
        Map<Long, ChunkSnapshot> shots = new HashMap<>();
        BukkitTask[] task = new BukkitTask[1];
        task[0] = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            long until = System.nanoTime() + BUDGET_NANOS;
            while (!pending.isEmpty() && System.nanoTime() < until) {
                int[] c = pending.poll();
                shots.put(chunk(c[0], c[1]), world.getChunkAt(c[0], c[1]).getChunkSnapshot(false, false, false));
            }
            if (!pending.isEmpty()) {
                return;
            }
            task[0].cancel();
            Cells cells = new Cells(shots, opened(world, map.gate()), world.getMinHeight(), world.getMaxHeight());
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
                long t0 = System.nanoTime();
                WayOut way = WayOut.compute(cells, starts, bounds, exit, allowed);
                Found found = cells.around(way, map);
                long ms = (System.nanoTime() - t0) / 1_000_000;
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    plugin.getLogger().info("Camino a la salida de " + map.id() + ": " + way.size() + " sitios, "
                            + found.lamps().size() + " lámparas y " + found.doors().size() + " puertas en " + ms + " ms.");
                    ready.accept(found);
                });
            });
        }, 1L, 1L);
        return task[0];
    }

    /** La verja abierta: aire, o agua donde estaba anegada. */
    private static Map<BlockPos, Integer> opened(World world, List<BlockPos> gate) {
        Map<BlockPos, Integer> out = new HashMap<>();
        int water = BlockShape.of("minecraft:water");
        for (BlockPos g : gate) {
            BlockData data = world.getBlockData(g.x(), g.y(), g.z());
            boolean wet = data.getMaterial() == Material.WATER || data instanceof Waterlogged w && w.isWaterlogged();
            out.put(g, wet ? water : BlockShape.EMPTY);
        }
        return out;
    }

    private static BlockPos cell(Loc l) {
        return new BlockPos((int) Math.floor(l.x()), (int) Math.floor(l.y()), (int) Math.floor(l.z()));
    }

    private static boolean any(int cx, int cz, WayOut.Columns allowed) {
        for (int x = cx << 4; x < (cx + 1) << 4; x++) {
            for (int z = cz << 4; z < (cz + 1) << 4; z++) {
                if (allowed.allowed(x, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long chunk(int cx, int cz) {
        return (long) cx << 32 | cz & 0xFFFFFFFFL;
    }

    /** Las formas sacadas de las fotos; solo lo usa el hilo que calcula. */
    private static final class Cells implements WayOut.Cells {
        private record Section(int x, int y, int z) {
        }

        private final Map<Long, ChunkSnapshot> shots;
        private final Map<BlockPos, Integer> open;
        private final int minY;
        private final int maxY;
        private final Map<BlockData, Integer> known = new HashMap<>();
        private final Map<Section, int[]> read = new HashMap<>();

        Cells(Map<Long, ChunkSnapshot> shots, Map<BlockPos, Integer> open, int minY, int maxY) {
            this.shots = shots;
            this.open = open;
            this.minY = minY;
            this.maxY = maxY;
        }

        @Override
        public int shape(int x, int y, int z) {
            if (y < this.minY || y >= this.maxY) {
                return BlockShape.EMPTY;
            }
            int[] section = this.read.computeIfAbsent(new Section(x >> 4, y >> 4, z >> 4), k -> {
                int[] empty = new int[4096];
                Arrays.fill(empty, -1);
                return empty;
            });
            int i = (y & 15) << 8 | (z & 15) << 4 | x & 15;
            if (section[i] < 0) {
                section[i] = this.look(x, y, z);
            }
            return section[i];
        }

        /** Las lámparas y las puertas de por donde se anda. */
        Found around(WayOut way, ArenaMap map) {
            Set<BlockPos> skip = new HashSet<>(map.gate());
            map.ambience().lights().stream().map(MapLight::pos).forEach(skip::add);
            Map<BlockPos, String> lamps = new HashMap<>();
            List<BlockPos> doors = new ArrayList<>();
            Map<Material, Boolean> wanted = new EnumMap<>(Material.class);
            for (BlockPos s : way.sections()) {
                ChunkSnapshot shot = this.shots.get(chunk(s.x(), s.z()));
                if (shot == null || s.y() << 4 < this.minY || s.y() << 4 >= this.maxY || shot.isSectionEmpty(s.y() - (this.minY >> 4))) {
                    continue;
                }
                for (int i = 0; i < 4096; i++) {
                    BlockPos at = new BlockPos(s.x() << 4 | i & 15, s.y() << 4 | i >> 8, s.z() << 4 | i >> 4 & 15);
                    Material type = shot.getBlockType(i & 15, at.y(), i >> 4 & 15);
                    if (type == Material.AIR || !wanted.computeIfAbsent(type, m -> interesting(m.getKey().getKey())) || skip.contains(at)) {
                        continue;
                    }
                    String state = shot.getBlockData(i & 15, at.y(), i >> 4 & 15).getAsString();
                    if (DoorSlam.door(type.getKey().getKey())) {
                        if (state.contains("half=lower")) {
                            doors.add(at);
                        }
                    } else if (Lamps.out(state) != null) {
                        lamps.put(at, state);
                    }
                }
            }
            return new Found(way, lamps, doors);
        }

        private static boolean interesting(String name) {
            return DoorSlam.door(name) || Lamps.candidate(name);
        }

        private int look(int x, int y, int z) {
            Integer gate = this.open.get(new BlockPos(x, y, z));
            if (gate != null) {
                return gate;
            }
            ChunkSnapshot shot = this.shots.get(chunk(x >> 4, z >> 4));
            if (shot == null || shot.getBlockType(x & 15, y, z & 15) == Material.AIR) {
                return BlockShape.EMPTY;
            }
            return this.known.computeIfAbsent(shot.getBlockData(x & 15, y, z & 15),
                    data -> BlockShape.of(data.getAsString()));
        }
    }
}
