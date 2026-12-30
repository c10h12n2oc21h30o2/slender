package dev.two.slender.game;

import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.DeathShot;
import dev.two.slender.logic.LightDiff;
import dev.two.slender.logic.Signal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * La muerte vista por quien muere (1.17): le gira la cabeza, ve a El Hueco plantado en lo oscuro, se le echa encima y
 * todo se va a negro. El guion, en {@link DeathShot}. Va en su propia tarea: la partida puede acabar mientras tanto.
 */
public final class DeathScene {
    private static final double EYES = 1.62;
    private static final int SIDES = 24;
    private static final String SCREAM = "grito.muerte";
    /** Lo que aguanta la nieve sobre el negro: el juego tarda algún fotograma en pintarlo, y se vería la sala (ticks). */
    private static final int COVERS = 2;
    /** Lo que tarda en oírsele, ya en negro (ticks). */
    private static final int SAYS = 5;
    private final Plugin plugin;
    private final SlenderConfig cfg;
    private final Hud hud;
    /** Celdas donde no se puede poner una luz falsa (los marcos de las páginas). */
    private final Supplier<Set<Long>> reserved;
    private final SnowScreen snow;
    private final Voices voices;
    private final Map<UUID, Shot> shots = new HashMap<>();

    DeathScene(Plugin plugin, SlenderConfig cfg, Hud hud, SnowScreen snow, Voices voices, Supplier<Set<Long>> reserved) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.hud = hud;
        this.snow = snow;
        this.voices = voices;
        this.reserved = reserved;
    }

    /**
     * @param killer por dónde está el de verdad (null si anda lejos): se le gira hacia él si por ahí cabe
     * @param hidden lo que no pinta nada en el plano: el de verdad y el cadáver
     * @param real   el de verdad, para los móviles, a los que se les cambia de soporte sobre la marcha; null si no lo hay
     * @param onEnd  al recobrar la vista
     */
    public void play(Player p, Location killer, List<Entity> hidden, SlenderBody real, Runnable onEnd) {
        this.stop(p.getUniqueId());
        Shot s = new Shot(p, killer, hidden, real, onEnd);
        this.shots.put(p.getUniqueId(), s);
        s.task = Bukkit.getScheduler().runTaskTimer(this.plugin, s::tick, 1L, 1L);
        s.tick();
    }

    public boolean playing(UUID id) {
        return this.shots.containsKey(id);
    }

    /** Lo que le taparía la cara (títulos, chat) sale cuando ya está en negro; si no está muriendo, ahora mismo. */
    public void after(Player p, Runnable r) {
        Shot s = this.shots.get(p.getUniqueId());
        if (s == null || s.t > DeathShot.RESULT) {
            r.run();
        } else {
            s.later.add(r);
        }
    }

    /** Corta la escena y le devuelve la vista (lo reviven, se va o se recoge la partida). */
    public void stop(UUID id) {
        Shot s = this.shots.remove(id);
        if (s != null) {
            s.restore();
        }
    }

    public void clear() {
        List.copyOf(this.shots.keySet()).forEach(this::stop);
    }

    private final class Shot {
        final Player p;
        final Location at;
        final Vector eye;
        final double yaw;
        final double start;
        final boolean bedrock;
        final SlenderBody actor;
        final List<Entity> hidden;
        final SlenderBody real;
        final Runnable onEnd;
        final List<Runnable> later = new ArrayList<>();
        final Map<Location, BlockData> fakes = new HashMap<>();
        Location lamp;
        int level;
        /** ¿Veía al de verdad con la figura de los móviles? */
        boolean saw;
        BukkitTask task;
        int t;

        Shot(Player p, Location killer, List<Entity> hidden, SlenderBody real, Runnable onEnd) {
            this.p = p;
            this.at = p.getLocation();
            this.eye = this.at.toVector().add(new Vector(0, EYES, 0));
            this.bedrock = Atmosphere.bedrock(p);
            this.hidden = hidden.stream().filter(p::canSee).toList();
            this.real = real;
            this.onEnd = onEnd;
            double wanted = this.at.getYaw();
            if (killer != null && killer.getWorld() == this.at.getWorld()) {
                Vector to = killer.toVector().subtract(this.at.toVector()).setY(0);
                if (to.lengthSquared() > 0.04) {
                    wanted = this.at.clone().setDirection(to).getYaw();
                }
            }
            DeathShot.Side side = DeathShot.side(this.room(), wanted);
            this.yaw = side.yaw();
            this.start = side.start();
            this.actor = new SlenderBody(DeathScene.this.plugin, DeathScene.this.cfg, DeathScene.this.voices);
        }

        void tick() {
            if (!this.p.isOnline()) {
                DeathScene.this.stop(this.p.getUniqueId());
                return;
            }
            if (this.t == 0) {
                this.open();
            }
            if (this.t < DeathShot.BLACK) {
                this.look();
                this.pose();
                DeathScene.this.snow.dying(this.p, this.t);
            }
            if (this.t == Signal.DYING && this.bedrock && DeathScene.this.voices.has(this.p)) {
                // en un móvil, los bordes rojos y la estática son dos brumas, y las dos a la vez no se ven
                this.p.setWorldBorder(null);
            }
            if (this.t == DeathShot.LUNGE) {
                if (!DeathScene.this.voices.with(this.p, SoundCategory.MASTER, SCREAM, Voices.FULL)) {
                    this.sound(Sound.ENTITY_GHAST_SCREAM, 1F, 0.55F);
                    this.sound(Sound.ENTITY_ENDERMAN_SCREAM, 1F, 0.5F);
                }
                this.sound(Sound.ENTITY_WARDEN_SONIC_BOOM, 1F, 0.65F);
                this.others();
            } else if (this.t >= DeathShot.HIT && this.t < DeathShot.BLACK && (this.t - DeathShot.HIT) % 10 == 0) {
                if (this.t == DeathShot.HIT) {
                    this.blood();
                }
                this.p.sendHurtAnimation(0F);
            } else if (this.t == DeathShot.BLACK) {
                this.black();
            } else if (this.t == DeathShot.BLACK + COVERS) {
                DeathScene.this.snow.clear(this.p);
            } else if (this.t == DeathShot.BLACK + SAYS) {
                DeathScene.this.voices.tell(this.p, "voz.dame_tu_cara", -15);
            } else if (this.t == DeathShot.RESULT) {
                List.copyOf(this.later).forEach(Runnable::run);
            } else if (this.t >= DeathShot.END) {
                DeathScene.this.stop(this.p.getUniqueId());
                this.onEnd.run();
                return;
            }
            this.t++;
        }

        /** Silencio, a oscuras, sin nada delante: de espectador no hay mano ni barras, y con velocidad 0 no se mueve. */
        void open() {
            this.p.setGameMode(GameMode.SPECTATOR);
            this.p.setFlySpeed(0F);
            this.p.setVelocity(new Vector());
            this.p.stopAllSounds();
            this.p.clearTitle();
            this.p.sendActionBar(Component.empty());
            DeathScene.this.hud.hide(this.p);
            this.p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, DeathShot.END + 40, 0, false, false, false));
            this.hidden.forEach(e -> this.p.hideEntity(DeathScene.this.plugin, e));
            this.saw = this.real != null && this.real.leave(this.p);
            this.actor.prepare(this.place(0, 0), false);
            this.actor.showTo(this.p);
            this.actor.grow();
            this.sound(Sound.BLOCK_BEACON_DEACTIVATE, 1F, 0.5F);
            this.sound(Sound.ENTITY_CREAKING_ACTIVATE, 1F, 0.6F);
        }

        void look() {
            if (this.p.getLocation().distanceSquared(this.at) > 0.01) {
                this.p.teleport(this.at);
            }
            boolean shaking = this.t > DeathShot.HIT;
            if (this.t % (this.bedrock ? 4 : shaking ? 2 : 1) != 0) {
                return;
            }
            double k = DeathShot.turn(this.t);
            double shake = shaking ? 1.3 : 0;
            this.p.setRotation(Location.normalizeYaw((float) (this.at.getYaw() + DeathShot.shortest(this.at.getYaw(), this.yaw) * k
                    + jitter(shake))), (float) (this.at.getPitch() * (1 - k) + jitter(shake)));
        }

        /** Se planta, se lanza y se le queda mirando con espasmos. */
        void pose() {
            boolean near = this.t > DeathShot.HIT;
            if (this.t < DeathShot.SEEN) {
                return;
            }
            if (!near || this.t % 3 == 0) {
                this.stand(near);
            }
            DeathShot.pose(this.t).ifPresent(s -> this.actor.pose(s.pose(), s.ticks()));
        }

        void stand(boolean near) {
            Location l = this.place(near ? jitter(0.03) : 0, near ? jitter(9) : 0);
            this.actor.put(l);
            if (this.t == DeathShot.LUNGE + 1) {
                this.actor.entity().swingMainHand();
                this.actor.entity().swingOffHand();
            }
            this.light(l);
        }

        Location place(double side, double twist) {
            double r = Math.toRadians(this.yaw);
            double d = DeathShot.distance(this.t, this.start) + this.actor.lean(this.p);
            return new Location(this.at.getWorld(), this.eye.getX() - Math.sin(r) * d + Math.cos(r) * side,
                    this.eye.getY() - this.actor.faceHeight(), this.eye.getZ() + Math.cos(r) * d + Math.sin(r) * side,
                    Location.normalizeYaw((float) (this.yaw + 180 + twist)), (float) (twist * 0.6));
        }

        /** Un bloque de luz que solo ve él: en la celda de la cara o, si ahí hay algo, en la de sus ojos. */
        void light(Location feet) {
            Location cell = feet.clone().add(0, this.actor.faceHeight(), 0).getBlock().getLocation();
            if (!this.free(cell)) {
                cell = this.eye.toLocation(this.at.getWorld()).getBlock().getLocation();
            }
            int want = DeathShot.light(this.t);
            if (cell.equals(this.lamp) && want == this.level) {
                return;
            }
            if (this.lamp != null && !cell.equals(this.lamp)) {
                this.p.sendBlockChange(this.lamp, this.lamp.getBlock().getBlockData());
            }
            this.lamp = null;
            if (this.free(cell)) {
                Levelled data = (Levelled) Material.LIGHT.createBlockData();
                data.setLevel(want);
                this.p.sendBlockChange(cell, data);
                this.lamp = cell;
                this.level = want;
            }
        }

        boolean free(Location cell) {
            Material m = cell.getBlock().getType();
            return (m.isAir() || m == Material.LIGHT) && !DeathScene.this.reserved.get()
                    .contains(LightDiff.pack(cell.getBlockX(), cell.getBlockY(), cell.getBlockZ()));
        }

        /** Bordes rojos: el aviso de un límite del mundo que solo tiene él y que no está en ninguna parte. */
        void blood() {
            WorldBorder b = Bukkit.createWorldBorder();
            b.setCenter(this.at);
            b.setSize(10_000);
            b.setWarningDistance(Integer.MAX_VALUE / 4);
            this.p.setWorldBorder(b);
        }

        /** Portazo (con el paquete, se corta la señal) y negro: seis bloques falsos alrededor de los ojos. */
        void black() {
            this.p.stopAllSounds();
            if (!DeathScene.this.voices.with(this.p, SoundCategory.MASTER, "corte", Voices.FULL)) {
                this.sound(Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 1F, 0.5F);
            }
            this.actor.remove();
            this.p.setWorldBorder(null);
            this.dark();
            Location cell = this.eye.toLocation(this.at.getWorld()).getBlock().getLocation();
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                Location c = cell.clone().add(d[0], d[1], d[2]);
                this.fakes.put(c, c.getBlock().getBlockData());
                this.p.sendBlockChange(c, Material.BLACK_CONCRETE.createBlockData());
            }
        }

        void dark() {
            if (this.lamp != null) {
                this.p.sendBlockChange(this.lamp, this.lamp.getBlock().getBlockData());
                this.lamp = null;
            }
        }

        void restore() {
            if (this.task != null) {
                this.task.cancel();
            }
            this.actor.remove();
            if (!this.p.isOnline()) {
                return;
            }
            this.dark();
            DeathScene.this.snow.clear(this.p);
            this.fakes.forEach(this.p::sendBlockChange);
            this.p.setWorldBorder(null);
            this.p.removePotionEffect(PotionEffectType.BLINDNESS);
            this.p.setFlySpeed(0.1F);
            this.hidden.forEach(e -> this.p.showEntity(DeathScene.this.plugin, e));
            if (this.saw) {
                this.real.back(this.p);
            }
            DeathScene.this.hud.show(this.p);
        }

        /** Los demás oyen el grito desde allí. */
        void others() {
            for (Player o : this.at.getWorld().getPlayers()) {
                if (o != this.p && !DeathScene.this.playing(o.getUniqueId())
                        && !DeathScene.this.voices.far(o, this.at, SoundCategory.HOSTILE, SCREAM, 1.8)) {
                    o.playSound(this.at, Sound.ENTITY_GHAST_SCREAM, SoundCategory.HOSTILE, 1.8F, 0.55F);
                }
            }
        }

        void sound(Sound s, float volume, float pitch) {
            this.p.playSound(this.eye.toLocation(this.at.getWorld()), s, SoundCategory.MASTER, volume, pitch);
        }

        /** El hueco libre hacia cada lado, con el ancho de la cabeza. */
        double[] room() {
            double[] out = new double[SIDES];
            World w = this.at.getWorld();
            for (int i = 0; i < SIDES; i++) {
                double r = Math.toRadians(i * 360.0 / SIDES);
                Vector dir = new Vector(-Math.sin(r), 0, Math.cos(r));
                out[i] = DeathShot.FAR + DeathShot.HEAD;
                for (double side : new double[]{0, -0.3, 0.3}) {
                    RayTraceResult hit = w.rayTraceBlocks(this.eye.clone().add(new Vector(Math.cos(r), 0, Math.sin(r)).multiply(side))
                            .toLocation(w), dir, out[i], FluidCollisionMode.NEVER, true);
                    if (hit != null) {
                        out[i] = Math.min(out[i], hit.getHitPosition().distance(this.eye));
                    }
                }
            }
            return out;
        }
    }

    private static double jitter(double max) {
        return (ThreadLocalRandom.current().nextDouble() * 2 - 1) * max;
    }
}
