package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.logic.LampChain;
import dev.two.slender.logic.Mood;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** El susto propio de cada mapa (1.19), sacado de lo que se lee en él. El ritmo y las reglas son los de los demás. */
final class OwnScares {
    /** La silla del director, en la mesa de profesores del Comedor: los pies de quien se sienta en ella. */
    private static final double[] SEAT = {1052.5, 121.7, 5959.5, 45};

    private final ScareKit kit;
    private final Msg msg;
    private final Mood mood;
    private final MapLamps lamps;
    private final MapDoors doors;

    OwnScares(ScareKit kit, Msg msg, Mood mood, MapLamps lamps, MapDoors doors) {
        this.kit = kit;
        this.msg = msg;
        this.mood = mood;
        this.lamps = lamps;
        this.doors = doors;
    }

    /** El de este mapa, si cabe donde está ahora. No empieza hasta el primer paso. */
    Optional<OwnAct> open(Player p, SlenderBody body, List<double[]> cells, Random rnd) {
        return switch (this.mood.act) {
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
        };
    }

    /** Si el mapa no tiene luces que apagar, el eco; si las tiene, pero ahora no las ve, otra vez será. */
    private Optional<OwnAct> lights(Player p, SlenderBody body, Location seat, Random rnd) {
        return this.lamps.lit().size() < LampChain.LEAST ? Optional.of(new EchoAct(this.kit, p))
                : LightsAct.open(this.kit, this.lamps, p, body, seat, rnd);
    }
}
