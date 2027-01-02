package dev.two.slender.night;

import dev.two.slender.game.Game;
import dev.two.slender.logic.Village;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.PhaseMap;
import java.util.List;
import java.util.function.BiConsumer;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Las casas del fondo que se encienden con las páginas, y la campana que toca al tenerlas todas ({@link PhaseMap#houses}). */
final class HouseLights {
    private final List<List<BlockPos>> houses;
    private final BlockPos bell;
    /** Pone un bloque y apunta lo que había. */
    private final BiConsumer<BlockPos, String> place;
    private int lit;
    private long tolling = -1;

    HouseLights(PhaseMap map, BiConsumer<BlockPos, String> place) {
        this.houses = map.houses();
        this.bell = map.bell();
        this.place = place;
    }

    /** Cada 2 ticks. */
    void tick(Game g) {
        int now = Village.lit(g.pagesCollected(), g.totalPages(), this.houses.size());
        if (now > this.lit) {
            boolean first = this.lit == 0;
            for (BlockPos p : this.houses.subList(this.lit, now).stream().flatMap(List::stream).toList()) {
                this.place.accept(p, Village.on(g.world().getBlockAt(p.x(), p.y(), p.z()).getBlockData().getAsString()));
            }
            this.lit = now;
            boolean all = g.pagesCollected() >= g.totalPages();
            if (all) {
                this.tolling = g.tick();
            }
            for (Player p : g.online()) {
                if (all || first) {
                    g.msg().send(p, all ? "pueblo-todas" : "pueblo-primera");
                }
                if (!all) {
                    // un toque, muy lejos
                    p.playSound(p.getLocation(), Sound.BLOCK_BELL_RESONATE, SoundCategory.AMBIENT, 0.35F, 0.6F);
                }
            }
        }
        if (this.tolling >= 0 && this.bell != null && Village.tolls(g.tick() - this.tolling)) {
            Block b = g.world().getBlockAt(this.bell.x(), this.bell.y(), this.bell.z());
            if (b.getState() instanceof org.bukkit.block.Bell real) {
                real.ring();
            }
            for (Player p : g.online()) {
                // desde su lado, pero que se oiga en todo el edificio
                Location eye = p.getEyeLocation();
                p.playSound(eye.add(b.getLocation().add(0.5, 0.5, 0.5).subtract(eye).toVector().normalize().multiply(10)), Sound.BLOCK_BELL_USE, SoundCategory.AMBIENT, 1F, 0.55F);
            }
        }
    }
}
