package dev.two.slender.game;

import io.papermc.paper.math.BlockPosition;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.BatteryModel;
import dev.two.slender.logic.Beam;
import dev.two.slender.logic.LightDiff;
import io.papermc.paper.math.Position;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongPredicate;
import java.util.function.Supplier;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public final class Flashlights {
    /** Luz alrededor de la cabeza: que se vea lo que se tiene cerca. */
    private static final int GLOW = 10;
    private final SlenderConfig cfg;
    private final Map<UUID, State> states = new HashMap<>();
    private final BlockData[] lightData = new BlockData[16];
    private Supplier<Set<Long>> reserved = Set::of;

    public Flashlights(SlenderConfig cfg) {
        this.cfg = cfg;

        for(int i = 0; i < 16; ++i) {
            final int level = i;
            this.lightData[i] = Material.LIGHT.createBlockData((data) -> {
                ((Levelled)data).setLevel(level);
            });
        }

    }

    public void reserve(Supplier<Set<Long>> reserved) {
        this.reserved = reserved;
    }

    public void register(UUID id) {
        this.states.put(id, new State(new BatteryModel(this.cfg.batteryDrainPerSecond)));
    }

    public void toggle(Player p) {
        State state = this.states.get(p.getUniqueId());
        if (state != null) {
            state.on = !state.on;
            p.playSound(p.getLocation(), Sound.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.6F, state.on ? 1.4F : 0.9F);
        }
    }

    public boolean isOn(UUID id) {
        State state = this.states.get(id);
        return state != null && state.on && !state.battery.empty();
    }

    public double battery(UUID id) {
        State state = this.states.get(id);
        return state == null ? 0.0 : state.battery.level();
    }

    /** Gasta pila de golpe (LA NOCHE ENTERA: mirar a Slender con la linterna encendida). */
    public void drain(UUID id, double amount) {
        State st = this.states.get(id);
        if (st != null) {
            st.battery.drain(amount);
        }
    }

    public void set(UUID id, double level) {
        State st = this.states.get(id);
        if (st != null) {
            st.battery.set(level);
        }
    }

    public void charge(UUID id, double amount) {
        State state = this.states.get(id);
        if (state != null) {
            state.battery.charge(amount);
            state.announcedEmpty = false;
        }
    }

    public void flicker(UUID id, int ticks) {
        State state = this.states.get(id);
        if (state != null) {
            state.flickerTicks = Math.max(state.flickerTicks, ticks);
        }

    }

    public void disable(UUID id, long until) {
        State state = this.states.get(id);
        if (state != null) {
            state.disabledUntil = Math.max(state.disabledUntil, until);
        }

    }

    public void tick(Collection<Player> alive, Collection<Player> viewers, long tick, Random random, Consumer<Player> onDead) {
        for (Player p : alive) {
            State state = this.states.get(p.getUniqueId());
            if (state == null) {
                continue;
            }
            boolean on = state.on && !state.battery.empty();
            if (on) {
                state.battery.drain(0.1);
                if (state.battery.empty() && !state.announcedEmpty) {
                    state.announcedEmpty = true;
                    onDead.accept(p);
                }

                if (state.battery.lowFlicker(random.nextDouble())) {
                    state.flickerTicks = Math.max(state.flickerTicks, 2 + random.nextInt(3));
                }
            }

            boolean lit = on && state.flickerTicks <= 0 && tick >= state.disabledUntil;
            if (state.flickerTicks > 0) {
                state.flickerTicks -= 2;
            }

            Set<Long> reserved = this.reserved.get();
            if (!lit) {
                state.beam.forget();
            }
            this.send(state, lit ? this.lights(state, p, reserved) : Map.of(), viewers, p.getWorld(), reserved);
        }
    }

    private Map<Long, Integer> lights(State state, Player player, Set<Long> reserved) {
        Map<Long, Integer> out = new HashMap<>();
        World world = player.getWorld();
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection();
        RayTraceResult ray = world.rayTraceBlocks(eye, dir, this.cfg.flashlightRange, FluidCollisionMode.NEVER, true);
        double hit = ray == null ? this.cfg.flashlightRange
                : Math.max(0.5, ray.getHitPosition().distance(eye.toVector()) - 0.6);
        // aire o luz ambiental del mapa: ahí se puede poner la luz falsa (al quitarla vuelve lo que había)
        LongPredicate free = cell -> !reserved.contains(cell) && open(world.getBlockAt(LightDiff.unpackX(cell),
                LightDiff.unpackY(cell), LightDiff.unpackZ(cell)).getType());
        // el foco, estabilizado; a media distancia, entre el ojo y él; y el resplandor de alrededor
        state.beam.aim(eye.getX(), eye.getY(), eye.getZ(), dir.getX(), dir.getY(), dir.getZ(), hit, free).ifPresent(far -> {
            out.put(far, 15);
            long middle = LightDiff.pack((int) Math.floor((eye.getX() + LightDiff.unpackX(far) + 0.5) / 2),
                    (int) Math.floor((eye.getY() + LightDiff.unpackY(far) + 0.5) / 2),
                    (int) Math.floor((eye.getZ() + LightDiff.unpackZ(far) + 0.5) / 2));
            if (free.test(middle)) {
                out.putIfAbsent(middle, 11);
            }
        });
        long head = LightDiff.pack(eye.getBlockX(), eye.getBlockY(), eye.getBlockZ());
        if (free.test(head)) {
            out.putIfAbsent(head, GLOW);
        }
        return out;
    }

    private static boolean open(Material type) {
        return type.isAir() || type == Material.LIGHT;
    }

    private void send(State state, Map<Long, Integer> after, Collection<Player> players, World world, Set<Long> longs) {
        LightDiff.Result diff = LightDiff.diff(state.lit, after);
        if (diff.toRestore().isEmpty() && diff.toLight().isEmpty()) {
            return;
        }
        state.lit = new HashMap<>(after);
        // las celdas que cambian enseñan la luz más alta de todas las linternas: apartar una no apaga la de otro
        java.util.List<Map<Long, Integer>> all = new ArrayList<>();
        all.add(state.lit);
        for (State other : this.states.values()) {
            if (other != state) {
                all.add(other.lit);
            }
        }
        java.util.Set<Long> changed = new java.util.HashSet<>(diff.toRestore());
        changed.addAll(diff.toLight().keySet());
        HashMap<BlockPosition, BlockData> out = new HashMap<>();
        for (long cell : changed) {
            int level = LightDiff.brightest(all, cell);
            if (level == 0 && longs.contains(cell)) {
                continue;
            }
            int x = LightDiff.unpackX(cell);
            int y = LightDiff.unpackY(cell);
            int z = LightDiff.unpackZ(cell);
            out.put(Position.block(x, y, z), level == 0 ? world.getBlockAt(x, y, z).getBlockData() : this.lightData[level]);
        }
        for (Player p : players) {
            if (p.getWorld() == world) {
                p.sendMultiBlockChange(out);
            }
        }
    }

    /** Le acaba de llegar ese trozo del mapa: las luces que se le mandaron antes que él se perdieron (1.19). */
    void resend(Player p, int cx, int cz, boolean settled) {
        java.util.List<Map<Long, Integer>> all = this.states.values().stream().map(s -> s.lit).toList();
        Map<Position, org.bukkit.block.data.BlockData> now = new HashMap<>();
        for (Map<Long, Integer> lit : all) {
            for (long cell : lit.keySet()) {
                int x = LightDiff.unpackX(cell);
                int z = LightDiff.unpackZ(cell);
                if (x >> 4 == cx && z >> 4 == cz) {
                    now.put(Position.block(x, LightDiff.unpackY(cell), z), this.lightData[LightDiff.brightest(all, cell)]);
                }
            }
        }
        if (now.isEmpty()) {
            return;
        }
        if (settled) {
            // ya tiene esos bloques, pero sin alumbrar: solo rehace la luz si el bloque cambia
            Map<Position, org.bukkit.block.data.BlockData> real = new HashMap<>();
            now.keySet().forEach(at -> real.put(at, p.getWorld().getBlockData(at.blockX(), at.blockY(), at.blockZ())));
            p.sendMultiBlockChange(real);
        }
        p.sendMultiBlockChange(now);
    }

    public void clear(UUID id, Collection<Player> players, World world) {
        State state = this.states.remove(id);
        if (state != null) {
            this.send(state, Map.of(), players, world, this.reserved.get());
        }

    }

    public void clearAll(Collection<Player> players, World world) {
        for (UUID id : new ArrayList<>(this.states.keySet())) {
            this.clear(id, players, world);
        }

    }

    private static final class State {
        final BatteryModel battery;
        final Beam beam = new Beam();
        boolean on = true;
        boolean announcedEmpty;
        int flickerTicks;
        long disabledUntil;
        Map<Long, Integer> lit = new HashMap<>();

        State(BatteryModel battery) {
            this.battery = battery;
        }
    }
}
