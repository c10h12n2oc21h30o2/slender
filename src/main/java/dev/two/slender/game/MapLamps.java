package dev.two.slender.game;

import dev.two.slender.logic.LampBook;
import dev.two.slender.logic.Lamps;
import dev.two.slender.map.BlockPos;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.Player;

/**
 * Las lámparas del mapa (1.19): se apagan al paso de Slender y alrededor de cada página cogida. Solo en las pantallas de
 * los que juegan; en el mundo no cambia ni un bloque.
 */
final class MapLamps {
    /** A cuántos bloques las apaga Slender y a cuántos una página. */
    static final double NEAR = 14;
    static final double PAGE = 10;
    /** Lo que tardan en volver cuando se va (ticks), y cada cuánto cambian. */
    static final long LINGER = 60;
    static final long EVERY_TICKS = 4;
    /** Los apagones se oyen, pero no todos: son docenas. */
    private static final int HISSES = 3;

    private record Lamp(Location at, BlockData on, BlockData off) {
    }

    private final World world;
    /** Las luces que lleva el propio mapa, que se encienden y se apagan a su aire. */
    private final List<BlockPos> moody;
    private final Map<BlockPos, Integer> index = new HashMap<>();
    private final List<Lamp> lamps = new ArrayList<>();
    private final Map<Long, List<Integer>> byChunk = new HashMap<>();
    private LampBook book = new LampBook(List.of());

    MapLamps(World world, List<BlockPos> moody) {
        this.world = world;
        this.moody = moody;
    }

    /** @param found los bloques de luz del mapa, con su estado */
    void set(Map<BlockPos, String> found) {
        this.clear();
        Map<String, BlockData> made = new HashMap<>();
        List<BlockPos> at = new ArrayList<>();
        found.forEach((pos, state) -> {
            this.index.put(pos, this.lamps.size());
            this.byChunk.computeIfAbsent(chunk(pos.x() >> 4, pos.z() >> 4), k -> new ArrayList<>()).add(this.lamps.size());
            this.lamps.add(new Lamp(new Location(this.world, pos.x(), pos.y(), pos.z()),
                    made.computeIfAbsent(state, Bukkit::createBlockData),
                    made.computeIfAbsent(Lamps.out(state), Bukkit::createBlockData)));
            at.add(pos);
        });
        this.book = new LampBook(at);
    }

    /** Las de alrededor, apagadas hasta ese tick. */
    void shade(Location at, double radius, long until) {
        this.book.shade(at.getX(), at.getY(), at.getZ(), radius, until);
    }

    void step(long tick, Collection<Player> players) {
        List<Integer> changed = this.book.step(tick);
        if (changed.isEmpty()) {
            return;
        }
        this.send(changed, players);
        changed.stream().filter(this.book::off).limit(HISSES).map(i -> this.lamps.get(i).at).forEach(at -> {
            for (Player p : players) {
                if (p.getWorld() == this.world && p.getLocation().distance(at) < 14) {
                    p.playSound(at, Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.AMBIENT, 0.3F, 1.3F);
                }
            }
        });
    }

    /** Le acaba de llegar ese trozo del mapa, con todas encendidas: otra vez las apagadas. */
    void resend(Player p, int cx, int cz, boolean settled) {
        List<Integer> off = this.byChunk.getOrDefault(chunk(cx, cz), List.of()).stream().filter(this.book::off).toList();
        if (settled && !off.isEmpty() && p.getWorld() == this.world) {
            // ya las tiene apagadas, pero alumbrando: solo rehace la luz si el bloque cambia
            Map<Location, BlockData> on = new HashMap<>();
            off.forEach(i -> on.put(this.lamps.get(i).at, this.lamps.get(i).on));
            p.sendMultiBlockChange(on);
        }
        this.send(off, List.of(p));
    }

    /** Se va: como están de verdad. */
    void restore(Player p) {
        Map<Location, BlockData> real = new HashMap<>();
        for (int i = 0; i < this.lamps.size(); i++) {
            if (this.book.off(i)) {
                real.put(this.lamps.get(i).at, this.lamps.get(i).on);
            }
        }
        if (!real.isEmpty() && p.getWorld() == this.world) {
            p.sendMultiBlockChange(real);
        }
    }

    /** Las que están encendidas ahora mismo, también las del mapa. */
    List<BlockPos> lit() {
        List<BlockPos> out = new ArrayList<>();
        this.index.forEach((at, i) -> {
            if (!this.book.off(i)) {
                out.add(at);
            }
        });
        this.moody.stream().filter(at -> this.world.getBlockData(at.x(), at.y(), at.z()) instanceof Lightable l && l.isLit()).forEach(out::add);
        return out;
    }

    /** Solo en su pantalla: esas, apagadas; o como están para todos. */
    void show(Player p, Collection<BlockPos> which, boolean dark) {
        Map<Location, BlockData> now = new HashMap<>();
        for (BlockPos at : which) {
            Integer i = this.index.get(at);
            BlockData real = i == null ? this.world.getBlockData(at.x(), at.y(), at.z()) : this.book.off(i) ? this.lamps.get(i).off : this.lamps.get(i).on;
            String out = dark ? Lamps.out(real.getAsString()) : null;
            now.put(new Location(this.world, at.x(), at.y(), at.z()), out == null ? real : Bukkit.createBlockData(out));
        }
        if (!now.isEmpty() && p.getWorld() == this.world) {
            p.sendMultiBlockChange(now);
        }
    }

    void clear() {
        this.index.clear();
        this.lamps.clear();
        this.byChunk.clear();
        this.book = new LampBook(List.of());
    }

    private void send(List<Integer> which, Collection<Player> players) {
        if (which.isEmpty()) {
            return;
        }
        Map<Location, BlockData> now = new HashMap<>();
        which.forEach(i -> now.put(this.lamps.get(i).at, this.book.off(i) ? this.lamps.get(i).off : this.lamps.get(i).on));
        for (Player p : players) {
            if (p.getWorld() == this.world) {
                p.sendMultiBlockChange(now);
            }
        }
    }

    private static long chunk(int cx, int cz) {
        return (long) cx << 32 | cz & 0xFFFFFFFFL;
    }
}
