package dev.two.slender.game;

import dev.two.slender.logic.FigureShape;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Él, de golpe, donde había otra cosa (1.19): se le echa encima, un corte de señal y ya no está. */
final class Reveal {
    /** Lo que se queda, y lo que tarda en abrirse (ticks). */
    private static final int STAY = 16;
    private static final int UNFOLD = 8;

    private final ScareKit kit;
    private final Player p;
    private final SlenderBody body;
    private final long start;
    private final Location lamp;

    Reveal(ScareKit kit, Player p, SlenderBody body, Location at, ScareKit.Sting sting, long tick) {
        this.kit = kit;
        this.p = p;
        this.body = body;
        this.start = tick;
        body.moveTo(at, p.getLocation());
        body.pose(new FigureShape.Pose(0.5, ThreadLocalRandom.current().nextDouble(6), 24, 0, 0), 0);
        this.lamp = kit.light(p, at.clone().add(0, 2.3, 0), 12);
        kit.sting(p, Atmosphere.towards(p, body.head(), 2), sting);
        kit.jolt(p, tick);
    }

    /** Cada 2 ticks; false cuando ya no está. */
    boolean step(long tick) {
        if (tick - this.start == 2) {
            this.body.pose(new FigureShape.Pose(1.1, ThreadLocalRandom.current().nextDouble(6), -24, 0.5, 0), UNFOLD);
        }
        if (tick - this.start < STAY) {
            return true;
        }
        this.kit.blink(this.p, tick);
        return false;
    }

    void stop() {
        this.kit.dark(this.p, this.lamp);
    }
}
