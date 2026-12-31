package dev.two.slender.game;

import dev.two.slender.logic.HeadRace;
import dev.two.slender.logic.Loudness;
import dev.two.slender.logic.WakeSpots;
import dev.two.slender.logic.WayOut;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * La cabeza de quien se la han quitado (1.21): se queda donde cayó, brilla a través de las paredes, no le quita ojo y lo
 * llama; y lo que siente él mientras le falta. Cuándo pasa cada cosa lo dice {@link HeadRace}. Solo existe para él.
 */
public final class LostHead {
    /** Lo que se conoce del camino más allá de donde despierta, por si se aleja (bloques andando). */
    static final double BEYOND = 40;
    private static final double SIZE = 0.5;
    private static final double EYES = 1.62;
    private static final int LIGHT = 11;
    private static final Color RIM = Color.fromRGB(0xC00000);
    /** Suelta, la cabeza cuelga por debajo de su punto y le da la espalda a quien la mira. */
    private static final Transformation FACING = new Transformation(new Vector3f(0, (float) SIZE / 2, 0),
            new Quaternionf().rotateY((float) Math.PI), new Vector3f(1), new Quaternionf());

    private final ScareKit kit;
    private final Player p;
    private final WayOut.Approach way;
    /** El centro de la cabeza, en el suelo. */
    private final Location at;
    private final Location wake;
    private final RedEdges edges;
    private final PrivateLight light;
    private Entity entity;

    private LostHead(ScareKit kit, Player p, WayOut.Approach way, Location at, Location wake) {
        this.kit = kit;
        this.p = p;
        this.way = way;
        this.at = at;
        this.wake = wake;
        // mirando por donde se va, que suele estar despejado; hacia ella podría haber una pared
        double[] aim = way.from(wake.getX(), wake.getY(), wake.getZ()).map(w -> new double[]{w.x(), w.z()}).orElse(new double[]{at.getX(), at.getZ()});
        this.wake.setDirection(new Vector(aim[0] - wake.getX(), 0, aim[1] - wake.getZ()));
        this.edges = new RedEdges(p);
        this.light = new PrivateLight(kit, p, LIGHT);
    }

    /** @param cells desde dónde vale volver a por ella; vacío si en ninguno cabe */
    static Optional<LostHead> open(ScareKit kit, Player p, WayOut.Approach way, List<WayOut.Cell> cells, boolean escape, Random rnd) {
        World w = p.getWorld();
        double[] c = way.place();
        Location at = new Location(w, c[0], c[1] + SIZE / 2, c[2]);
        return WakeSpots.pick(cells, escape, k -> ScareKit.fits(w, new double[]{k.x(), k.y(), k.z()}),
                k -> kit.sight.lineOfSight(new Location(w, k.x(), k.y() + EYES, k.z()), at), rnd)
                .map(k -> new LostHead(kit, p, way, at, new Location(w, k.x(), k.y(), k.z())));
    }

    /** Dónde despierta, mirando hacia donde hay que ir. */
    public Location wake() {
        return this.wake.clone();
    }

    /** Ya se la ve: con piezas, la suya, que lo sigue con la mirada; en un teléfono, como un objeto en el suelo. */
    public void show() {
        ItemStack skull = ItemStack.of(Material.PLAYER_HEAD);
        // el perfil va al objeto y no a su meta, que le preguntaría a Mojang por la skin que no hay
        skull.setData(DataComponentTypes.PROFILE, ResolvableProfile.resolvableProfile(this.p.getPlayerProfile()));
        World w = this.at.getWorld();
        this.entity = Clients.of(this.p).pieces()
                ? w.spawn(this.at, ItemDisplay.class, d -> {
                    d.setItemStack(skull);
                    d.setBillboard(Display.Billboard.CENTER);
                    d.setTransformation(FACING);
                    d.setBrightness(new Display.Brightness(13, 0));
                    d.setGlowColorOverride(RIM);
                    his(d);
                })
                : w.dropItem(this.at, skull, i -> {
                    i.setCanPlayerPickup(false);
                    i.setCanMobPickup(false);
                    i.setUnlimitedLifetime(true);
                    i.setGravity(false);
                    i.setVelocity(new Vector());
                    his(i);
                });
        this.p.showEntity(this.kit.plugin, this.entity);
        this.light.put(this.at);
    }

    private static void his(Entity e) {
        e.setVisibleByDefault(false);
        e.setPersistent(false);
        e.setInvulnerable(true);
        e.setGlowing(true);
        e.getScoreboardTags().add(SlenderBody.TAG);
    }

    /** Lo que le separa de ella, en línea recta. */
    public double away() {
        return this.p.getWorld() == this.at.getWorld() ? this.p.getLocation().distance(this.at) : Double.MAX_VALUE;
    }

    /** Por dónde se va a ella y lo que queda andando. */
    public ExitHint hint() {
        Location l = this.p.getLocation();
        return ExitHint.to(l.getX(), l.getY(), l.getZ(), l.getYaw(), new double[]{this.at.getX(), this.at.getY() - SIZE / 2, this.at.getZ()},
                this.way.from(l.getX(), l.getY(), l.getZ()));
    }

    /** Cada paso, mientras le falta: el corazón y los bordes rojos. */
    public void feel(HeadRace race, double now) {
        if (race.beat(now)) {
            this.p.playSound(this.p, Sound.ENTITY_WARDEN_HEARTBEAT, SoundCategory.MASTER, 1F, 1F);
        }
        // en un teléfono son una bruma, puesta o quitada: solo cuando queda poco
        this.edges.show(!Atmosphere.bedrock(this.p) ? race.edges(now) : race.last(now) ? 1 : 0);
        this.light.put(this.at);
    }

    /** Le habla desde donde está: de lejos, un hilo; sin el paquete, un gemido. */
    public void call(String line) {
        double away = this.away();
        double level = Math.max(-23, -15 - away * 0.3);
        Location mouth = Atmosphere.towards(this.p, this.at, 6);
        if (this.kit.voices.say(this.p, mouth, line, level) == 0) {
            this.kit.play(this.p, mouth, Sound.ENTITY_GHAST_AMBIENT, Loudness.volume(-19.7, level - 4, Math.min(6, away)), 1.4);
        }
    }

    /** La tiene otra vez: cruje al ponérsela y todo vuelve a su sitio. */
    public void take() {
        this.remove();
        this.p.playSound(this.p, Sound.BLOCK_BONE_BLOCK_BREAK, SoundCategory.MASTER, 1F, 0.6F);
        this.p.playSound(this.p, Sound.ENTITY_PLAYER_BREATH, SoundCategory.MASTER, 1F, 1F);
    }

    /** Ha venido a por ella y no está. */
    public void scream() {
        Location from = Atmosphere.towards(this.p, this.at, 8);
        if (!this.kit.voices.play(this.p, from, "grito.lejos", -18)) {
            this.kit.play(this.p, from, Sound.ENTITY_GHAST_SCREAM, 0.8, 0.55);
        }
    }

    public void remove() {
        this.kit.voices.hush(this.p);
        this.edges.clear();
        if (this.entity != null) {
            this.entity.remove();
            this.entity = null;
        }
        this.light.off();
    }
}
