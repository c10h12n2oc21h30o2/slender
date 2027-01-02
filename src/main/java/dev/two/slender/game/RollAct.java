package dev.two.slender.game;

import dev.two.slender.config.Msg;
import dev.two.slender.logic.RollCall;
import dev.two.slender.map.BlockPos;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** «Alguien pasa lista»: los nombres de los que juegan, en el chat, uno a uno. Al suyo contesta otro. El último es Xosé, y llaman a la puerta. */
final class RollAct implements OwnAct {
    private static final double AWAY = 6;
    /** Del último nombre a los golpes, cada cuánto va uno y lo que se espera después (ticks). */
    private static final int SILENCE = 40;
    private static final int GAP = 10;
    private static final int AFTER = 60;

    private final ScareKit kit;
    private final Msg msg;
    private final MapDoors doors;
    private final Player p;
    private final SlenderBody body;
    private final BlockPos door;
    private final Random rnd;
    private final Location where;
    private final List<RollCall.Line> lines;
    private int said;
    private long start = -1;
    private long knocks = -1;
    private OwnAct knock;

    private RollAct(ScareKit kit, Msg msg, MapDoors doors, Player p, SlenderBody body, BlockPos door, List<String> names, Random rnd) {
        this.kit = kit;
        this.msg = msg;
        this.doors = doors;
        this.p = p;
        this.body = body;
        this.door = door;
        this.rnd = rnd;
        this.where = Atmosphere.around(p, rnd, AWAY);
        this.lines = RollCall.lines(p.getName(), names, rnd);
    }

    /** Hace falta una puerta cerca, para el final. */
    static Optional<OwnAct> open(ScareKit kit, Msg msg, MapDoors doors, Player p, SlenderBody body, List<String> names, Random rnd) {
        return doors.around(p, 2, 14).stream().findFirst().map(d -> new RollAct(kit, msg, doors, p, body, d, names, rnd));
    }

    @Override
    public boolean step(long tick) {
        if (this.knock != null) {
            return this.knock.step(tick);
        }
        if (this.start < 0) {
            this.start = tick;
        }
        if (this.said < this.lines.size()) {
            RollCall.Line next = this.lines.get(this.said);
            if (tick - this.start >= next.at()) {
                this.said++;
                this.say(next, tick);
            }
            return true;
        }
        long t = tick - this.start - this.lines.getLast().at() - SILENCE;
        if (t < 0) {
            return true;
        }
        return this.knocks(tick, t);
    }

    private void say(RollCall.Line line, long tick) {
        switch (line.kind()) {
            case NAME -> {
                this.p.sendMessage(this.msg.get("lista-nombre", "nombre", line.name()));
                this.kit.play(this.p, this.where, Sound.ITEM_BOOK_PAGE_TURN, 0.8, 0.6);
            }
            case ANSWER -> {
                this.p.sendMessage(this.msg.get("lista-presente"));
                if (this.kit.voices.say(this.p, ScareKit.behind(this.p, 0.8), "susurro.5", -17) == 0) {
                    this.kit.play(this.p, ScareKit.behind(this.p, 0.8), Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 0.6, 0.6);
                }
                this.kit.jolt(this.p, tick);
            }
            case LAST -> {
                this.p.sendMessage(this.msg.get("lista-ultimo"));
                this.kit.play(this.p, this.where, Sound.ITEM_BOOK_PUT, 1, 0.5);
                this.kit.flashlights.flicker(this.p.getUniqueId(), 12);
            }
        }
    }

    /** Si tiene una a la vista, la que se abre sola; si no, tres golpes en la que le quede más cerca. */
    private boolean knocks(long tick, long t) {
        if (this.knocks < 0) {
            this.knock = KnockAct.open(this.kit, this.doors, this.p, this.body, this.rnd).orElse(null);
            if (this.knock != null) {
                return true;
            }
            this.knocks = tick;
        }
        long since = tick - this.knocks;
        if (since % GAP == 0 && since / GAP < 3) {
            Location front = this.doors.front(this.doors.around(this.p, 0, 20).stream().findFirst().orElse(this.door), this.p.getLocation());
            this.kit.play(this.p, Atmosphere.towards(this.p, front.add(0, 1.2, 0), 7), Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 0.5, 0.6);
        }
        return since < AFTER;
    }

    @Override
    public boolean noticed() {
        return this.lines.subList(0, this.said).stream().anyMatch(l -> l.kind() == RollCall.Kind.ANSWER);
    }

    @Override
    public void stop() {
        if (this.knock != null) {
            this.knock.stop();
        }
    }
}
