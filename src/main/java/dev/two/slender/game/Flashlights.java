package dev.two.slender.game;

import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.BatteryModel;
import dev.two.slender.logic.Beam;
import dev.two.slender.logic.LightDiff;
import io.papermc.paper.math.Position;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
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
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public final class Flashlights {
    /** Luz alrededor de la cabeza: que se vea lo que se tiene cerca. */
    private static final int GLOW = 10;
    private final SlenderConfig cfg;
    private final Map<UUID, State> states = new HashMap();
    private final BlockData[] lightData = new BlockData[16];
    private Supplier<Set<Long>> reserved = Set::of;

    public Flashlights(SlenderConfig var1) {
        this.cfg = var1;

        for(int var2 = 0; var2 < 16; ++var2) {
            final int level = var2;
            this.lightData[var2] = Material.LIGHT.createBlockData((var1x) -> {
                ((Levelled)var1x).setLevel(level);
            });
        }

    }

    public void reserve(Supplier<Set<Long>> var1) {
        this.reserved = var1;
    }

    public void register(UUID var1) {
        this.states.put(var1, new State(new BatteryModel(this.cfg.batteryDrainPerSecond)));
    }

    public void toggle(Player var1) {
        State var2 = (State)this.states.get(var1.getUniqueId());
        if (var2 != null) {
            var2.on = !var2.on;
            var1.playSound(var1.getLocation(), Sound.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.6F, var2.on ? 1.4F : 0.9F);
        }
    }

    public boolean isOn(UUID var1) {
        State var2 = (State)this.states.get(var1);
        return var2 != null && var2.on && !var2.battery.empty();
    }

    public double battery(UUID var1) {
        State var2 = (State)this.states.get(var1);
        return var2 == null ? 0.0 : var2.battery.level();
    }

    /** Gasta pila de golpe (LA NOCHE ENTERA: mirar a Slender con la linterna encendida). */
    public void drain(UUID id, double amount) {
        State st = (State)this.states.get(id);
        if (st != null) {
            st.battery.drain(amount);
        }
    }

    public void set(UUID id, double level) {
        State st = (State)this.states.get(id);
        if (st != null) {
            st.battery.set(level);
        }
    }

    public void charge(UUID var1, double var2) {
        State var4 = (State)this.states.get(var1);
        if (var4 != null) {
            var4.battery.charge(var2);
            var4.announcedEmpty = false;
        }
    }

    public void flicker(UUID var1, int var2) {
        State var3 = (State)this.states.get(var1);
        if (var3 != null) {
            var3.flickerTicks = Math.max(var3.flickerTicks, var2);
        }

    }

    public void disable(UUID var1, long var2) {
        State var4 = (State)this.states.get(var1);
        if (var4 != null) {
            var4.disabledUntil = Math.max(var4.disabledUntil, var2);
        }

    }

    public void tick(Collection<Player> var1, Collection<Player> var2, long var3, Random var5, Consumer<Player> var6) {
        Iterator var7 = var1.iterator();

        while(true) {
            Player var8;
            State var9;
            do {
                if (!var7.hasNext()) {
                    return;
                }

                var8 = (Player)var7.next();
                var9 = (State)this.states.get(var8.getUniqueId());
            } while(var9 == null);

            boolean var10 = var9.on && !var9.battery.empty();
            if (var10) {
                var9.battery.drain(0.1);
                if (var9.battery.empty() && !var9.announcedEmpty) {
                    var9.announcedEmpty = true;
                    var6.accept(var8);
                }

                if (var9.battery.lowFlicker(var5.nextDouble())) {
                    var9.flickerTicks = Math.max(var9.flickerTicks, 2 + var5.nextInt(3));
                }
            }

            boolean var11 = var10 && var9.flickerTicks <= 0 && var3 >= var9.disabledUntil;
            if (var9.flickerTicks > 0) {
                var9.flickerTicks -= 2;
            }

            Set var12 = (Set)this.reserved.get();
            if (!var11) {
                var9.beam.forget();
            }
            this.send(var9, var11 ? this.lights(var9, var8, var12) : Map.of(), var2, var8.getWorld(), var12);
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

    private void send(State var1, Map<Long, Integer> var2, Collection<Player> var3, World var4, Set<Long> var5) {
        LightDiff.Result var6 = LightDiff.diff(var1.lit, var2);
        if (var6.toRestore().isEmpty() && var6.toLight().isEmpty()) {
            return;
        }
        var1.lit = new HashMap(var2);
        // las celdas que cambian enseñan la luz más alta de todas las linternas: apartar una no apaga la de otro
        java.util.List<Map<Long, Integer>> all = new ArrayList<>();
        all.add(var1.lit);
        for (State other : this.states.values()) {
            if (other != var1) {
                all.add(other.lit);
            }
        }
        java.util.Set<Long> changed = new java.util.HashSet<>(var6.toRestore());
        changed.addAll(var6.toLight().keySet());
        HashMap var7 = new HashMap();
        for (long cell : changed) {
            int level = LightDiff.brightest(all, cell);
            if (level == 0 && var5.contains(cell)) {
                continue;
            }
            int x = LightDiff.unpackX(cell);
            int y = LightDiff.unpackY(cell);
            int z = LightDiff.unpackZ(cell);
            var7.put(Position.block(x, y, z), level == 0 ? var4.getBlockAt(x, y, z).getBlockData() : this.lightData[level]);
        }
        for (Player var15 : var3) {
            if (var15.getWorld() == var4) {
                var15.sendMultiBlockChange(var7);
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

    public void clear(UUID var1, Collection<Player> var2, World var3) {
        State var4 = (State)this.states.remove(var1);
        if (var4 != null) {
            this.send(var4, Map.of(), var2, var3, (Set)this.reserved.get());
        }

    }

    public void clearAll(Collection<Player> var1, World var2) {
        Iterator var3 = (new ArrayList(this.states.keySet())).iterator();

        while(var3.hasNext()) {
            UUID var4 = (UUID)var3.next();
            this.clear(var4, var1, var2);
        }

    }

    private static final class State {
        final BatteryModel battery;
        final Beam beam = new Beam();
        boolean on = true;
        boolean announcedEmpty;
        int flickerTicks;
        long disabledUntil;
        Map<Long, Integer> lit = new HashMap();

        State(BatteryModel var1) {
            this.battery = var1;
        }
    }
}
