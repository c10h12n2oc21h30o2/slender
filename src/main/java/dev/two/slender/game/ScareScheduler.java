package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.Cue;
import dev.two.slender.logic.Deck;
import dev.two.slender.logic.DeathShot;
import dev.two.slender.logic.FearPacer;
import dev.two.slender.logic.FigureShape;
import dev.two.slender.logic.LightDiff;
import dev.two.slender.logic.Loudness;
import dev.two.slender.logic.Stage;
import dev.two.slender.map.PageSpot;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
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
 * Los sustos de cada jugador (1.17): ruidos cada vez más seguidos, silencio y el falso Slender, que solo ve él y no
 * hace nada. El ritmo lo lleva {@link FearPacer} y el sitio lo busca {@link Stage}; aquí se le enseña y se le hace oír.
 */
public final class ScareScheduler {
    /**
     * Lejos y a un lado; a la espalda tras unos pasos; delante al volver la luz; de lado a lado; detrás de una página; y
     * en plena cara (solo el imitador de la noche).
     */
    public enum Scare {
        FAR("lejos", 14, 16, 160, 0.12, 0), BEHIND("espalda", 26, 12, 180, 0.4, 0.5), BLACKOUT("apagón", 40, 14, 20, 0.8, 0.35),
        CROSSING("cruce", 40, 0, 0, 0.7, 0), PAGE("página", 26, 14, 200, 0.4, 0.5),
        FACE("cara", 0, 12, 0, 1.2, 1);

        final String label;
        /** A cuántos grados del centro cuenta como visto, cuánto se queda desde entonces y cuánto espera (ticks). */
        final double cone;
        final int stay;
        final int patience;
        /** Cómo de abiertos lleva los tentáculos al asomar, y cuánto alarga las manos al verlo. */
        final double open;
        final double reach;

        Scare(String label, double cone, int stay, int patience, double open, double reach) {
            this.label = label;
            this.cone = cone;
            this.stay = stay;
            this.patience = patience;
            this.open = open;
            this.reach = reach;
        }
    }

    /** El golpe de sonido al tenerlo cerca: dos capas, y no siempre las mismas. */
    private enum Sting {
        CURSE(Sound.ENTITY_ELDER_GUARDIAN_CURSE, 1F, 1F, Sound.BLOCK_END_PORTAL_SPAWN, 0.8F, 1.3F),
        SHRIEK(Sound.ENTITY_ENDERMAN_DEATH, 1F, 0.5F, Sound.ITEM_TRIDENT_THUNDER, 0.8F, 0.7F),
        WAIL(Sound.ENTITY_GHAST_HURT, 1F, 0.5F, Sound.ENTITY_WITHER_SPAWN, 0.3F, 1.6F),
        FACE(Sound.ENTITY_GHAST_SCREAM, 1F, 0.6F, Sound.ENTITY_ENDERMAN_SCREAM, 1F, 0.5F);

        final Sound high;
        final float highVolume;
        final float highPitch;
        final Sound low;
        final float lowVolume;
        final float lowPitch;

        Sting(Sound high, float highVolume, float highPitch, Sound low, float lowVolume, float lowPitch) {
            this.high = high;
            this.highVolume = highVolume;
            this.highPitch = highPitch;
            this.low = low;
            this.lowVolume = lowVolume;
            this.lowPitch = lowPitch;
        }

        void play(Player p, Location at) {
            p.playSound(at, this.high, SoundCategory.HOSTILE, this.highVolume, this.highPitch);
            p.playSound(at, this.low, SoundCategory.HOSTILE, this.lowVolume, this.lowPitch);
        }
    }

    /** Hasta dónde se buscan sitios, y a qué distancia el de verdad ya da miedo de sobra. */
    static final double RADIUS = 26;
    private static final double REAL_NEAR = 18;
    /** Los ticks que se le dan para girarse antes de asomar: así llega ya mirándole. */
    private static final int TURN = 6;
    /** Los que tarda en echársele encima con los tentáculos al verlo. */
    private static final int UNFOLD = 8;
    /** El falso no sube la estática por encima de esto: asusta, no mata. */
    private static final double STATIC_CAP = 55;
    private final Plugin plugin;
    private final SlenderConfig cfg;
    private final Msg msg;
    private final SightService sight;
    private final Flashlights flashlights;
    private final PageManager pages;
    private final Function<UUID, SurvivorState> states;
    private final Supplier<List<PageSpot>> freeSpots;
    private final Supplier<SlenderBody> real;
    /** Los sitios andables alrededor de un punto: {x, y, z} de los pies. */
    private final Function<Location, List<double[]>> floor;
    private final Map<UUID, Haunted> haunted = new HashMap<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private final Map<Scare, int[]> count = new EnumMap<>(Scare.class);

    public ScareScheduler(Plugin plugin, SlenderConfig cfg, Msg msg, SightService sight, Flashlights flashlights, PageManager pages,
            Function<UUID, SurvivorState> states, Supplier<List<PageSpot>> freeSpots, Supplier<SlenderBody> real,
            Function<Location, List<double[]>> floor) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.msg = msg;
        this.sight = sight;
        this.flashlights = flashlights;
        this.pages = pages;
        this.states = states;
        this.freeSpots = freeSpots;
        this.real = real;
        this.floor = floor;
    }

    /** Lo de un jugador: su ritmo, sus barajas y su falso Slender, que espera bajo el suelo con la cara ya cargada. */
    private final class Haunted {
        final FearPacer pacer;
        final Deck<Scare> scares;
        final Deck<Cue> cues;
        final Deck<Sting> stings;
        final SlenderBody body = new SlenderBody(ScareScheduler.this.plugin, ScareScheduler.this.cfg);
        Show show;

        Haunted(long tick, Random rnd) {
            this.pacer = new FearPacer(ScareScheduler.this.cfg.scares, rnd, tick / 20.0);
            this.scares = new Deck<>(List.of(Scare.FAR, Scare.BEHIND, Scare.BLACKOUT, Scare.CROSSING), rnd);
            this.cues = new Deck<>(List.of(Cue.values()), rnd);
            this.stings = new Deck<>(List.of(Sting.CURSE, Sting.SHRIEK, Sting.WAIL), rnd);
        }

        /** Lo deja esperando bajo él, y lo va llevando con él. */
        void park(Player p) {
            Location at = p.getLocation();
            if (!this.body.alive()) {
                this.body.prepare(at, false);
                this.body.showTo(p);
                return;
            }
            Location b = this.body.location();
            double down = at.getY() - b.getY() - SlenderBody.BELOW;
            if (this.show == null && (Math.abs(down) > 8 || Math.hypot(at.getX() - b.getX(), at.getZ() - b.getZ()) > 32)) {
                this.body.sink(at);
            }
        }
    }

    private static final class Show {
        final Scare kind;
        /** Cuándo asoma (antes, los pasos o el apagón) y cuándo lo hizo de verdad. */
        final long due;
        long placed = -1;
        long seen = -1;
        int onScreen;
        List<double[]> walk = List.of();
        Location lamp;

        Show(Scare kind, long due) {
            this.kind = kind;
            this.due = due;
        }
    }

    /** Cada segundo. tension: de 0 a 1 según las páginas; huyendo no hay falsos, solo lo que persigue. */
    public void tick(List<Player> players, double tension, boolean escape, long tick, Random rnd) {
        this.tasks.removeIf(t -> t.isCancelled() || !Bukkit.getScheduler().isQueued(t.getTaskId()));
        double now = tick / 20.0;
        for (Player p : players) {
            Haunted h = this.haunted(p, tick, rnd);
            h.park(p);
            if (this.realOne(p)) {
                h.pacer.real(now);
            }
            if (h.show != null) {
                continue;
            }
            switch (h.pacer.beat(now, tension)) {
                case CUE -> h.cues.next(c -> c.fits(indoors(p), tension, escape)).ifPresent(c -> this.cue(p, c, rnd));
                case SCARE -> {
                    if (escape) {
                        h.pacer.missed(now);
                    } else if (!this.launch(h, p, tick, rnd)) {
                        h.pacer.retry(now);
                    }
                }
                default -> {
                }
            }
        }
    }

    private Haunted haunted(Player p, long tick, Random rnd) {
        return this.haunted.computeIfAbsent(p.getUniqueId(), id -> new Haunted(tick, rnd));
    }

    /** ¿Que se calle la música? Viene un susto o lo tiene delante. */
    public boolean quiet(UUID id, long tick) {
        Haunted h = this.haunted.get(id);
        return h != null && h.pacer.quiet(tick / 20.0);
    }

    /** El de verdad cerca y sin pared por medio, o la estática subiendo: ese ya es el susto. */
    private boolean realOne(Player p) {
        SurvivorState st = this.states.apply(p.getUniqueId());
        SlenderBody b = this.real.get();
        return st != null && st.stat.level() >= 1 || b != null && b.alive() && b.location().getWorld() == p.getWorld()
                && b.location().distance(p.getLocation()) < REAL_NEAR && this.sight.lineOfSight(p.getEyeLocation(), b.center());
    }

    private static boolean indoors(Player p) {
        return p.getEyeLocation().getBlock().getLightFromSky() < 8;
    }

    // ---- los sustos ----

    /** El siguiente de la baraja que quepa donde está. */
    private boolean launch(Haunted h, Player p, long tick, Random rnd) {
        List<double[]> cells = this.floor.apply(p.getLocation());
        return h.scares.next(k -> (k != Scare.BLACKOUT || this.flashlights.isOn(p.getUniqueId()))
                && !this.places(k, p, cells, rnd).isEmpty()).map(k -> this.begin(h, p, k, tick, rnd)).orElse(false);
    }

    private boolean begin(Haunted h, Player p, Scare kind, long tick, Random rnd) {
        int delay = switch (kind) {
            case BEHIND -> 46;
            case BLACKOUT -> 44;
            case PAGE, FAR -> 8;
            case CROSSING, FACE -> TURN;
        };
        h.show = new Show(kind, tick + delay);
        h.body.grow();
        h.pacer.launched(tick / 20.0);
        if (kind == Scare.BEHIND) {
            this.steps(p, 9, 1.5, 5, 9);
        } else if (kind == Scare.FAR) {
            // la luz falla un momento, y al volver hay alguien
            this.flashlights.flicker(p.getUniqueId(), delay + 2);
        } else if (kind == Scare.BLACKOUT) {
            this.flashlights.disable(p.getUniqueId(), tick + delay);
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 0.8F, 0.6F);
        }
        return true;
    }

    /** Al coger una página, a veces está detrás. */
    public void onPage(Player p, int collected, int total, long tick, Random rnd) {
        Haunted h = this.haunted(p, tick, rnd);
        if (h.show == null && h.pacer.page(tick / 20.0, collected, total)
                && !this.places(Scare.PAGE, p, this.floor.apply(p.getLocation()), rnd).isEmpty()) {
            this.begin(h, p, Scare.PAGE, tick, rnd);
        }
    }

    /** Habilidad del Slender jugador: que uno de ellos lo vea donde no está. */
    public boolean apparition(Player p, long tick, Random rnd) {
        Haunted h = this.haunted(p, tick, rnd);
        h.park(p);
        return h.show == null && !this.places(Scare.FAR, p, this.floor.apply(p.getLocation()), rnd).isEmpty()
                && this.begin(h, p, Scare.FAR, tick, rnd);
    }

    /** Dónde cabe entero y se le puede ver desde donde está ahora; para el cruce, el paseo; para lo demás, un solo sitio. */
    private List<double[]> places(Scare kind, Player p, List<double[]> cells, Random rnd) {
        Location eye = p.getEyeLocation();
        double y = p.getLocation().getY();
        if (kind == Scare.CROSSING) {
            List<double[]> walk = Stage.crossing(cells, eye.getX(), y, eye.getZ(), eye.getYaw(), rnd);
            long visible = walk.stream().filter(c -> this.visible(eye, c)).count();
            return walk.stream().allMatch(c -> fits(eye.getWorld(), c)) && visible >= 0.6 * walk.size() ? walk : List.of();
        }
        List<Stage.Zone> zones = switch (kind) {
            case BEHIND -> List.of(Stage.BEHIND);
            case BLACKOUT -> List.of(Stage.BLACKOUT);
            case PAGE -> List.of(Stage.PAGE, Stage.PAGE_FAR);
            default -> List.of(Stage.FAR);
        };
        return zones.stream().flatMap(z -> Stage.pick(cells, eye.getX(), y, eye.getZ(), eye.getYaw(), z, rnd).stream())
                .filter(c -> fits(eye.getWorld(), c) && this.visible(eye, c)).limit(1).toList();
    }

    /** Mide 2,7: hacen falta casi tres bloques libres y secos. */
    private static boolean fits(World w, double[] c) {
        for (double up : new double[]{0.1, 1.1, 2.1, 2.65}) {
            Block b = w.getBlockAt((int) Math.floor(c[0]), (int) Math.floor(c[1] + up), (int) Math.floor(c[2]));
            if (!b.isPassable() || b.isLiquid()) {
                return false;
            }
        }
        return true;
    }

    /** Se le ven la cara y el pecho. */
    private boolean visible(Location eye, double[] c) {
        return this.sight.lineOfSight(eye, new Location(eye.getWorld(), c[0], c[1] + 2.35, c[2]))
                && this.sight.lineOfSight(eye, new Location(eye.getWorld(), c[0], c[1] + 1.5, c[2]));
    }

    /** Cada 2 ticks: lo que esté en marcha. */
    public void tickApparitions(long tick, double tension, Random rnd) {
        this.haunted.forEach((id, h) -> {
            Player p = Bukkit.getPlayer(id);
            if (h.show != null && p != null) {
                this.step(h, h.show, p, tick, tension, rnd);
            }
        });
    }

    private void step(Haunted h, Show s, Player p, long tick, double tension, Random rnd) {
        if (s.placed < 0) {
            if (tick < s.due && tick >= s.due - TURN) {
                boolean behind = s.kind == Scare.BEHIND || s.kind == Scare.PAGE;
                h.body.face(p.getLocation().getYaw() + (behind ? 0 : 180));
            } else if (tick >= s.due && !this.place(h, s, p, tick, rnd)) {
                this.finish(h, p, tick, tension);
            }
            return;
        }
        long shown = tick - s.placed;
        if (s.kind == Scare.CROSSING && !this.walk(h, s, p, shown)) {
            this.finish(h, p, tick, tension);
            return;
        }
        double d = h.body.location().distance(p.getLocation());
        if (s.seen < 0) {
            s.onScreen += this.sight.looksAt(p, 45, 48, h.body.center(), h.body.head()) ? 2 : 0;
            if (d < 4 || s.onScreen >= 30 || this.sight.looksAt(p, s.kind.cone, 48, h.body.center(), h.body.head())) {
                s.seen = tick;
                if (s.kind != Scare.CROSSING) {
                    h.body.pose(new FigureShape.Pose(1.1, rnd.nextDouble() * 6, -24, s.kind.reach, 0), UNFOLD);
                }
                this.count.get(s.kind)[1]++;
                this.sting(h, s, p, tick);
            } else if (s.kind != Scare.CROSSING && shown >= s.kind.patience) {
                this.finish(h, p, tick, tension);
            } else if (shown == 40) {
                this.lure(h, s, p);
            }
        } else if (s.kind != Scare.CROSSING && (tick - s.seen >= s.kind.stay || d < 3 && s.kind != Scare.FACE)) {
            this.blink(p, tick);
            this.finish(h, p, tick, tension);
        }
    }

    private boolean place(Haunted h, Show s, Player p, long tick, Random rnd) {
        if (!h.body.alive()) {
            return false;
        }
        if (s.kind == Scare.FACE) {
            this.inHisFace(h, s, p);
            h.body.pose(new FigureShape.Pose(1.2, 0, 24, s.kind.reach, 0), 0);
            this.placed(s, tick);
            return true;
        }
        List<double[]> at = this.places(s.kind, p, this.floor.apply(p.getLocation()), rnd);
        if (at.isEmpty()) {
            return false;
        }
        s.walk = at;
        this.placed(s, tick);
        this.stand(h, s, p, at.get(0));
        if (s.kind == Scare.CROSSING) {
            p.playSound(Atmosphere.towards(p, h.body.head(), 5), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.HOSTILE, 1F, 0.6F);
        }
        return true;
    }

    private void placed(Show s, long tick) {
        s.placed = tick;
        this.count.computeIfAbsent(s.kind, k -> new int[2])[0]++;
    }

    /** De pie en esa casilla, mirándole. */
    private void stand(Haunted h, Show s, Player p, double[] c) {
        Location at = new Location(p.getWorld(), c[0], c[1], c[2]);
        h.body.moveTo(at, p.getLocation());
        // en cada sitio, los tentáculos y la cabeza de otra manera: nunca se le ve moverlos
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        h.body.pose(new FigureShape.Pose(s.kind.open, rnd.nextDouble(6), rnd.nextBoolean() ? 24 : -24, 0, 0), 0);
        this.lamp(s, p, at.add(0, 2.3, 0), s.kind == Scare.BLACKOUT ? 12 : 9);
    }

    /** Cruza a saltos, sin mover un pie: asoma 6 ticks, falta 2 y ya está dos casillas más allá; false al acabar. */
    private boolean walk(Haunted h, Show s, Player p, long shown) {
        int i = (int) (shown / 8) * 2;
        if (i >= s.walk.size()) {
            return false;
        }
        if (shown % 8 == 6) {
            h.body.sink(h.body.location());
        } else if (shown % 8 == 0 && shown > 0) {
            this.stand(h, s, p, s.walk.get(i));
            p.playSound(Atmosphere.towards(p, h.body.head(), 5), Sound.ENTITY_CREAKING_TWITCH, SoundCategory.HOSTILE, 1F, 0.8F);
        }
        return true;
    }

    /** Una luz tenue en su cara, que solo ve él. */
    private void lamp(Show s, Player p, Location at, int level) {
        this.lampOff(s, p);
        Block b = at.getBlock();
        if ((b.getType().isAir() || b.getType() == Material.LIGHT)
                && !this.pages.framePositions().contains(LightDiff.pack(b.getX(), b.getY(), b.getZ()))) {
            Levelled light = (Levelled) Material.LIGHT.createBlockData();
            light.setLevel(level);
            p.sendBlockChange(b.getLocation(), light);
            s.lamp = b.getLocation();
        }
    }

    private void lampOff(Show s, Player p) {
        if (s.lamp != null) {
            p.sendBlockChange(s.lamp, s.lamp.getBlock().getBlockData());
            s.lamp = null;
        }
    }

    /** Lo acaba de ver: golpe de sonido y un chispazo de estática. */
    private void sting(Haunted h, Show s, Player p, long tick) {
        Location ear = Atmosphere.towards(p, h.body.head(), 2);
        if (s.kind == Scare.FACE) {
            Sting.FACE.play(p, ear);
            p.sendHurtAnimation(0F);
        } else if (s.kind == Scare.FAR) {
            p.playSound(ear, Sound.EVENT_MOB_EFFECT_RAID_OMEN, SoundCategory.HOSTILE, 1F, 0.8F);
        } else if (s.kind != Scare.CROSSING) {
            h.stings.next(x -> true).ifPresent(x -> x.play(p, ear));
        }
        p.playSound(p.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, 0.6F, 0.9F);
        SurvivorState st = this.states.apply(p.getUniqueId());
        if (st != null) {
            st.glitchUntil = tick + 16;
            if (st.stat.value() < STATIC_CAP) {
                st.stat.bump(6);
            }
        }
    }

    /** Lleva un rato y no se ha dado cuenta: un crujido por ese lado. */
    private void lure(Haunted h, Show s, Player p) {
        if (s.kind == Scare.FAR) {
            p.playSound(Atmosphere.towards(p, h.body.head(), 5), Sound.ENTITY_CREAKING_SWAY, SoundCategory.HOSTILE, 1F, 0.6F);
        } else if (s.kind == Scare.BEHIND || s.kind == Scare.PAGE) {
            step(p, Atmosphere.towards(p, h.body.location(), 5), 0.7F);
            p.playSound(Atmosphere.towards(p, h.body.head(), 5), Sound.ENTITY_CREAKING_TWITCH, SoundCategory.HOSTILE, 1F, 0.7F);
        }
    }

    /** Un corte de señal a oscuras y ya no está (la ceguera solo tapa de verdad mientras le quedan más de 20 ticks). */
    private void blink(Player p, long tick) {
        SurvivorState st = this.states.apply(p.getUniqueId());
        if (st != null) {
            st.cutUntil = tick + 6;
        }
        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 26, 0, false, false, false));
        this.flashlights.flicker(p.getUniqueId(), 8);
        p.playSound(p.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, SoundCategory.HOSTILE, 0.5F, 0.6F);
    }

    private void finish(Haunted h, Player p, long tick, double tension) {
        Show s = h.show;
        this.takeAway(h, p);
        if (s.seen >= 0) {
            h.pacer.seen(tick / 20.0, tension);
        } else if (s.placed >= 0) {
            h.pacer.missed(tick / 20.0);
        } else {
            h.pacer.retry(tick / 20.0);
        }
    }

    private void takeAway(Haunted h, Player p) {
        Show s = h.show;
        h.show = null;
        if (s != null) {
            h.body.shrink();
        }
        if (s != null && s.placed >= 0 && p != null) {
            this.lampOff(s, p);
            h.body.sink(p.getLocation());
        }
    }

    /** El imitador se descubre: la cara delante un instante. Sigue vivo, así que ni se le gira ni se le frena. */
    public void jumpscare(Player p, long tick, Random rnd) {
        Haunted h = this.haunted(p, tick, rnd);
        this.takeAway(h, p);
        h.park(p);
        this.begin(h, p, Scare.FACE, tick, rnd);
    }

    private void inHisFace(Haunted h, Show s, Player p) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().setY(0);
        dir = dir.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : dir.normalize();
        RayTraceResult wall = eye.getWorld().rayTraceBlocks(eye, dir, 2, FluidCollisionMode.NEVER, true);
        double room = wall == null ? 2 : wall.getHitPosition().distance(eye.toVector());
        Location at = eye.clone().add(dir.multiply(Math.max(DeathShot.CLOSEST, Math.min(DeathShot.NEAR, room - DeathShot.HEAD))
                + h.body.lean(p)));
        at.setY(eye.getY() - h.body.faceHeight());
        h.body.moveTo(at, p.getLocation());
        this.lamp(s, p, at.clone().add(0, h.body.faceHeight(), 0), 15);
    }

    // ---- los ruidos ----

    private void cue(Player p, Cue cue, Random rnd) {
        switch (cue) {
            case STEPS -> this.footsteps(p, rnd);
            case WHISPER -> this.whisper(p, rnd);
            case BREATH -> {
                this.play(p, behind(p, 1), Sound.ENTITY_PLAYER_BREATH, 1, 0.6);
                this.later(p, 16, () -> this.play(p, behind(p, 0.7), Sound.ENTITY_PLAYER_BREATH, 1, 0.5));
            }
            case FLICKER -> this.flashlights.flicker(p.getUniqueId(), 8 + rnd.nextInt(12));
            case SCREAM -> this.play(p, Atmosphere.around(p, rnd, 11), Sound.ENTITY_GHAST_SCREAM, 0.7, 0.5);
            case KNOCKS -> {
                Location door = Atmosphere.around(p, rnd, 9);
                for (int i = 0; i < 3; i++) {
                    this.later(p, i * 11, () -> this.play(p, door, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 0.35, 0.6));
                }
            }
            case DOOR -> {
                Location door = Atmosphere.around(p, rnd, 7);
                this.play(p, door, Sound.BLOCK_WOODEN_DOOR_OPEN, 1, 0.5);
                this.later(p, 26, () -> this.play(p, door, Sound.BLOCK_WOODEN_DOOR_CLOSE, 1, 0.6));
            }
            case CREAK -> this.play(p, Atmosphere.around(p, rnd, 5), Sound.ENTITY_CREAKING_SWAY, 1, 0.6);
            case LAUGH -> this.play(p, Atmosphere.around(p, rnd, 8), Sound.ENTITY_WITCH_AMBIENT, 0.6, 0.55);
            case BRANCH -> {
                Location at = Atmosphere.around(p, rnd, 5);
                this.play(p, at, Sound.BLOCK_WOOD_BREAK, 1, 0.7);
                this.play(p, at, Sound.ENTITY_CREAKING_TWITCH, 1, 0.9);
            }
            case WINGS -> this.play(p, Atmosphere.around(p, rnd, 4).add(0, 3, 0), Sound.ENTITY_BAT_TAKEOFF, 0.7, 0.7);
            case HOWL -> this.play(p, Atmosphere.around(p, rnd, 6), Sound.ENTITY_FOX_SCREECH, 1, 0.5);
            case FAKE_PAGE -> this.fakePage(p);
        }
    }

    private void play(Player p, Location at, Sound sound, double volume, double pitch) {
        p.playSound(at, sound, SoundCategory.HOSTILE, (float) volume, (float) pitch);
    }

    private void later(Player p, long ticks, Runnable r) {
        this.tasks.add(Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            if (p.isOnline()) {
                r.run();
            }
        }, ticks));
    }

    /** Un punto a su espalda, a la altura de los oídos. */
    private static Location behind(Player p, double blocks) {
        Vector back = p.getEyeLocation().getDirection().setY(0);
        back = back.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : back.normalize();
        return p.getEyeLocation().subtract(back.multiply(blocks));
    }

    /** Alguien pisa ahí, en el mismo suelo que él. */
    private static void step(Player p, Location at, float pitch) {
        NamespacedKey floor = Registry.SOUNDS.getKey(
                p.getLocation().subtract(0, 0.2, 0).getBlock().getBlockData().getSoundGroup().getStepSound());
        Loudness.Placing how = Loudness.step(floor == null ? "BLOCK_GRASS_STEP" : floor.getKey().toUpperCase(Locale.ROOT).replace('.', '_'));
        Sound sound = MapAmbience.named(how.sound());
        if (sound != null) {
            p.playSound(at, sound, SoundCategory.HOSTILE, (float) how.volume(), pitch);
        }
    }

    /** Pasos detrás que se acercan: el del suelo de verdad y, por debajo, el peso. */
    private void steps(Player p, double from, double to, int howMany, int every) {
        for (int i = 0; i < howMany; i++) {
            double back = from + (to - from) * i / Math.max(1, howMany - 1);
            this.later(p, (long) i * every, () -> {
                Location at = behind(p, back).subtract(0, 1.4, 0);
                step(p, at, 0.75F);
                this.play(p, at, Sound.ENTITY_HOGLIN_STEP, 0.35, 0.6);
            });
        }
    }

    public void footsteps(Player p, Random rnd) {
        this.steps(p, 6, 2, 4, 10);
    }

    public void whisper(Player p, Random rnd) {
        Location at = behind(p, 1.5);
        switch (rnd.nextInt(3)) {
            case 0 -> this.play(p, at, Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 0.5, 0.6);
            case 1 -> this.play(p, at, Sound.ENTITY_EVOKER_PREPARE_WOLOLO, 0.35, 0.5);
            default -> this.play(p, at, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, 0.25, 0.5);
        }
    }

    /** Una página que no es: en el sitio libre más cercano, entre 4 y 30 bloques. */
    public void fakePage(Player p) {
        if (this.pages.hasFake(p.getUniqueId())) {
            return;
        }
        PageSpot best = null;
        double near = 30;
        for (PageSpot s : this.freeSpots.get()) {
            double d = p.getLocation().distance(new Location(p.getWorld(), s.pos().x() + 0.5, s.pos().y(), s.pos().z() + 0.5));
            if (d < near && d > 4) {
                near = d;
                best = s;
            }
        }
        if (best != null) {
            this.pages.spawnFake(p.getWorld(), best, p);
        }
    }

    public boolean onFakePage(Player p, Entity frame, Random rnd) {
        if (!this.pages.isFake(frame)) {
            return false;
        }
        this.pages.removeFake(frame);
        p.sendActionBar(this.msg.get("fake-page"));
        this.whisper(p, rnd);
        SurvivorState st = this.states.apply(p.getUniqueId());
        if (st != null) {
            st.stat.bump(25);
        }
        return true;
    }

    // ---- recoger ----

    /** Ha muerto, ha escapado o se va: se acabó para él. */
    public void forget(UUID id) {
        Haunted h = this.haunted.remove(id);
        if (h != null) {
            this.takeAway(h, Bukkit.getPlayer(id));
            h.body.remove();
        }
    }

    public void clear() {
        List.copyOf(this.haunted.keySet()).forEach(this::forget);
        this.tasks.forEach(BukkitTask::cancel);
        this.tasks.clear();
    }

    /** «lejos 4/3, espalda 2/2»: cuántos han salido y cuántos se han visto. */
    public String summary() {
        return this.count.isEmpty() ? "ninguno" : this.count.entrySet().stream()
                .map(e -> e.getKey().label + " " + e.getValue()[0] + "/" + e.getValue()[1]).collect(Collectors.joining(", "));
    }
}
