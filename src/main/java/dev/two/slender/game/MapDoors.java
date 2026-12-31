package dev.two.slender.game;

import dev.two.slender.logic.DoorSlam;
import dev.two.slender.logic.Knock;
import dev.two.slender.logic.WayOut;
import dev.two.slender.map.BlockPos;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.type.Door;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Las puertas del mapa (1.19): alguna se cierra a tu espalda o se mueve sola. Cambian de verdad (si no, chocarías con lo que
 * no ves), y al acabar la partida vuelven a como estaban, también las que hayan abierto los jugadores.
 */
final class MapDoors {
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final World world;
    private final Random rnd;
    /** La mitad de abajo de cada una, y si estaba abierta al empezar. */
    private final Map<BlockPos, Boolean> doors = new HashMap<>();
    private DoorSlam slam;

    MapDoors(World world, Random rnd) {
        this.world = world;
        this.rnd = rnd;
        this.slam = new DoorSlam(rnd);
    }

    void set(Collection<BlockPos> found) {
        this.doors.clear();
        for (BlockPos d : found) {
            Door data = this.door(d);
            if (data != null) {
                this.doors.put(d, data.isOpen());
            }
        }
    }

    /** @param tick desde el principio de la partida */
    void step(Player p, Collection<Player> players, long tick) {
        Location at = p.getLocation();
        List<BlockPos> open = this.near(at, 0, 6).stream().filter(d -> this.door(d) instanceof Door data && data.isOpen()).toList();
        this.slam.step(p.getUniqueId(), at.getX(), at.getY(), at.getZ(), at.getYaw(), open, tick)
                .filter(d -> this.clear(d, players)).ifPresent(d -> {
                    this.turn(d, false);
                    this.play(d, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 0.35, 0.6);
                });
    }

    /** Una de las de cerca se abre o se cierra sola; false si no hay ninguna. */
    boolean stir(Player p, Collection<Player> players) {
        List<BlockPos> near = this.near(p.getLocation(), 3.5, 12).stream().filter(d -> this.clear(d, players)).toList();
        if (near.isEmpty()) {
            return false;
        }
        BlockPos d = near.get(this.rnd.nextInt(near.size()));
        return this.door(d) instanceof Door data && this.turn(d, !data.isOpen());
    }

    /** Las que tiene cerca y en su piso, de más a menos cerca, sin nadie en el hueco. */
    List<BlockPos> around(Player p, double from, double to) {
        Location at = p.getLocation();
        return this.near(at, from, to).stream().filter(d -> Math.abs(d.y() - at.getY()) < 2 && this.clear(d, p.getWorld().getPlayers()))
                .sorted(Comparator.comparingDouble(d -> this.center(d).distanceSquared(at))).toList();
    }

    /** El suelo de delante de esa puerta, por el lado de quien está ahí. */
    Location front(BlockPos d, Location from) {
        Location at = this.center(d);
        Door data = this.door(d);
        if (data == null) {
            return at;
        }
        Vector out = data.getFacing().getDirection();
        return at.add(out.dot(from.toVector().subtract(at.toVector())) < 0 ? out.multiply(-1) : out);
    }

    /** Si desde ahí se ve de frente, no de canto. */
    boolean faces(BlockPos d, Location from) {
        Vector to = from.toVector().subtract(this.center(d).toVector());
        return this.door(d) instanceof Door data
                && Knock.faces(data.getFacing().getModX(), data.getFacing().getModZ(), to.getX(), to.getZ());
    }

    /** Se abre o se cierra; false si ya estaba así o hay alguien en el hueco. */
    boolean swing(BlockPos d, boolean open, Collection<Player> players) {
        return this.door(d) instanceof Door data && data.isOpen() != open && this.clear(d, players) && this.turn(d, open);
    }

    /** Las cerradas que hay en ese paso se abren, como si alguien las empujara. */
    void open(Location from, Location to) {
        for (BlockPos d : this.near(to, 0, from.distance(to) + 1)) {
            if (WayOut.off(d.x() + 0.5, d.z() + 0.5, from.getX(), from.getZ(), to.getX(), to.getZ()) < 0.8
                    && Math.abs(d.y() - to.getY()) < 1.5 && this.door(d) instanceof Door data && !data.isOpen()) {
                this.turn(d, true);
            }
        }
    }

    /** Como estaban al empezar. */
    void restore() {
        this.doors.forEach((d, open) -> {
            Door data = this.door(d);
            if (data != null && data.isOpen() != open) {
                this.put(d, open);
            }
        });
        this.doors.clear();
        this.slam = new DoorSlam(this.rnd);
    }

    private List<BlockPos> near(Location at, double from, double to) {
        return this.doors.keySet().stream().filter(d -> {
            double away = Math.hypot(d.x() + 0.5 - at.getX(), d.z() + 0.5 - at.getZ());
            return away >= from && away <= to && Math.abs(d.y() - at.getY()) < 4;
        }).toList();
    }

    /** Que no pille a nadie en el hueco. */
    private boolean clear(BlockPos d, Collection<Player> players) {
        Location at = this.center(d);
        return players.stream().noneMatch(p -> p.getWorld() == this.world && p.getLocation().distance(at) < 1.5);
    }

    /** La hoja y, si es de dos, la otra. */
    private boolean turn(BlockPos d, boolean open) {
        Door leaf = this.door(d);
        if (leaf == null) {
            return false;
        }
        for (int[] s : SIDES) {
            BlockPos beside = d.offset(s[0], 0, s[1]);
            Door other = this.doors.containsKey(beside) ? this.door(beside) : null;
            if (other != null && other.getFacing() == leaf.getFacing() && other.getHinge() != leaf.getHinge()) {
                this.put(beside, open);
            }
        }
        this.put(d, open);
        this.play(d, open ? Sound.BLOCK_WOODEN_DOOR_OPEN : Sound.BLOCK_WOODEN_DOOR_CLOSE, 1, open ? 0.5 : 0.6);
        return true;
    }

    private void put(BlockPos d, boolean open) {
        for (int up = 0; up < 2; up++) {
            if (this.world.getBlockData(d.x(), d.y() + up, d.z()) instanceof Door half) {
                half.setOpen(open);
                this.world.getBlockAt(d.x(), d.y() + up, d.z()).setBlockData(half, false);
            }
        }
    }

    private Door door(BlockPos d) {
        return this.world.getBlockData(d.x(), d.y(), d.z()) instanceof Door data ? data : null;
    }

    private Location center(BlockPos d) {
        return new Location(this.world, d.x() + 0.5, d.y(), d.z() + 0.5);
    }

    private void play(BlockPos d, Sound sound, double volume, double pitch) {
        this.world.playSound(this.center(d).add(0, 1, 0), sound, SoundCategory.BLOCKS, (float) volume, (float) pitch);
    }
}
