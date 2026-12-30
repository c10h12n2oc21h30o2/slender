package dev.two.slender.game;

import dev.two.slender.config.SlenderConfig;
import dev.two.slender.logic.ClientKind;
import dev.two.slender.logic.Snow;
import dev.two.slender.logic.Snow.Layer;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * La nieve de tele (1.18). El cliente estira a toda la pantalla la textura que diga un objeto puesto en la armadura, como
 * con la calabaza: aquí se le mandan unos que solo existen en su pantalla, uno por capa. Bedrock no la pinta, ni Java en
 * tercera persona. Cuáles tocan, en {@link Snow}.
 */
final class SnowScreen {
    /** Un hueco de la armadura por capa. */
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final boolean on;
    private final Map<UUID, Snow> snow = new HashMap<>();
    private final Map<UUID, Set<Layer>> shown = new HashMap<>();
    /** Los objetos, por la ruta de su textura. */
    private final Map<String, ItemStack> items = new HashMap<>();

    SnowScreen(SlenderConfig cfg) {
        this.on = cfg.staticSnow;
    }

    /** Cada 2 ticks, a quien busca páginas. */
    void tick(Player p, SurvivorState st, long tick, Random rnd) {
        if (this.on) {
            this.show(p, this.snow.computeIfAbsent(p.getUniqueId(), id -> new Snow())
                    .next(st.stat.value(), tick < st.glitchUntil, tick < st.cutUntil, tick, rnd));
        }
    }

    /** Justo esas capas. */
    void show(Player p, Set<Layer> layers) {
        Set<Layer> before = this.shown.getOrDefault(p.getUniqueId(), Set.of());
        if (!this.on || before.equals(layers)) {
            return;
        }
        ClientKind client = Clients.of(p);
        if (!client.overlay()) {
            return;
        }
        Map<EquipmentSlot, ItemStack> change = new EnumMap<>(EquipmentSlot.class);
        for (Layer l : Layer.values()) {
            if (before.contains(l) != layers.contains(l)) {
                EquipmentSlot slot = SLOTS[l.ordinal()];
                change.put(slot, layers.contains(l) ? this.items.computeIfAbsent(client.texture(l), t -> item(slot, t))
                        : p.getInventory().getItem(slot));
            }
        }
        p.sendEquipmentChange(p, change);
        if (layers.isEmpty()) {
            this.shown.remove(p.getUniqueId());
        } else {
            this.shown.put(p.getUniqueId(), Set.copyOf(layers));
        }
    }

    /** Se acabó para él: lo que lleve puesto de verdad vuelve a su sitio. */
    void clear(Player p) {
        this.show(p, Set.of());
        this.snow.remove(p.getUniqueId());
        this.shown.remove(p.getUniqueId());
    }

    /** Sin forma ni descripción, por si abre el inventario. */
    private static ItemStack item(EquipmentSlot slot, String texture) {
        ItemStack out = ItemStack.of(Material.PAPER);
        out.setData(DataComponentTypes.ITEM_MODEL, Key.key("minecraft", "air"));
        out.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        out.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(slot).cameraOverlay(Key.key("minecraft", texture)).build());
        return out;
    }
}
