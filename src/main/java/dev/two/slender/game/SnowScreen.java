package dev.two.slender.game;

import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.ClientKind;
import dev.two.slender.logic.Haze;
import dev.two.slender.logic.Mark;
import dev.two.slender.logic.Signal;
import dev.two.slender.logic.Snow;
import dev.two.slender.logic.Snow.Layer;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * La nieve de tele (1.18). El cliente estira a toda la pantalla la textura que diga un objeto puesto en la armadura, como
 * con la calabaza: aquí se le mandan unos que solo existen en su pantalla. Con el paquete propio, un fotograma suyo en la
 * cabeza ({@link Signal}, 1.20); sin él, capas hechas con texturas del juego, una por hueco ({@link Snow}). No se ve en
 * tercera persona. Bedrock no la pinta: con el paquete, bruma y temblor ({@link Haze}).
 */
final class SnowScreen {
    /** Un hueco de la armadura por capa. */
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final Plugin plugin;
    private final boolean on;
    private final Voices voices;
    private final Map<UUID, Snow> snow = new HashMap<>();
    private final Map<UUID, Signal> signals = new HashMap<>();
    private final Map<UUID, Haze> hazes = new HashMap<>();
    /** Lo que cada uno cree que lleva: la textura de cada hueco. */
    private final Map<UUID, Map<EquipmentSlot, Key>> shown = new HashMap<>();
    /** Los objetos, por su textura. */
    private final Map<Key, ItemStack> items = new HashMap<>();

    SnowScreen(Plugin plugin, SlenderConfig cfg, Voices voices) {
        this.plugin = plugin;
        this.on = cfg.staticSnow;
        this.voices = voices;
    }

    /** Cada 2 ticks, a quien busca páginas. */
    void tick(Player p, SurvivorState st, long tick, Random rnd) {
        boolean seen = tick < st.glitchUntil;
        boolean cut = tick < st.cutUntil;
        if (this.voices.has(p)) {
            this.show(p, this.signals.computeIfAbsent(p.getUniqueId(), id -> new Signal()).next(st.stat.value(), seen, cut, tick, rnd));
        } else {
            this.show(p, this.snow.computeIfAbsent(p.getUniqueId(), id -> new Snow()).next(st.stat.value(), seen, cut, tick, rnd));
        }
    }

    /** La de quien está muriendo, según por dónde va su escena. */
    void dying(Player p, int t) {
        if (this.voices.has(p)) {
            this.show(p, Signal.dying(t));
        } else {
            this.show(p, Snow.dying(t));
        }
    }

    /** Ese fotograma del paquete, a su manera en cada cliente; solo para quien lo tiene. */
    void show(Player p, String frame) {
        if (Atmosphere.bedrock(p)) {
            if (this.on) {
                this.hazes.computeIfAbsent(p.getUniqueId(), id -> new Haze()).next(frame, Bukkit.getCurrentTick()).ifPresent(k -> this.haze(p, k));
            }
            return;
        }
        this.wear(p, frame.isEmpty() ? Map.of() : Map.of(EquipmentSlot.HEAD, Key.key("slender", "nieve/" + frame)));
    }

    private void haze(Player p, int strength) {
        Phones.tell(this.plugin, p, new Mark(Mark.Kind.SNOW, strength));
    }

    private void show(Player p, Set<Layer> layers) {
        ClientKind client = Clients.of(p);
        Map<EquipmentSlot, Key> out = new EnumMap<>(EquipmentSlot.class);
        layers.forEach(l -> out.put(SLOTS[l.ordinal()], Key.key("minecraft", client.texture(l))));
        this.wear(p, out);
    }

    /** Justo eso: lo que sobre vuelve a ser lo que lleva de verdad. */
    private void wear(Player p, Map<EquipmentSlot, Key> textures) {
        Map<EquipmentSlot, Key> before = this.shown.getOrDefault(p.getUniqueId(), Map.of());
        if (!this.on || before.equals(textures) || !Clients.of(p).overlay()) {
            return;
        }
        Map<EquipmentSlot, ItemStack> change = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : SLOTS) {
            Key now = textures.get(slot);
            if (now != null && !now.equals(before.get(slot))) {
                change.put(slot, this.items.computeIfAbsent(now, t -> item(slot, t)));
            } else if (now == null && before.containsKey(slot)) {
                change.put(slot, p.getInventory().getItem(slot));
            }
        }
        p.sendEquipmentChange(p, change);
        if (textures.isEmpty()) {
            this.shown.remove(p.getUniqueId());
        } else {
            this.shown.put(p.getUniqueId(), Map.copyOf(textures));
        }
    }

    /** Se acabó para él: lo que lleve puesto de verdad vuelve a su sitio. */
    void clear(Player p) {
        this.wear(p, Map.of());
        Haze haze = this.hazes.remove(p.getUniqueId());
        if (haze != null && haze.gone()) {
            this.haze(p, 0);
        }
        this.snow.remove(p.getUniqueId());
        this.signals.remove(p.getUniqueId());
        this.shown.remove(p.getUniqueId());
    }

    /** Sin forma ni descripción, por si abre el inventario. */
    private static ItemStack item(EquipmentSlot slot, Key texture) {
        ItemStack out = ItemStack.of(Material.PAPER);
        out.setData(DataComponentTypes.ITEM_MODEL, Key.key("minecraft", "air"));
        out.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        out.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(slot).cameraOverlay(texture).build());
        return out;
    }
}
