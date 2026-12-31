package dev.two.slender.game;

import dev.two.slender.logic.LightDiff;
import dev.two.slender.logic.Prints;
import dev.two.slender.logic.Stage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

/** «Las huellas van hacia el agua» (1.22): manchas en el suelo, una detrás de otra, hacia él, y no hay nadie. */
final class PrintsAct implements OwnAct {
    private static final Stage.Zone FIRST = new Stage.Zone(8, 15, 0, 42);
    /** Los pasos que hay que darle de margen para que las vea venir, y los que ya son demasiados. */
    private static final int LEAST = 7;
    private static final int MOST = 30;
    /** Lo que tiene que moverse para volver a buscar el camino, y a cuánto ya no cabe él entre los dos. */
    private static final double MOVED = 1.5;
    private static final double ROOM = 1.8;
    /** Subido a una mesa, tan cerca, la cara se le saldría de la pantalla. */
    private static final double STEP = 0.6;
    private static final int BLACK = 20;
    private static BlockData stain;

    private final ScareKit kit;
    private final Player p;
    private final SlenderBody body;
    private final Random rnd;
    private final Set<Long> painted = new HashSet<>();
    private final List<Location> marks = new ArrayList<>();
    private double[] last;
    private double[] first;
    private Prints mind;
    private Prints.Toward way;
    private Location asked;
    private Reveal reveal;

    private PrintsAct(ScareKit kit, Player p, SlenderBody body, double[] first, Random rnd) {
        this.kit = kit;
        this.p = p;
        this.body = body;
        this.first = first;
        this.rnd = rnd;
    }

    static Optional<OwnAct> open(ScareKit kit, Player p, SlenderBody body, List<double[]> cells, Random rnd) {
        Location at = p.getLocation();
        Location eye = p.getEyeLocation();
        Prints.Toward way = Prints.toward(cells, at.getX(), at.getY(), at.getZ());
        return Stage.pick(cells, eye.getX(), at.getY(), eye.getZ(), eye.getYaw(), FIRST, rnd).stream()
                .filter(c -> way.steps(c) >= LEAST && way.steps(c) <= MOST && bare(kit, at(p, c))
                        && kit.sight.lineOfSight(eye, at(p, c).add(0, 0.15, 0)))
                .findFirst().map(c -> new PrintsAct(kit, p, body, c, rnd));
    }

    private static Location at(Player p, double[] c) {
        return new Location(p.getWorld(), c[0], c[1], c[2]);
    }

    /** Suelo liso y sin nada encima: una mancha no flota sobre medio escalón. */
    private static boolean bare(ScareKit kit, Location at) {
        Block b = at.getBlock();
        return at.getY() - Math.floor(at.getY()) < 0.01 && b.getType().isAir() && b.getRelative(0, -1, 0).getType().isOccluding()
                && !kit.reserved().contains(LightDiff.pack(b.getX(), b.getY(), b.getZ()));
    }

    @Override
    public boolean step(long tick) {
        if (this.reveal != null) {
            return this.reveal.step(tick);
        }
        if (this.mind == null) {
            this.mind = new Prints(tick);
        }
        Location here = at(this.p, this.last == null ? this.first : this.last);
        switch (this.mind.step(tick, this.last != null && this.seen(here), here.distance(this.p.getLocation()))) {
            case STEP -> this.advance();
            case STOP -> {
                // está ahí mismo: respira, y se va la luz
                this.kit.flashlights.disable(this.p.getUniqueId(), tick + BLACK);
                this.kit.play(this.p, this.p.getLocation(), Sound.BLOCK_REDSTONE_TORCH_BURNOUT, 1, 0.6);
                if (!this.kit.voices.play(this.p, here.clone().add(0, 1.8, 0), "respira", -20)) {
                    this.kit.play(this.p, here.clone().add(0, 1.8, 0), Sound.ENTITY_PLAYER_BREATH, 1, 0.5);
                }
            }
            case REVEAL -> {
                return this.show(here, tick);
            }
            case LEAVE -> {
                return false;
            }
            case WAIT -> {
            }
        }
        return true;
    }

    /** ¿Ve alguna de las últimas? */
    private boolean seen(Location here) {
        Location before = this.marks.size() < 3 ? here : this.marks.get(this.marks.size() - 3);
        return this.kit.sight.looksAt(this.p, 40, 24, here.clone().add(0, 0.15, 0), before.clone().add(0, 0.15, 0));
    }

    private void advance() {
        if (this.last == null) {
            this.last = this.first;
        } else {
            Location at = this.p.getLocation();
            if (this.way == null || this.asked.distance(at) > MOVED) {
                this.asked = at;
                this.way = Prints.toward(this.kit.floor.apply(at), at.getX(), at.getY(), at.getZ());
            }
            Optional<double[]> next = this.way.next(this.last);
            if (next.isEmpty()) {
                // se ha subido a algún sitio: que espere, y otra vez a buscar
                this.way = null;
                return;
            }
            this.last = next.get();
        }
        Location at = at(this.p, this.last);
        if (bare(this.kit, at)) {
            if (stain == null) {
                stain = Bukkit.createBlockData("minecraft:redstone_wire[east=none,north=none,south=none,west=none,power=1]");
            }
            Set<Long> cell = Set.of(LightDiff.pack(at.getBlockX(), at.getBlockY(), at.getBlockZ()));
            this.kit.paint(cell);
            this.painted.addAll(cell);
            this.p.sendBlockChange(at, stain);
            this.marks.add(at);
        }
        ScareKit.step(this.p, at, 0.65F);
        this.kit.play(this.p, at, Sound.BLOCK_HONEY_BLOCK_STEP, 0.8, 0.6);
    }

    /** Donde acaban las huellas, si lo está mirando y cabe; si no, delante. */
    private boolean show(Location here, long tick) {
        double[] c = {here.getX(), here.getY(), here.getZ()};
        boolean there = here.distance(this.p.getLocation()) >= ROOM && Math.abs(here.getY() - this.p.getLocation().getY()) <= STEP
                && ScareKit.fits(here.getWorld(), c) && this.kit.visible(this.p.getEyeLocation(), c)
                && this.kit.sight.looksAt(this.p, 40, 24, here.clone().add(0, 1.5, 0), here.clone().add(0, 0.2, 0));
        Location at = there ? here : this.kit.ahead(this.p, this.rnd).orElse(null);
        if (at == null) {
            this.kit.breath(this.p);
            return false;
        }
        this.reveal = new Reveal(this.kit, this.p, this.body, at, ScareKit.Sting.CURSE, tick);
        return true;
    }

    @Override
    public boolean noticed() {
        return this.mind != null && this.mind.noticed();
    }

    @Override
    public void stop() {
        this.marks.forEach(at -> this.p.sendBlockChange(at, at.getBlock().getBlockData()));
        this.kit.unpaint(this.painted);
        if (this.reveal != null) {
            this.reveal.stop();
        }
    }
}
