package dev.two.slender.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

/** El terreno de una obra: sujetar un trozo que aún no está obliga al servidor a pararse hasta tenerlo. */
class TerrainTest {
    private final Map<String, CompletableFuture<Chunk>> asked = new LinkedHashMap<>();
    private final Set<String> held = new TreeSet<>();
    private final List<String> stops = new ArrayList<>();
    private final World world = (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class}, (self, m, a) -> switch (m.getName()) {
        case "getChunkAtAsync" -> this.asked.computeIfAbsent(a[0] + "," + a[1], k -> new CompletableFuture<>());
        case "addPluginChunkTicket" -> {
            String k = a[0] + "," + a[1];
            if (!this.asked.containsKey(k) || !this.asked.get(k).isDone()) {
                this.stops.add(k);
            }
            yield this.held.add(k);
        }
        case "removePluginChunkTicket" -> this.held.remove(a[0] + "," + a[1]);
        default -> throw new UnsupportedOperationException(m.getName());
    });

    @Test
    void aPieceIsHeldOnlyOnceItHasArrived() {
        Terrain t = new Terrain(this.world, null, new BlockPos(1000, 64, 12000), 20);
        CompletableFuture<Void> all = t.hold();
        assertEquals(List.of(), this.stops);
        assertEquals(Set.of(), this.held);
        assertEquals(3 * 4, this.asked.size(), this.asked.keySet().toString());   // de 980 a 1020 y de 11980 a 12020
        List<CompletableFuture<Chunk>> waiting = List.copyOf(this.asked.values());
        waiting.get(5).complete(null);
        assertEquals(1, this.held.size());
        assertFalse(all.isDone());
        waiting.forEach(f -> f.complete(null));
        assertTrue(all.isDone());
        assertEquals(this.asked.keySet().size(), this.held.size());
        assertEquals(List.of(), this.stops);
        t.release();
        assertEquals(Set.of(), this.held);
    }
}
