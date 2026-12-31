package dev.two.slender.game;

import com.destroystokyo.paper.profile.ProfileProperty;
import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.FigureMotion;
import dev.two.slender.logic.FigureShape;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Slender en el mundo. Son varias cosas en el mismo sitio: el muñeco, que es la referencia para las reglas y lo que ven los
 * de Bedrock sin el paquete propio (y los de Java anterior a la 1.19.4); la {@link SlenderFigure figura}, que ven los de Java
 * (1.18), y {@link PhoneFigure la de los móviles} que tienen el paquete (1.20). Sin figura (slender.figura: false), el muñeco
 * para todos.
 */
public final class SlenderBody {
    public static final String TAG = "slender_body";
    /** Dónde espera, bajo el suelo: un salto de más de 64 bloques el cliente no lo dibuja a trozos, y el sitio puede estar un piso más abajo. */
    static final double BELOW = 80;
    /** El tamaño del muñeco con el que se hizo la figura. */
    private static final double SCALE = 1.45;
    private final Plugin plugin;
    private final SlenderConfig cfg;
    private final Voices voices;
    private final Random random = new Random();
    /** A quién se le enseña, si no es a todos; y, si lo es, a quién se le ha dado ya lo suyo. */
    private final List<Player> audience = new ArrayList<>();
    private final Set<Integer> sorted = new HashSet<>();
    private boolean everyone;
    private LivingEntity entity;
    private SlenderFigure figure;
    private PhoneFigure phone;
    private FigureMotion motion = new FigureMotion();
    private double stoop;

    public SlenderBody(Plugin plugin, SlenderConfig cfg, Voices voices) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.voices = voices;
    }

    public LivingEntity spawn(Location at, boolean visibleByDefault) {
        this.create(at, visibleByDefault);
        this.crouch(at);
        this.pose(this.motion.jumped(), 0);
        this.grow();
        if (this.phone != null) {
            this.phone.moveTo(at);
        }
        return this.entity;
    }

    private void create(Location feet, boolean everyone) {
        this.remove();
        World world = feet.getWorld();
        Optional<SlenderSkin> skin = SlenderSkin.of(this.cfg.slenderBody, this.cfg.skinPlayer, this.cfg.skinValue, this.cfg.skinSignature);
        if (skin.isPresent()) {
            try {
                this.entity = world.spawn(feet, Mannequin.class, (mannequin) -> {
                    this.common(mannequin, everyone);
                    mannequin.setImmovable(true);
                    mannequin.setDescription(Component.empty());
                    mannequin.setProfile(profile(skin.get()));
                });
            } catch (RuntimeException e) {
                this.plugin.getLogger().warning("No se pudo crear el Mannequin, uso Enderman: " + e.getMessage());
                this.entity = null;
            }
        }

        if (this.entity == null) {
            this.entity = world.spawn(feet, Enderman.class, (enderman) -> {
                this.common(enderman, everyone);
                enderman.setAI(false);
                enderman.setCarriedBlock((BlockData)null);
            });
        }

        AttributeInstance attribute = this.entity.getAttribute(Attribute.SCALE);
        if (attribute != null) {
            attribute.setBaseValue(this.entity instanceof Mannequin ? this.cfg.slenderScale : 0.95);
        }

        if (this.cfg.slenderFigure) {
            this.everyone = everyone;
            this.motion = new FigureMotion();
            this.stoop = 0;
            this.phone = new PhoneFigure(this.plugin, this.cfg.slenderScale / SCALE, this.motion.jumped());
            this.figure = new SlenderFigure(this.plugin, this.cfg.slenderScale / SCALE, this.mask(), feet, this.motion.jumped(), d -> {
                d.setVisibleByDefault(everyone);
                d.setPersistent(false);
                d.getScoreboardTags().add(TAG);
            });
            this.sort();
        }
    }

    /**
     * Lo crea bajo el suelo, para llevarlo a su sitio unos ticks después: recién creado sale con la piel de Alex
     * hasta que el cliente carga la suya (1.17). De la figura, solo la máscara: el resto, con {@link #grow}. La de los
     * móviles no tiene nada que cargar: nace ya en su sitio.
     */
    public void prepare(Location at, boolean visibleByDefault) {
        this.create(at.clone().subtract(0, BELOW, 0), visibleByDefault);
    }

    /** Le pone el cuerpo entero a la figura: son muchas piezas para tenerlas esperando, o para que no las vea nadie. */
    public void grow() {
        if (this.figure != null && (this.everyone || !this.audience.isEmpty())) {
            List<Display> born = this.figure.grow();
            this.audience.forEach(p -> born.forEach(d -> p.showEntity(this.plugin, d)));
            if (this.everyone) {
                this.players().filter(p -> !pieces(p)).forEach(p -> born.forEach(d -> p.hideEntity(this.plugin, d)));
            }
        }
    }

    /** Deja solo la máscara, que espera con la cara cargada. */
    public void shrink() {
        if (this.figure != null) {
            this.figure.shrink();
        }
    }

    /** La cara de la figura: la de la skin que haya puesta, o la de El Hueco. */
    private ItemStack mask() {
        ItemStack head = ItemStack.of(Material.PLAYER_HEAD);
        SlenderSkin.of("", this.cfg.skinPlayer, this.cfg.skinValue, this.cfg.skinSignature)
                .ifPresent(s -> head.setData(DataComponentTypes.PROFILE, profile(s)));
        return head;
    }

    private Stream<Player> players() {
        return this.entity.getWorld().getPlayers().stream();
    }

    /** Si es para todos, a cada uno lo suyo; también a quien llega con la partida empezada. */
    private void sort() {
        if (this.figure != null && this.everyone) {
            this.players().filter(p -> this.sorted.add(p.getEntityId()) && !pieces(p)).forEach(p -> {
                if (this.phone(p)) {
                    this.phone.showTo(p);
                } else {
                    p.showEntity(this.plugin, this.entity);
                }
                this.figure.pieces().forEach(d -> p.hideEntity(this.plugin, d));
            });
        }
    }

    private void common(LivingEntity livingEntity, boolean ok) {
        livingEntity.setVisibleByDefault(ok && !this.cfg.slenderFigure);
        livingEntity.setInvulnerable(true);
        livingEntity.setSilent(true);
        livingEntity.setPersistent(false);
        livingEntity.setGravity(false);
        livingEntity.setCollidable(false);
        livingEntity.setRemoveWhenFarAway(false);
        livingEntity.setCustomNameVisible(false);
        livingEntity.getScoreboardTags().add(TAG);
    }

    private static ResolvableProfile profile(SlenderSkin skin) {
        if (skin.value().isBlank()) {
            return ResolvableProfile.resolvableProfile().name(skin.player()).build();
        }
        ProfileProperty textures = skin.signature().isBlank() ? new ProfileProperty("textures", skin.value())
                : new ProfileProperty("textures", skin.value(), skin.signature());
        return ResolvableProfile.resolvableProfile().uuid(UUID.nameUUIDFromBytes("slender".getBytes(StandardCharsets.UTF_8))).name("Slender").addProperty(textures).build();
    }

    public boolean alive() {
        return this.entity != null && this.entity.isValid();
    }

    public LivingEntity entity() {
        return this.entity;
    }

    /** El muñeco y las piezas. La de los móviles, que va cambiando de soporte, no: {@link #leave} y {@link #back}. */
    public List<Entity> entities() {
        List<Entity> out = new ArrayList<>();
        if (this.entity != null) {
            out.add(this.entity);
        }
        if (this.figure != null) {
            out.addAll(this.figure.pieces());
        }
        return out;
    }

    public Location location() {
        return this.entity.getLocation();
    }

    public double height() {
        return this.entity.getHeight();
    }

    /** De los pies al centro de la cara: un jugador la tiene a 28 px de 32; el Enderman, a la altura de los ojos. */
    public double faceHeight() {
        return this.entity instanceof Enderman ? this.entity.getEyeHeight() : 1.640625 * this.cfg.slenderScale;
    }

    /** ¿Sabe pintar las piezas? Los de Bedrock y los de un Java muy viejo, no. */
    private static boolean pieces(Player p) {
        return Clients.of(p).pieces();
    }

    /** ¿Es un móvil con la figura en su paquete? Si no, y tampoco pinta las piezas, ve el muñeco. */
    private boolean phone(Player p) {
        return this.phone != null && this.cfg.packPhone && Atmosphere.bedrock(p) && this.voices.has(p);
    }

    /** Con qué lo ve, para las órdenes de admin. */
    String seenBy(Player p) {
        return this.phone(p) ? "la figura del paquete de Bedrock" : this.figure != null && pieces(p) ? "la figura de piezas" : "el muñeco";
    }

    /** Cuánto más adelante que la del muñeco lleva la cara la figura. */
    public double lean(Player p) {
        return this.figure == null || !pieces(p) && !this.phone(p) ? 0
                : FigureShape.FACE_FORWARD * this.cfg.slenderScale / SCALE - 0.25 * this.cfg.slenderScale;
    }

    public Location center() {
        return this.location().add(0.0, this.height() * 0.55, 0.0);
    }

    public Location head() {
        return this.location().add(0.0, this.height() * 0.9, 0.0);
    }

    public void moveTo(Location at, Location at2) {
        if (this.alive()) {
            Location feet = at.clone();
            if (at2 != null) {
                Vector vector = at2.toVector().subtract(feet.toVector());
                if (vector.lengthSquared() > 1.0E-6) {
                    feet.setDirection(vector);
                }
            }

            feet.setPitch(0.0F);
            this.crouch(feet);
            this.put(feet);
            this.sort();
        }
    }

    /** Tal cual, sin mirar si cabe de pie. */
    public void put(Location at) {
        if (this.alive()) {
            this.carry(at);
            if (this.phone != null) {
                this.phone.moveTo(at);
            }
        }
    }

    /** A esperar bajo ese sitio. */
    public void sink(Location under) {
        if (this.alive()) {
            this.carry(under.clone().subtract(0, BELOW, 0));
            if (this.phone != null) {
                this.phone.leave();
            }
        }
    }

    private void carry(Location at) {
        this.entity.teleport(at);
        if (this.figure != null && this.figure.moveTo(at)) {
            this.apply(this.motion.jumped(), 0);
        }
    }

    private void apply(FigureShape.Pose p, int ticks) {
        this.figure.pose(p, ticks);
        this.phone.pose(p, ticks);
    }

    /** Bajo un techo de dos bloques se agacha: de pie, la cabeza quedaría dentro. */
    private void crouch(Location feet) {
        if (this.cfg.slenderFigure) {
            Block b = feet.getBlock();
            double room = 3;
            for (int up = 2; up >= 1; up--) {
                room = b.getRelative(0, up, 0).isPassable() ? room : b.getY() + up - feet.getY();
            }
            this.stoop = FigureShape.stoop(room / (this.cfg.slenderScale / SCALE));
            this.motion.stoop(this.stoop);
        }
    }

    /** Cada 2 ticks. seen: alguien lo está mirando. */
    public void animate(boolean seen, long tick) {
        if (this.figure != null && this.alive()) {
            this.motion.step(seen, tick, this.random).ifPresent(s -> this.apply(s.pose(), s.ticks()));
        }
    }

    /** Con las manos por delante (persiguiendo) o caídas. */
    public void reach(double reach) {
        this.motion.reach(reach);
    }

    /** Esa postura en esos ticks (los sustos y la muerte llevan su propio guion). */
    public void pose(FigureShape.Pose p, int ticks) {
        if (this.figure != null && this.alive()) {
            this.apply(new FigureShape.Pose(p.open(), p.wave(), p.tilt(), p.reach(), Math.max(p.stoop(), this.stoop)), ticks);
        }
    }

    /** Se gira sin moverse. El cliente gira la cabeza poco a poco: mejor hacerlo antes de que lo vean. */
    public void face(float yaw) {
        if (this.alive()) {
            this.entity.setRotation(Location.normalizeYaw(yaw), 0F);
            if (this.figure != null) {
                this.figure.turn(Location.normalizeYaw(yaw));
                this.phone.turn(Location.normalizeYaw(yaw));
            }
        }
    }

    public void showTo(Player p) {
        if (this.alive()) {
            if (this.phone(p)) {
                this.phone.showTo(p);
            } else if (this.figure == null || !pieces(p)) {
                p.showEntity(this.plugin, this.entity);
            } else {
                this.audience.add(p);
                this.figure.pieces().forEach(d -> p.showEntity(this.plugin, d));
            }
        }

    }

    public void hideFrom(Player p) {
        if (this.alive()) {
            this.entities().forEach(e -> p.hideEntity(this.plugin, e));
            this.leave(p);
        }

    }

    /** Si la suya es la de los móviles, deja de verla. ¿La veía? */
    boolean leave(Player p) {
        return this.phone != null && this.phone.hideFrom(p);
    }

    /** Y la vuelve a ver, si sigue ahí. */
    void back(Player p) {
        if (this.phone != null) {
            this.phone.showTo(p);
        }
    }

    public void remove() {
        if (this.entity != null) {
            this.entity.remove();
        }
        if (this.figure != null) {
            this.figure.remove();
            this.phone.remove();
        }

        this.entity = null;
        this.figure = null;
        this.phone = null;
        this.audience.clear();
        this.sorted.clear();
    }

    public static Location ground(Location loc, int up, int down) {
        World world = loc.getWorld();
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        for (int n : scanOrder(loc.getBlockY(), up, down)) {
            Block blockAt = world.getBlockAt(x, n, z);
            Block relative = blockAt.getRelative(0, 1, 0);
            if (blockAt.isPassable() && !blockAt.isLiquid() && relative.isPassable() && !relative.isLiquid() && blockAt.getRelative(0, -1, 0).isSolid()) {
                return new Location(world, x + 0.5, (double)n, z + 0.5, loc.getYaw(), 0.0F);
            }
        }

        return null;
    }

    static int[] scanOrder(int y, int up, int down) {
        int[] out = new int[up + down + 1];
        int n = 0;
        out[n++] = y;

        for(int i = 1; i <= Math.max(up, down); ++i) {
            if (i <= down) {
                out[n++] = y - i;
            }

            if (i <= up) {
                out[n++] = y + i;
            }
        }

        return out;
    }
}
