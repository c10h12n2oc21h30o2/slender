package dev.two.slender.map;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/**
 * El terreno de una obra: se pide sin parar el servidor y cada trozo se sujeta cuando llega. Sujetarlo antes obliga a generarlo en ese
 * instante, y en un mapa grande y nuevo eran más de diez segundos con todo parado.
 */
final class Terrain {
    private final World world;
    private final Plugin plugin;
    private final int x1;
    private final int z1;
    private final int x2;
    private final int z2;
    private boolean released;

    Terrain(World world, Plugin plugin, BlockPos origin, int radius) {
        this.world = world;
        this.plugin = plugin;
        this.x1 = origin.x() - radius >> 4;
        this.z1 = origin.z() - radius >> 4;
        this.x2 = origin.x() + radius >> 4;
        this.z2 = origin.z() + radius >> 4;
    }

    /** Se completa cuando está todo cargado y sujeto. */
    CompletableFuture<Void> hold() {
        List<CompletableFuture<Void>> all = new ArrayList<>();
        for (int x = this.x1; x <= this.x2; x++) {
            for (int z = this.z1; z <= this.z2; z++) {
                int cx = x;
                int cz = z;
                all.add(this.world.getChunkAtAsync(cx, cz).thenAccept(c -> {
                    if (!this.released) {
                        this.world.addPluginChunkTicket(cx, cz, this.plugin);
                    }
                }));
            }
        }
        return CompletableFuture.allOf(all.toArray(new CompletableFuture[0]));
    }

    /** Lo suelta; lo que aún esté por llegar ya no se sujeta. */
    void release() {
        this.released = true;
        for (int x = this.x1; x <= this.x2; x++) {
            for (int z = this.z1; z <= this.z2; z++) {
                this.world.removePluginChunkTicket(x, z, this.plugin);
            }
        }
    }
}
