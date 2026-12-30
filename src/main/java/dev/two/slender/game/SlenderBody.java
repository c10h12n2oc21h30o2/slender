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

    public SlenderBody(Plugin var1, SlenderConfig var2, Voices voices) {
        this.plugin = var1;
        this.cfg = var2;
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

    private void create(Location var1, boolean var2) {
        this.remove();
        World var3 = var1.getWorld();
        Optional<SlenderSkin> skin = SlenderSkin.of(this.cfg.slenderBody, this.cfg.skinPlayer, this.cfg.skinValue, this.cfg.skinSignature);
        if (skin.isPresent()) {
            try {
                this.entity = (LivingEntity)var3.spawn(var1, Mannequin.class, (var2x) -> {
                    this.common(var2x, var2);
                    var2x.setImmovable(true);
                    var2x.setDescription(Component.empty());
                    var2x.setProfile(profile(skin.get()));
                });
            } catch (RuntimeException var5) {
                this.plugin.getLogger().warning("No se pudo crear el Mannequin, uso Enderman: " + var5.getMessage());
                this.entity = null;
            }
        }

        if (this.entity == null) {
            this.entity = (LivingEntity)var3.spawn(var1, Enderman.class, (var2x) -> {
                this.common(var2x, var2);
                var2x.setAI(false);
                var2x.setCarriedBlock((BlockData)null);
            });
        }

        AttributeInstance var4 = this.entity.getAttribute(Attribute.SCALE);
        if (var4 != null) {
            var4.setBaseValue(this.entity instanceof Mannequin ? this.cfg.slenderScale : 0.95);
        }

        if (this.cfg.slenderFigure) {
            this.everyone = var2;
            this.motion = new FigureMotion();
            this.stoop = 0;
            this.phone = new PhoneFigure(this.plugin, this.cfg.slenderScale / SCALE, this.motion.jumped());
            this.figure = new SlenderFigure(this.plugin, this.cfg.slenderScale / SCALE, this.mask(), var1, this.motion.jumped(), d -> {
                d.setVisibleByDefault(var2);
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

    private void common(LivingEntity var1, boolean var2) {
        var1.setVisibleByDefault(var2 && !this.cfg.slenderFigure);
        var1.setInvulnerable(true);
        var1.setSilent(true);
        var1.setPersistent(false);
        var1.setGravity(false);
        var1.setCollidable(false);
        var1.setRemoveWhenFarAway(false);
        var1.setCustomNameVisible(false);
        var1.getScoreboardTags().add(TAG);
    }

    private static ResolvableProfile profile(SlenderSkin skin) {
        if (skin.value().isBlank()) {
            return (ResolvableProfile)ResolvableProfile.resolvableProfile().name(skin.player()).build();
        }
        ProfileProperty textures = skin.signature().isBlank() ? new ProfileProperty("textures", skin.value())
                : new ProfileProperty("textures", skin.value(), skin.signature());
        return (ResolvableProfile)ResolvableProfile.resolvableProfile().uuid(UUID.nameUUIDFromBytes("slender".getBytes(StandardCharsets.UTF_8))).name("Slender").addProperty(textures).build();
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

    public void moveTo(Location var1, Location var2) {
        if (this.alive()) {
            Location var3 = var1.clone();
            if (var2 != null) {
                Vector var4 = var2.toVector().subtract(var3.toVector());
                if (var4.lengthSquared() > 1.0E-6) {
                    var3.setDirection(var4);
                }
            }

            var3.setPitch(0.0F);
            this.crouch(var3);
            this.put(var3);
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

    public void showTo(Player var1) {
        if (this.alive()) {
            if (this.phone(var1)) {
                this.phone.showTo(var1);
            } else if (this.figure == null || !pieces(var1)) {
                var1.showEntity(this.plugin, this.entity);
            } else {
                this.audience.add(var1);
                this.figure.pieces().forEach(d -> var1.showEntity(this.plugin, d));
            }
        }

    }

    public void hideFrom(Player var1) {
        if (this.alive()) {
            this.entities().forEach(e -> var1.hideEntity(this.plugin, e));
            this.leave(var1);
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

    public static Location ground(Location var0, int var1, int var2) {
        World var3 = var0.getWorld();
        int var4 = var0.getBlockX();
        int var5 = var0.getBlockZ();
        int[] var6 = scanOrder(var0.getBlockY(), var1, var2);
        int var7 = var6.length;

        for(int var8 = 0; var8 < var7; ++var8) {
            int var9 = var6[var8];
            Block var10 = var3.getBlockAt(var4, var9, var5);
            Block var11 = var10.getRelative(0, 1, 0);
            if (var10.isPassable() && !var10.isLiquid() && var11.isPassable() && !var11.isLiquid() && var10.getRelative(0, -1, 0).isSolid()) {
                return new Location(var3, (double)var4 + 0.5, (double)var9, (double)var5 + 0.5, var0.getYaw(), 0.0F);
            }
        }

        return null;
    }

    static int[] scanOrder(int var0, int var1, int var2) {
        int[] var3 = new int[var1 + var2 + 1];
        int var4 = 0;
        var3[var4++] = var0;

        for(int var5 = 1; var5 <= Math.max(var1, var2); ++var5) {
            if (var5 <= var2) {
                var3[var4++] = var0 - var5;
            }

            if (var5 <= var1) {
                var3[var4++] = var0 + var5;
            }
        }

        return var3;
    }
}
