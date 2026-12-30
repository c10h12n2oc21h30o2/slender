package dev.two.slender.game;

import dev.two.slender.logic.Echo;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Mazmorras: «el eco devuelve pasos que no son míos» (1.19). También donde no hay luces que apagar. */
final class EchoAct implements OwnAct {
    private final ScareKit kit;
    private final Player p;
    private final Echo echo = new Echo();
    private Location last;

    EchoAct(ScareKit kit, Player p) {
        this.kit = kit;
        this.p = p;
    }

    @Override
    public boolean step(long tick) {
        Location at = this.p.getLocation();
        boolean loud = this.p.isOnGround() && !this.p.isSneaking() && !this.p.isInWater();
        double walked = !loud || this.last == null || this.last.getWorld() != at.getWorld() ? 0
                : Math.min(1.5, Math.hypot(at.getX() - this.last.getX(), at.getZ() - this.last.getZ()));
        this.last = at;
        Echo.Event now = this.echo.step(tick, walked);
        if (now.kind() == Echo.Kind.STEP) {
            this.kit.tread(this.p, now.back());
        } else if (now.kind() == Echo.Kind.BREATH) {
            if (this.kit.voices.say(this.p, ScareKit.behind(this.p, 1), "voz.echo", -17) == 0) {
                this.kit.breath(this.p);
            }
            this.kit.flashlights.flicker(this.p.getUniqueId(), 14);
            this.kit.jolt(this.p, tick);
        }
        return now.kind() != Echo.Kind.END;
    }

    @Override
    public boolean noticed() {
        return this.echo.noticed();
    }

    @Override
    public void stop() {
    }
}
