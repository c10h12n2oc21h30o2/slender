package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.game.ScareKit.Sting;
import dev.two.slender.logic.Cue;
import dev.two.slender.logic.Deck;
import dev.two.slender.logic.DeathShot;
import dev.two.slender.logic.FearPacer;
import dev.two.slender.logic.FigureShape;
import dev.two.slender.logic.Mood;
import dev.two.slender.logic.Stage;
import dev.two.slender.logic.Tones;
import dev.two.slender.map.PageSpot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * Los sustos de cada jugador (1.17): ruidos cada vez más seguidos, silencio y el falso Slender, que solo ve él y no
 * hace nada. El ritmo lo lleva {@link FearPacer} y el sitio lo busca {@link Stage}; aquí se le enseña y se le hace oír.
 */
public final class ScareScheduler {
    /**
     * Lejos y a un lado; a la espalda tras unos pasos; delante al volver la luz; de lado a lado; detrás de una página; y
     * en plena cara (solo el imitador de la noche). El propio de cada mapa lleva su guion ({@link OwnScares}, 1.19).
     */
    public enum Scare {
        FAR("lejos", 14, 16, 160, 0.12, 0), BEHIND("espalda", 26, 12, 180, 0.4, 0.5), BLACKOUT("apagón", 40, 14, 20, 0.8, 0.35),
        CROSSING("cruce", 40, 0, 0, 0.7, 0), PAGE("página", 26, 14, 200, 0.4, 0.5),
        FACE("cara", 0, 12, 0, 1.2, 1), MAP("propio", 0, 0, 0, 0, 0);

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

    /** Hasta dónde se buscan sitios, y a qué distancia el de verdad ya da miedo de sobra. */
    static final double RADIUS = 26;
    private static final double REAL_NEAR = 18;
    /** Los ticks que se le dan para girarse antes de asomar: así llega ya mirándole. */
    private static final int TURN = 6;
    /** Los que tarda en echársele encima con los tentáculos al verlo. */
    private static final int UNFOLD = 8;
    /** Lo que se espera a que pase por donde quepa el susto propio del mapa; si no, saldrá en cuanto pase (ticks). */
    private static final long PATIENCE = 200;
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
    private final ScareKit kit;
    private final MapDoors doors;
    private final OwnScares own;
    private final Map<UUID, Haunted> haunted = new HashMap<>();
    /** A quién no se le molesta, y hasta cuándo (1.21). */
    private final Map<UUID, Long> held = new HashMap<>();
    /** Cuántos han salido y cuántos se han visto, de cada uno. */
    private final Map<String, int[]> count = new LinkedHashMap<>();

    public ScareScheduler(Plugin plugin, SlenderConfig cfg, Msg msg, Voices voices, SightService sight, Flashlights flashlights, PageManager pages,
            Function<UUID, SurvivorState> states, Supplier<List<PageSpot>> freeSpots, Supplier<SlenderBody> real,
            Function<Location, List<double[]>> floor, Mood mood, MapLamps lamps, MapDoors doors, Supplier<List<String>> names) {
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
        this.kit = new ScareKit(plugin, voices, sight, flashlights, pages, states, floor);
        this.doors = doors;
        this.own = new OwnScares(this.kit, msg, mood, lamps, doors, names);
    }

    ScareKit kit() {
        return this.kit;
    }

    /** Dónde no puede poner su luz la linterna. */
    java.util.Set<Long> reserved() {
        return this.kit.reserved();
    }

    /** Lo de un jugador: su ritmo, sus barajas y su falso Slender, que espera bajo el suelo con la cara ya cargada. */
    private final class Haunted {
        final FearPacer pacer;
        final Deck<Scare> scares;
        /** Los propios del mapa que aún no ha visto (1.22), en el orden que le ha tocado. */
        final List<Mood.Act> own;
        final Deck<Cue> cues;
        final Deck<Sting> stings;
        final Deck<String> whispers;
        final SlenderBody body = new SlenderBody(ScareScheduler.this.plugin, ScareScheduler.this.cfg, ScareScheduler.this.kit.voices);
        Show show;
        /** Desde cuándo se espera a que pase por donde quepa el propio, y si ya se le ha pasado el turno. */
        long waiting = -1;
        boolean overdue;

        Haunted(long tick, Random rnd) {
            this.pacer = new FearPacer(ScareScheduler.this.cfg.scares, rnd, tick / 20.0);
            List<Scare> usual = List.of(Scare.FAR, Scare.BEHIND, Scare.BLACKOUT, Scare.CROSSING);
            this.scares = ScareScheduler.this.cfg.ownScares
                    ? new Deck<>(Stream.concat(usual.stream(), Stream.of(Scare.MAP)).toList(), rnd).early(Scare.MAP, 2) : new Deck<>(usual, rnd);
            this.own = new ArrayList<>(ScareScheduler.this.own.all());
            Collections.shuffle(this.own, rnd);
            this.cues = new Deck<>(List.of(Cue.values()), rnd);
            this.stings = new Deck<>(List.of(Sting.CURSE, Sting.SHRIEK, Sting.WAIL), rnd);
            this.whispers = new Deck<>(Tones.PACK.group("susurro"), rnd);
        }

        /** Lo deja esperando bajo él, y lo va llevando con él; también durante los propios, que son largos. */
        void park(Player p) {
            Location at = p.getLocation();
            if (!this.body.alive()) {
                this.body.prepare(at, false);
                this.body.showTo(p);
                return;
            }
            Location b = this.body.location();
            double down = at.getY() - b.getY() - SlenderBody.BELOW;
            boolean waiting = this.show == null || this.show.act != null && at.getY() - b.getY() > SlenderBody.BELOW / 2;
            if (waiting && (Math.abs(down) > 8 || Math.hypot(at.getX() - b.getX(), at.getZ() - b.getZ()) > 32)) {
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
        /** El propio del mapa, que lleva su guion, y cuál es. */
        OwnAct act;
        Mood.Act which;

        Show(Scare kind, long due) {
            this.kind = kind;
            this.due = due;
        }

        String label() {
            return this.which == null ? this.kind.label : this.which.label;
        }
    }

    /** Cada segundo. tension: de 0 a 1 según las páginas; huyendo no hay falsos, solo lo que persigue. */
    public void tick(List<Player> players, double tension, boolean escape, long tick, Random rnd) {
        this.kit.tidy();
        double now = tick / 20.0;
        for (Player p : players) {
            Haunted h = this.haunted(p, tick, rnd);
            h.park(p);
            boolean held = this.held(p.getUniqueId(), tick);
            if (held || this.realOne(p)) {
                h.pacer.real(now);
            }
            if (held) {
                continue;
            }
            if (h.show != null && h.show.act != null && (escape || this.close(p))) {
                this.cut(h, p, tick, tension);
            }
            if (h.show != null || h.overdue && !escape && h.pacer.ripe(now)
                    && this.launchOwn(h, p, this.floor.apply(p.getLocation()), tick, rnd)) {
                continue;
            }
            switch (h.pacer.beat(now, tension)) {
                // dos voces a la vez no se entienden: el susurro, para luego
                case CUE -> h.cues.next(c -> c.fits(indoors(p), tension, escape) && (c != Cue.WHISPER || !this.kit.voices.speaking(p)))
                        .ifPresent(c -> this.cue(p, c, rnd));
                case SCARE -> {
                    if (escape) {
                        h.pacer.missed(now);
                    } else if (!this.launch(h, p, tick, rnd)) {
                        if (h.waiting < 0) {
                            h.pacer.retry(now);
                        } else {
                            h.pacer.lookOut(now);
                        }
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

    /** ¿Que se calle la música? Viene un susto, lo tiene delante o le está pasando algo peor. */
    public boolean quiet(UUID id, long tick) {
        Haunted h = this.haunted.get(id);
        return this.held(id, tick) || h != null && h.pacer.quiet(tick / 20.0);
    }

    /** Ni sustos, ni ruidos, ni música hasta entonces: le está pasando otra cosa. El que tuviera delante se va. */
    public void hold(Player p, long tick, long until) {
        this.held.put(p.getUniqueId(), until);
        Haunted h = this.haunted.get(p.getUniqueId());
        if (h != null && h.show != null) {
            this.cut(h, p, tick, 0);
        }
    }

    /** ¿Tiene alguno delante, o a punto? */
    public boolean showing(UUID id) {
        Haunted h = this.haunted.get(id);
        return h != null && h.show != null;
    }

    private boolean held(UUID id, long tick) {
        return tick < this.held.getOrDefault(id, 0L);
    }

    /** El de verdad cerca y sin pared por medio, o la estática subiendo: ese ya es el susto. */
    private boolean realOne(Player p) {
        SurvivorState st = this.states.apply(p.getUniqueId());
        return st != null && st.stat.level() >= 1 || this.close(p);
    }

    private boolean close(Player p) {
        SlenderBody b = this.real.get();
        return b != null && b.alive() && b.location().getWorld() == p.getWorld()
                && b.location().distance(p.getLocation()) < REAL_NEAR && this.sight.lineOfSight(p.getEyeLocation(), b.center());
    }

    static boolean indoors(Player p) {
        return p.getEyeLocation().getBlock().getLightFromSky() < 8;
    }

    // ---- los sustos ----

    /** El siguiente de la baraja que quepa donde está; al propio del mapa se le espera un poco y luego se le guarda el turno (1.19). */
    private boolean launch(Haunted h, Player p, long tick, Random rnd) {
        List<double[]> cells = this.floor.apply(p.getLocation());
        Predicate<Scare> fits = k -> k != Scare.MAP && (k != Scare.BLACKOUT || this.flashlights.isOn(p.getUniqueId()))
                && !this.places(k, p, cells, rnd).isEmpty();
        if (!h.overdue && h.scares.peek(k -> k == Scare.MAP || fits.test(k)).filter(k -> k == Scare.MAP).isPresent()) {
            if (this.launchOwn(h, p, cells, tick, rnd)) {
                return true;
            }
            h.waiting = h.waiting < 0 ? tick : h.waiting;
            if (tick - h.waiting < PATIENCE) {
                return false;
            }
            h.overdue = true;
        }
        h.waiting = -1;
        return h.scares.next(fits).map(k -> this.begin(h, p, k, tick, rnd)).orElse(false);
    }

    private boolean launchOwn(Haunted h, Player p, List<double[]> cells, long tick, Random rnd) {
        Optional<OwnScares.Found> found = this.own.open(p, h.body, cells, h.own, rnd);
        if (found.isEmpty()) {
            return false;
        }
        h.waiting = -1;
        h.overdue = false;
        h.scares.next(k -> k == Scare.MAP);
        return this.begin(h, found.get(), tick);
    }

    private boolean begin(Haunted h, OwnScares.Found found, long tick) {
        h.show = new Show(Scare.MAP, tick);
        h.show.act = found.act();
        h.show.which = found.which();
        h.body.grow();
        h.pacer.launched(tick / 20.0);
        this.placed(h.show, tick);
        return true;
    }

    private boolean begin(Haunted h, Player p, Scare kind, long tick, Random rnd) {
        int delay = switch (kind) {
            case BEHIND -> 46;
            case BLACKOUT -> 44;
            case PAGE, FAR -> 8;
            case CROSSING, FACE, MAP -> TURN;
        };
        h.show = new Show(kind, tick + delay);
        h.body.grow();
        h.pacer.launched(tick / 20.0);
        if (kind == Scare.BEHIND) {
            this.kit.steps(p, 9, 1.5, 5, 9);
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
            long visible = walk.stream().filter(c -> this.kit.visible(eye, c)).count();
            return walk.stream().allMatch(c -> ScareKit.fits(eye.getWorld(), c)) && visible >= 0.6 * walk.size() ? walk : List.of();
        }
        List<Stage.Zone> zones = switch (kind) {
            case BEHIND -> List.of(Stage.BEHIND);
            case BLACKOUT -> List.of(Stage.BLACKOUT);
            case PAGE -> List.of(Stage.PAGE, Stage.PAGE_FAR);
            default -> List.of(Stage.FAR);
        };
        return zones.stream().flatMap(z -> Stage.pick(cells, eye.getX(), y, eye.getZ(), eye.getYaw(), z, rnd).stream())
                .filter(c -> ScareKit.fits(eye.getWorld(), c) && this.kit.visible(eye, c)).limit(1).toList();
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
        if (s.act != null) {
            boolean more = s.act.step(tick);
            if (s.seen < 0 && s.act.noticed()) {
                s.seen = tick;
                this.count.get(s.label())[1]++;
            }
            if (!more) {
                this.finish(h, p, tick, tension);
            }
            return;
        }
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
                this.count.get(s.label())[1]++;
                this.sting(h, s, p, tick);
            } else if (s.kind != Scare.CROSSING && shown >= s.kind.patience) {
                this.finish(h, p, tick, tension);
            } else if (shown == 40) {
                this.lure(h, s, p);
            }
        } else if (s.kind != Scare.CROSSING && (tick - s.seen >= s.kind.stay || d < 3 && s.kind != Scare.FACE)) {
            this.kit.blink(p, tick);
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
        this.count.computeIfAbsent(s.label(), k -> new int[2])[0]++;
    }

    /** De pie en esa casilla, mirándole. */
    private void stand(Haunted h, Show s, Player p, double[] c) {
        Location at = new Location(p.getWorld(), c[0], c[1], c[2]);
        h.body.moveTo(at, p.getLocation());
        // en cada sitio, los tentáculos y la cabeza de otra manera: nunca se le ve moverlos
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        h.body.pose(new FigureShape.Pose(s.kind.open, rnd.nextDouble(6), rnd.nextBoolean() ? 24 : -24, 0, 0), 0);
        this.kit.dark(p, s.lamp);
        s.lamp = this.kit.light(p, at.add(0, 2.3, 0), s.kind == Scare.BLACKOUT ? 12 : 9);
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

    /** Lo acaba de ver: golpe de sonido y un chispazo de estática. */
    private void sting(Haunted h, Show s, Player p, long tick) {
        Location ear = Atmosphere.towards(p, h.body.head(), 2);
        if (s.kind == Scare.FACE) {
            this.kit.sting(p, ear, Sting.FACE);
            p.sendHurtAnimation(0F);
        } else if (s.kind == Scare.FAR) {
            p.playSound(ear, Sound.EVENT_MOB_EFFECT_RAID_OMEN, SoundCategory.HOSTILE, 1F, 0.8F);
        } else if (s.kind != Scare.CROSSING) {
            h.stings.next(x -> true).ifPresent(x -> this.kit.sting(p, ear, x));
        }
        this.kit.jolt(p, tick);
    }

    /** Lleva un rato y no se ha dado cuenta: un crujido por ese lado, o su garganta. */
    private void lure(Haunted h, Show s, Player p) {
        if (s.kind != Scare.BLACKOUT && this.kit.voices.play(p, Atmosphere.towards(p, h.body.head(), 5), "garganta", -22)) {
            return;
        }
        if (s.kind == Scare.FAR) {
            p.playSound(Atmosphere.towards(p, h.body.head(), 5), Sound.ENTITY_CREAKING_SWAY, SoundCategory.HOSTILE, 1F, 0.6F);
        } else if (s.kind == Scare.BEHIND || s.kind == Scare.PAGE) {
            ScareKit.step(p, Atmosphere.towards(p, h.body.location(), 5), 0.7F);
            p.playSound(Atmosphere.towards(p, h.body.head(), 5), Sound.ENTITY_CREAKING_TWITCH, SoundCategory.HOSTILE, 1F, 0.7F);
        }
    }

    /** Se lo cortan. El propio del mapa, si aún no lo había notado, volverá. */
    private void cut(Haunted h, Player p, long tick, double tension) {
        h.overdue |= h.show.act != null && h.show.seen < 0;
        this.finish(h, p, tick, tension);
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
        if (s != null && s.act != null) {
            s.act.stop();
            // cada uno, una vez por partida; si se cortó antes de que lo notara, puede volver, después de los que falten
            boolean left = h.own.remove(s.which);
            if (left && s.seen < 0) {
                h.own.add(s.which);
            } else if (h.own.isEmpty()) {
                h.scares.retire(Scare.MAP);
            }
        }
        if (s != null) {
            h.body.shrink();
        }
        if (s != null && s.placed >= 0 && p != null) {
            this.kit.dark(p, s.lamp);
            h.body.sink(p.getLocation());
        }
    }

    /** /slender susto (1.22): ese, ahora; false si no cabe donde está. */
    public boolean force(Player p, Mood.Act which, long tick, Random rnd) {
        Haunted h = this.haunted(p, tick, rnd);
        h.park(p);
        this.takeAway(h, p);
        Optional<OwnAct> act = this.own.open(which, p, h.body, this.floor.apply(p.getLocation()), rnd);
        return act.isPresent() && this.begin(h, new OwnScares.Found(which, act.get()), tick);
    }

    /** El imitador se descubre: la cara delante un instante. Sigue vivo, así que ni se le gira ni se le frena. */
    public void jumpscare(Player p, long tick, Random rnd) {
        this.held.remove(p.getUniqueId());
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
        s.lamp = this.kit.light(p, at.clone().add(0, h.body.faceHeight(), 0), 15);
    }

    // ---- los ruidos ----

    private void cue(Player p, Cue cue, Random rnd) {
        switch (cue) {
            case STEPS -> this.footsteps(p, rnd);
            case WHISPER -> this.whisper(p, rnd);
            case BREATH -> this.kit.breath(p);
            case FLICKER -> this.flashlights.flicker(p.getUniqueId(), 8 + rnd.nextInt(12));
            case SCREAM -> {
                if (!this.kit.voices.play(p, Atmosphere.around(p, rnd, 8), "grito.lejos", -23)) {
                    this.kit.play(p, Atmosphere.around(p, rnd, 11), Sound.ENTITY_GHAST_SCREAM, 0.7, 0.5);
                }
            }
            case KNOCKS -> {
                Location door = Atmosphere.around(p, rnd, 9);
                for (int i = 0; i < 3; i++) {
                    this.kit.later(p, i * 11, () -> this.kit.play(p, door, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 0.35, 0.6));
                }
            }
            case DOOR -> {
                if (this.doors.stir(p, p.getWorld().getPlayers())) {
                    break;
                }
                Location door = Atmosphere.around(p, rnd, 7);
                this.kit.play(p, door, Sound.BLOCK_WOODEN_DOOR_OPEN, 1, 0.5);
                this.kit.later(p, 26, () -> this.kit.play(p, door, Sound.BLOCK_WOODEN_DOOR_CLOSE, 1, 0.6));
            }
            case CREAK -> {
                if (rnd.nextBoolean() || !this.kit.voices.play(p, Atmosphere.around(p, rnd, 4), "garganta", -23)) {
                    this.kit.play(p, Atmosphere.around(p, rnd, 5), Sound.ENTITY_CREAKING_SWAY, 1, 0.6);
                }
            }
            case LAUGH -> {
                if (!this.kit.voices.play(p, Atmosphere.around(p, rnd, 7), Atmosphere.MUSIC_BOX, -25)) {
                    this.kit.play(p, Atmosphere.around(p, rnd, 8), Sound.ENTITY_WITCH_AMBIENT, 0.6, 0.55);
                }
            }
            case BRANCH -> {
                Location at = Atmosphere.around(p, rnd, 5);
                this.kit.play(p, at, Sound.BLOCK_WOOD_BREAK, 1, 0.7);
                this.kit.play(p, at, Sound.ENTITY_CREAKING_TWITCH, 1, 0.9);
            }
            case WINGS -> this.kit.play(p, Atmosphere.around(p, rnd, 4).add(0, 3, 0), Sound.ENTITY_BAT_TAKEOFF, 0.7, 0.7);
            case HOWL -> this.kit.play(p, Atmosphere.around(p, rnd, 6), Sound.ENTITY_FOX_SCREECH, 1, 0.5);
            case FAKE_PAGE -> this.fakePage(p);
        }
    }

    public void footsteps(Player p, Random rnd) {
        this.kit.steps(p, 6, 2, 4, 10);
    }

    /** Al oído: con el paquete se entiende lo que dice, y no lo repite hasta haberlo dicho todo. */
    public void whisper(Player p, Random rnd) {
        Haunted h = this.haunted.get(p.getUniqueId());
        if (h != null && this.kit.voices.talks(p)
                && h.whispers.next(w -> true).filter(w -> this.kit.voices.say(p, ScareKit.behind(p, 0.9), w, -19) > 0).isPresent()) {
            return;
        }
        Location at = ScareKit.behind(p, 1.5);
        switch (rnd.nextInt(3)) {
            case 0 -> this.kit.play(p, at, Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 0.5, 0.6);
            case 1 -> this.kit.play(p, at, Sound.ENTITY_EVOKER_PREPARE_WOLOLO, 0.35, 0.5);
            default -> this.kit.play(p, at, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, 0.25, 0.5);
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
        this.held.remove(id);
        Haunted h = this.haunted.remove(id);
        if (h != null) {
            this.takeAway(h, Bukkit.getPlayer(id));
            h.body.remove();
        }
    }

    public void clear() {
        List.copyOf(this.haunted.keySet()).forEach(this::forget);
        this.kit.clear();
    }

    /** «lejos 4/3, espalda 2/2»: cuántos han salido y cuántos se han visto. */
    public String summary() {
        return this.count.isEmpty() ? "ninguno" : this.count.entrySet().stream()
                .map(e -> e.getKey() + " " + e.getValue()[0] + "/" + e.getValue()[1]).collect(Collectors.joining(", "));
    }
}
