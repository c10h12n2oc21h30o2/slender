package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.logic.LampChain;
import dev.two.slender.logic.Mood;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Los sustos propios de cada mapa (1.19), sacados de lo que se lee en él; tres desde 1.22. El ritmo y las reglas son los de los demás. */
final class OwnScares {
    /** La silla del director, en la mesa de profesores del Comedor: los pies de quien se sienta en ella. */
    private static final double[] SEAT = {1052.5, 121.7, 5959.5, 45};

    private final ScareKit kit;
    private final Msg msg;
    private final Mood mood;
    private final MapLamps lamps;
    private final MapDoors doors;
    /** Cómo se llaman los que juegan. */
    private final Supplier<List<String>> names;

    OwnScares(ScareKit kit, Msg msg, Mood mood, MapLamps lamps, MapDoors doors, Supplier<List<String>> names) {
        this.kit = kit;
        this.msg = msg;
        this.mood = mood;
        this.lamps = lamps;
        this.doors = doors;
        this.names = names;
    }

    /** Uno listo para empezar. */
    record Found(Mood.Act which, OwnAct act) {
    }

    /** Los de este mapa. */
    List<Mood.Act> all() {
        return this.mood.acts;
    }

    /** El primero de esos que quepa donde está ahora. No empieza hasta el primer paso. */
    Optional<Found> open(Player p, SlenderBody body, List<double[]> cells, List<Mood.Act> left, Random rnd) {
        for (Mood.Act which : left) {
            Optional<OwnAct> act = this.open(which, p, body, cells, rnd);
            if (act.isPresent()) {
                return Optional.of(new Found(which, act.get()));
            }
        }
        return Optional.empty();
    }

    Optional<OwnAct> open(Mood.Act which, Player p, SlenderBody body, List<double[]> cells, Random rnd) {
        return switch (which) {
            case ECHO -> Optional.of(new EchoAct(this.kit, p));
            case GRAMOPHONE -> Optional.of(new GramophoneAct(this.kit, this.msg, this.doors, p, rnd));
            case FALL -> FallAct.open(this.kit, p, cells, rnd);
            case PUPIL -> ImpostorAct.open(this.kit, p, body, cells, ImpostorAct.Guise.PUPIL, rnd);
            case FILCH -> ImpostorAct.open(this.kit, p, body, cells, ImpostorAct.Guise.FILCH, rnd);
            case ARMOR -> StalkerAct.open(this.kit, p, body, cells, new Prop.Armor(this.kit, p), rnd);
            case SCARECROW -> StalkerAct.open(this.kit, p, body, cells, new Prop.Blocks(this.kit, p, Prop.Blocks.Shape.SCARECROW), rnd);
            case TREE -> StalkerAct.open(this.kit, p, body, cells, new Prop.Blocks(this.kit, p, Prop.Blocks.Shape.TREE), rnd);
            case LIGHTS -> this.lights(p, body, null, rnd);
            case TABLE -> this.lights(p, body, new Location(p.getWorld(), SEAT[0], SEAT[1], SEAT[2], (float) SEAT[3], 0), rnd);
            case PRINTS -> PrintsAct.open(this.kit, p, body, cells, rnd);
            case KNOCK -> KnockAct.open(this.kit, this.doors, p, body, rnd);
            case CIRCLE -> ScareScheduler.indoors(p) ? Optional.empty()
                    : Optional.of(new CircleAct(this.kit, p, body, this.mood == Mood.MAIZAL ? Material.HAY_BLOCK : Material.SPRUCE_LEAVES, rnd));
            case BATS -> BatsAct.open(this.kit, p, body, cells, rnd);
            case CLASS -> CrowdAct.open(this.kit, p, body, cells, CrowdAct.Cast.CLASS, rnd);
            case PATIENTS -> CrowdAct.open(this.kit, p, body, cells, CrowdAct.Cast.PATIENTS, rnd);
            case ARMORS -> CrowdAct.open(this.kit, p, body, cells, CrowdAct.Cast.ARMORS, rnd);
            case SCARECROWS -> CrowdAct.open(this.kit, p, body, cells, CrowdAct.Cast.SCARECROWS, rnd);
            case ROLL -> RollAct.open(this.kit, this.msg, this.doors, p, body, this.names.get(), rnd);
            case GLASS -> GlassAct.open(this.kit, p);
        };
    }

    /** Si el mapa no tiene luces que apagar, el eco; si las tiene, pero ahora no las ve, otra vez será. */
    private Optional<OwnAct> lights(Player p, SlenderBody body, Location seat, Random rnd) {
        return this.lamps.lit().size() < LampChain.LEAST ? Optional.of(new EchoAct(this.kit, p))
                : LightsAct.open(this.kit, this.lamps, p, body, seat, rnd);
    }
}
