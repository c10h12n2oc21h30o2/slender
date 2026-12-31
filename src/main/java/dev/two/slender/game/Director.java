package dev.two.slender.game;

import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.DirectorMath;
import dev.two.slender.logic.IsolationTracker;
import dev.two.slender.logic.SoloRules;
import dev.two.slender.logic.TargetSelector;
import dev.two.slender.logic.Vec3;
import dev.two.slender.logic.WayOut;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.SpotRules;
import dev.two.slender.map.Zone;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Lo que hace Slender cuando no lo lleva nadie: a por quién va, cuándo salta a otro sitio y por dónde se acerca mientras no
 * lo miran. Desde la 1.22 dobla las esquinas.
 */
public final class Director {
    /** Cada cuántos ticks se mueve (lo llama Game) y lo que tarda en volver a pensar tras saltar. */
    private static final int STEP_TICKS = 10;
    /** Lo más largo que puede ser el camino hasta el objetivo (bloques). */
    private static final double FARTHEST_WALK = 80;
    /** Al buscar sitio entre los andables: lo que puede sobrar o faltar de la distancia que toca, y cuántos se prueban. */
    private static final double SLACK = 4;
    private static final int TRIES = 16;
    /** A espaldas de quien persigue: grados desde donde mira. */
    private static final double BEHIND = 100;

    /** Lo que se nota cuando anda por el mapa (1.22). */
    interface Passing {
        void moved(Location from, Location to);
    }

    private final SlenderConfig cfg;
    private final Voices voices;
    private final SightService sight;
    private final SlenderBody body;
    private final ArenaMap map;
    private final BiConsumer<Player, String> killer;
    /** Más suave cuantos menos queden. */
    private final Supplier<SoloRules> rules;
    /** Por dónde se anda; null mientras se calcula. */
    private final Supplier<WayOut> ways;
    private final Passing passing;
    private final IsolationTracker isolation;
    private WayOut known;
    private WayOut.Hunt hunt;
    private UUID target;
    private long targetSince;
    private long nextTeleport;
    /** LA NOCHE ENTERA: a quién ir y a qué distancia en el próximo teletransporte, adónde ir, o parado. */
    private UUID lureTarget;
    private double lureFactor = 1.0;
    private Location lureLoc;
    private double lureMin = 6;
    private double lureMax = 10;
    private boolean suspended;
    /** ¿Quieto porque lo miran? Y desde cuándo puede volver a crujir. */
    private boolean frozen;
    private long creakAt;
    /** Lumos Máxima: hasta este tick Slender no aparece ni se mueve. */
    private long banishedUntil = Long.MIN_VALUE;

    Director(SlenderConfig cfg, Voices voices, SightService sight, SlenderBody body, ArenaMap map, BiConsumer<Player, String> killer,
            Supplier<SoloRules> rules, Supplier<WayOut> ways, Passing passing) {
        this.cfg = cfg;
        this.voices = voices;
        this.sight = sight;
        this.body = body;
        this.map = map;
        this.killer = killer;
        this.rules = rules;
        this.ways = ways;
        this.passing = passing;
        this.isolation = new IsolationTracker(cfg.isolationMinPlayersExclusive, cfg.isolationRadius, cfg.isolationSeconds);
    }

    public UUID target() {
        return this.target;
    }

    public IsolationTracker isolation() {
        return this.isolation;
    }

    /** El próximo teletransporte va a por ese jugador, a distanceFactor de la distancia normal (mínimo 7). */
    public void lurePlayer(UUID id, double distanceFactor) {
        this.lureTarget = id;
        this.lureFactor = distanceFactor;
    }

    /** El próximo teletransporte coloca a Slender a 6–10 bloques de loc (si no lo ven). */
    public void lureTo(Location loc) {
        this.lureTo(loc, 6, 10);
    }

    /** Igual, a [min, max] bloques de loc (cazar cabezas: justo al lado). */
    public void lureTo(Location loc, double min, double max) {
        this.lureLoc = loc;
        this.lureMin = min;
        this.lureMax = max;
    }

    /** Quita el cuerpo y no lo vuelve a poner hasta untilTick (Lumos Máxima, o la ventaja al huir con pocos). */
    public void banish(long untilTick) {
        this.banishedUntil = Math.max(this.banishedUntil, untilTick);
        if (this.body.alive()) {
            this.body.remove();
        }
    }

    public boolean banished(long tick) {
        return tick < this.banishedUntil;
    }

    public void suspend(boolean on) {
        this.suspended = on;
    }

    public boolean suspended() {
        return this.suspended;
    }

    public boolean observed(List<Player> players) {
        return this.body.alive() && this.sight.observedByAny(players, this.body.center(), this.body.head());
    }

    private double distance(double aggression) {
        return Math.max(7.0, DirectorMath.teleportDistance(aggression) * this.lureFactor);
    }

    private void lureUsed() {
        this.lureTarget = null;
        this.lureFactor = 1.0;
    }

    /** Coloca a Slender cerca de lureLoc, en suelo válido y sin que lo vean. */
    private boolean placeNearLure(Player face, List<Player> players, Random rnd) {
        Location loc = this.lureLoc;
        this.lureLoc = null;
        if (loc == null) {
            return false;
        }
        for (int i = 0; i < 12; i++) {
            double angle = rnd.nextDouble() * Math.PI * 2;
            double d = this.lureMin + rnd.nextDouble() * (this.lureMax - this.lureMin);
            Location ground = SlenderBody.ground(loc.clone().add(Math.cos(angle) * d, 0, Math.sin(angle) * d), 4, 6);
            if (ground == null || !this.allows(ground)
                    || this.sight.observedByAny(players, ground.clone().add(0, 1.4, 0), ground.clone().add(0, 2.3, 0))) {
                continue;
            }
            if (!this.body.alive()) {
                this.body.spawn(ground, true);
            }
            this.body.moveTo(ground, face.getLocation());
            return true;
        }
        return false;
    }

    /**
     * Cada {@value #STEP_TICKS} ticks.
     *
     * @param dormant aún no aparece (el primer minuto, mientras no cojan ninguna página)
     */
    void tick(List<Player> players, Function<UUID, SurvivorState> states, Predicate<UUID> lit, double aggression, boolean dormant,
            long tick, Random rnd) {
        Map<UUID, Vec3> places = new LinkedHashMap<>();
        players.forEach(p -> places.put(p.getUniqueId(), SightService.vec(p.getLocation())));
        this.isolation.update(places, STEP_TICKS / 20.0);
        if (this.suspended || this.banished(tick) || players.isEmpty() || dormant) {
            return;
        }
        Player prey = this.pickTarget(players, states, lit, tick, rnd);
        if (prey == null) {
            return;
        }
        long pause = Math.round(DirectorMath.teleportIntervalSeconds(aggression) * 20);
        if (!this.body.alive()) {
            if (this.placeNearLure(prey, players, rnd) || this.appear(prey, players, aggression, rnd)) {
                this.nextTeleport = tick + pause;
            }
            return;
        }
        boolean observed = this.observed(players);
        this.creak(players, observed, tick);
        if (!observed && tick >= this.nextTeleport) {
            if (!this.placeNearLure(prey, players, rnd)) {
                this.teleport(prey, players, aggression, rnd);
            }
            this.nextTeleport = tick + pause;
        } else if (!observed) {
            this.approach(prey, DirectorMath.creepSpeedPerTick(aggression) * STEP_TICKS);
        }
        this.body.moveTo(this.body.location(), prey.getLocation());
        if (this.reaches(prey)) {
            this.killer.accept(prey, "caught");
        }
    }

    /** ¿Lo tiene a mano, sin pared por medio? Bajo un techo bajo tiene la cabeza dentro: entonces cuenta el pecho (1.22). */
    public boolean reaches(Player prey) {
        Location at = this.body.location();
        return at.distance(prey.getLocation()) < this.cfg.catchDistance && (this.sight.lineOfSight(this.body.head(), prey.getEyeLocation())
                || this.sight.lineOfSight(at.add(0, 1.2, 0), prey.getEyeLocation()));
    }

    /** Cruje al quedarse quieto porque lo miran y al echar a andar otra vez: se sabe que sigue ahí sin verlo (1.17). */
    private void creak(List<Player> players, boolean seen, long tick) {
        if (seen == this.frozen || tick < this.creakAt) {
            return;
        }
        this.frozen = seen;
        this.creakAt = tick + 60;
        Location head = this.body.head();
        for (Player p : players) {
            if (p.getWorld() == head.getWorld() && p.getLocation().distance(head) < 24) {
                p.playSound(Atmosphere.towards(p, head, 5), seen ? Sound.ENTITY_CREAKING_ACTIVATE : Sound.ENTITY_CREAKING_TWITCH,
                        SoundCategory.HOSTILE, 1F, 0.6F);
            }
        }
    }

    private Player pickTarget(List<Player> players, Function<UUID, SurvivorState> states, Predicate<UUID> lit, long tick, Random rnd) {
        Optional<Player> lured = find(players, this.lureTarget);
        if (lured.isPresent()) {
            this.target = this.lureTarget;
            this.targetSince = tick;
            return lured.get();
        }
        Optional<UUID> alone = this.isolation.priorityTarget();
        if (TargetSelector.shouldRetarget(this.target, find(players, this.target).isPresent(), (tick - this.targetSince) / 20.0, alone)) {
            List<TargetSelector.Candidate> candidates = new ArrayList<>();
            for (Player p : players) {
                UUID id = p.getUniqueId();
                SurvivorState state = states.apply(id);
                candidates.add(new TargetSelector.Candidate(id, state == null ? 0 : state.pages, lit.test(id), this.isolation.isIsolated(id)));
            }
            this.target = alone.or(() -> TargetSelector.pick(candidates, rnd)).orElse(null);
            this.targetSince = tick;
        }
        return find(players, this.target).orElse(null);
    }

    private static Optional<Player> find(List<Player> players, UUID id) {
        return players.stream().filter(p -> p.getUniqueId().equals(id)).findFirst();
    }

    private DirectorMath.Bounds bounds() {
        Zone roam = this.map.roamArea();
        return new DirectorMath.Bounds(roam.min().x(), roam.min().z(), roam.max().x(), roam.max().z());
    }

    private boolean allows(Location at) {
        return SpotRules.allows(this.map.id(), at.getBlockX(), at.getBlockY(), at.getBlockZ());
    }

    /** Un sitio a esa distancia, a su espalda y sin que nadie lo vea llegar; mejor a su misma altura. */
    private Location hiddenSpot(Player prey, List<Player> players, double distance, Random rnd) {
        Location at = prey.getLocation();
        Vec3 view = SightService.dir(prey.getEyeLocation());
        Location otherLevel = null;
        for (Vec3 c : DirectorMath.teleportCandidates(SightService.vec(at), view, distance, 24, BEHIND, rnd, this.bounds())) {
            // fuera del suelo al que llegan los jugadores (tras un derrumbe, dentro de roca) no sirve de nada
            Location ground = SlenderBody.ground(new Location(prey.getWorld(), c.x(), c.y(), c.z()), 6, 8);
            if (ground == null || !this.allows(ground)) {
                continue;
            }
            int rank = DirectorMath.levelRank(at.getBlockY(), ground.getBlockY());
            if (rank < 0 || rank == 1 && otherLevel != null || this.seenAt(players, ground)) {
                continue;
            }
            if (rank == 0) {
                return ground;
            }
            otherLevel = ground;
        }
        return otherLevel != null ? otherLevel : this.walkableSpot(prey, players, distance, view, rnd);
    }

    /** Entre pasillos casi nada cae justo a esa distancia: entonces, uno de los sitios por los que se anda (1.22). */
    private Location walkableSpot(Player prey, List<Player> players, double distance, Vec3 view, Random rnd) {
        WayOut way = this.ways.get();
        if (way == null) {
            return null;
        }
        Location at = prey.getLocation();
        List<double[]> ring = DirectorMath.ring(way.around(at.getX(), at.getY(), at.getZ(), distance + SLACK), SightService.vec(at), view,
                distance - SLACK, BEHIND, this.bounds(), rnd);
        for (double[] c : ring.subList(0, Math.min(TRIES, ring.size()))) {
            Location spot = new Location(prey.getWorld(), c[0], c[1], c[2]);
            if (this.allows(spot) && !this.seenAt(players, spot)) {
                return spot;
            }
        }
        return null;
    }

    private boolean seenAt(List<Player> players, Location feet) {
        double height = this.body.alive() ? this.body.height() : 2.6;
        return this.sight.observedByAny(players, feet.clone().add(0, height * 0.55, 0), feet.clone().add(0, height * 0.9, 0));
    }

    private boolean appear(Player prey, List<Player> players, double aggression, Random rnd) {
        Location spot = this.hiddenSpot(prey, players, this.distance(aggression), rnd);
        if (spot == null) {
            spot = this.hiddenSpot(prey, players, 30.0, rnd);
        }
        if (spot == null) {
            return false;
        }
        this.body.spawn(spot, true);
        this.body.moveTo(spot, prey.getLocation());
        this.lureUsed();
        return true;
    }

    private void teleport(Player prey, List<Player> players, double aggression, Random rnd) {
        if (rnd.nextDouble() < DirectorMath.frontAppearChance(aggression, this.rules.get()) && this.inFront(prey, rnd)) {
            return;
        }
        Location spot = this.hiddenSpot(prey, players, this.distance(aggression), rnd);
        if (spot != null) {
            this.body.moveTo(spot, prey.getLocation());
            this.lureUsed();
        }
    }

    /** De golpe, a cuatro o seis bloques de su cara. */
    private boolean inFront(Player prey, Random rnd) {
        Location at = prey.getLocation();
        Vec3 ahead = DirectorMath.frontPosition(SightService.vec(at), SightService.dir(prey.getEyeLocation()), 4.0 + rnd.nextDouble() * 2.0);
        Location spot = SlenderBody.ground(new Location(prey.getWorld(), ahead.x(), ahead.y(), ahead.z()), 3, 4);
        if (spot == null || DirectorMath.levelRank(at.getBlockY(), spot.getBlockY()) != 0 || !this.map.inBounds(spot.getX(), spot.getZ())
                || !this.sight.lineOfSight(prey.getEyeLocation(), spot.clone().add(0, 1.5, 0))) {
            return false;
        }
        this.body.moveTo(spot, at);
        this.voices.hush(prey);
        if (!this.voices.with(prey, SoundCategory.HOSTILE, "golpe.1", Voices.FULL)) {
            prey.playSound(at, Sound.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 1F, 0.6F);
            prey.playSound(at, Sound.BLOCK_END_PORTAL_SPAWN, SoundCategory.HOSTILE, 0.5F, 1.3F);
        }
        return true;
    }

    /** Se acerca esos bloques: por el camino, doblando las esquinas (1.22), y si no lo hay, en línea recta hasta donde pueda. */
    public void approach(Player prey, double blocks) {
        Location from = this.body.location();
        Location to = this.alongTheWay(from, prey.getLocation(), blocks).orElseGet(() -> this.straight(from, prey.getLocation(), blocks));
        if (to != null) {
            this.passing.moved(from, to);
            this.body.moveTo(to, prey.getLocation());
        }
    }

    private Optional<Location> alongTheWay(Location from, Location goal, double blocks) {
        WayOut way = this.cfg.roundCorners ? this.ways.get() : null;
        if (way == null) {
            return Optional.empty();
        }
        if (way != this.known) {
            this.known = way;
            this.hunt = way.hunt();
        }
        return this.hunt.step(from.getX(), from.getY(), from.getZ(), goal.getX(), goal.getY(), goal.getZ(), blocks, FARTHEST_WALK)
                .map(s -> new Location(from.getWorld(), s.x(), s.y(), s.z()));
    }

    private Location straight(Location from, Location goal, double blocks) {
        World world = from.getWorld();
        Location last = null;
        Location at = from;
        for (Vec3 v : DirectorMath.subSteps(SightService.vec(from), SightService.vec(goal), blocks, 0.5)) {
            Location ground = SlenderBody.ground(new Location(world, v.x(), at.getY(), v.z()), 1, 2);
            if (ground == null) {
                break;
            }
            Location step = new Location(world, v.x(), ground.getY(), v.z());
            if (!this.sight.lineOfSight(at.clone().add(0, 1, 0), step.clone().add(0, 1, 0))) {
                break;
            }
            at = step;
            last = step;
        }
        return last;
    }

    public void clear() {
        this.body.remove();
        this.target = null;
    }
}
