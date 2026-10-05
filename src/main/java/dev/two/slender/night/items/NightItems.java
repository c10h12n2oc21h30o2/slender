package dev.two.slender.night.items;

import dev.two.slender.config.Msg;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/** ItemStacks de los objetos de la noche: kit y encontrados, con tipo, nivel y origen en el PDC (spec B §6). */
public final class NightItems {
    public static final String TYPE_KEY = "objeto";
    public static final String LEVEL_KEY = "nivel";
    public static final String ORIGIN_KEY = "origen";
    public static final String REWARD_KEY = "recompensa";
    public static final String KIT = "kit";
    public static final String FOUND = "encontrado";
    private static final NamespacedKey TYPE = new NamespacedKey("slender", TYPE_KEY);
    private static final NamespacedKey LEVEL = new NamespacedKey("slender", LEVEL_KEY);
    private static final NamespacedKey ORIGIN = new NamespacedKey("slender", ORIGIN_KEY);
    private static final NamespacedKey INDEX = new NamespacedKey("slender", "hueco");
    private static final NamespacedKey REWARD = new NamespacedKey("slender", REWARD_KEY);

    private NightItems() {
    }

    public static Material material(ItemType t) {
        return switch (t) {
            case VARITA -> Material.STICK;
            case MAPA -> Material.MAP;
            case CHOCOLATE -> Material.COOKIE;
            case POLVO -> Material.GUNPOWDER;
            case CAPA -> Material.PHANTOM_MEMBRANE;
            case POCION -> Material.POTION;
        };
    }

    /** El kit de un jugador: tantas unidades como cargas; sin cargas, un tinte gris con el mismo PDC. */
    public static ItemStack kit(Loadout l, Msg msg) {
        ItemType t = l.house().kit();
        ItemStack it = new ItemStack(l.charges() > 0 ? material(t) : Material.GRAY_DYE, Math.max(1, Math.min(64, l.charges())));
        it.editMeta(m -> {
            m.displayName(name(t, l.itemLevel(), msg));
            m.lore(List.of(plain(msg.get("objeto-cargas", "charges", String.valueOf(l.charges()))),
                    plain(msg.get("objeto-pasiva-" + l.house().key()))));
            tag(m.getPersistentDataContainer(), t, l.itemLevel(), KIT);
        });
        return it;
    }

    public static ItemStack found(FoundItem f, int index, Msg msg) {
        ItemStack it = new ItemStack(material(f.type()));
        it.editMeta(m -> {
            m.displayName(name(f.type(), f.level(), msg));
            if (m instanceof PotionMeta pm) {
                pm.setColor(Color.fromRGB(0x4E6B2F));
            }
            tag(m.getPersistentDataContainer(), f.type(), f.level(), FOUND);
            m.getPersistentDataContainer().set(INDEX, PersistentDataType.INTEGER, index);
        });
        return it;
    }

    /** ¿Un clic derecho con un objeto de la noche lo usa? No si es en una puerta, trampilla o similar: se abre. */
    public static boolean usesOnClick(boolean clickedBlock, boolean openable) {
        return !(clickedBlock && openable);
    }

    public static ItemStack reward(Msg msg) {
        ItemStack it = new ItemStack(Material.NETHER_STAR);
        it.editMeta(m -> {
            m.displayName(plain(msg.get("objeto-recompensa")));
            m.getPersistentDataContainer().set(REWARD, PersistentDataType.BYTE, (byte) 1);
        });
        return it;
    }

    public static boolean isReward(ItemStack it) {
        return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(REWARD);
    }

    public static Optional<ItemType> typeOf(ItemStack it) {
        if (it == null || !it.hasItemMeta()) {
            return Optional.empty();
        }
        String s = it.getItemMeta().getPersistentDataContainer().get(TYPE, PersistentDataType.STRING);
        try {
            return s == null ? Optional.empty() : Optional.of(ItemType.valueOf(s));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public static int levelOf(ItemStack it) {
        Integer n = it == null || !it.hasItemMeta() ? null
                : it.getItemMeta().getPersistentDataContainer().get(LEVEL, PersistentDataType.INTEGER);
        return n == null ? 1 : n;
    }

    public static String originOf(ItemStack it) {
        String s = it == null || !it.hasItemMeta() ? null
                : it.getItemMeta().getPersistentDataContainer().get(ORIGIN, PersistentDataType.STRING);
        return s == null ? "" : s;
    }

    public static Optional<Integer> foundIndex(ItemStack it) {
        Integer n = it == null || !it.hasItemMeta() ? null
                : it.getItemMeta().getPersistentDataContainer().get(INDEX, PersistentDataType.INTEGER);
        return Optional.ofNullable(n);
    }

    /**
     * Pone el kit y los encontrados en sus huecos. Lo que haya en los huecos 1–3 que no sea de la noche (una cabeza
     * cogida en un hueco que quedó libre) se mueve antes a 4–8 para no perderlo.
     */
    public static void layout(Player p, Loadout l, Msg msg, boolean withKit) {
        PlayerInventory inv = p.getInventory();
        List<ItemStack> displaced = new ArrayList<>();
        for (int s = Hotbar.KIT; s <= Hotbar.foundSlot(Loadout.MAX_FOUND - 1); s++) {
            ItemStack it = inv.getItem(s);
            if (it != null && !it.getType().isAir() && typeOf(it).isEmpty()) {
                displaced.add(it);
            }
            inv.setItem(s, null);
        }
        for (ItemStack it : displaced) {
            boolean placed = false;
            for (int s : Hotbar.freeForHeads()) {
                ItemStack cur = inv.getItem(s);
                if (cur == null || cur.getType().isAir()) {
                    inv.setItem(s, it);
                    placed = true;
                    break;
                }
            }
            if (!placed) {
                p.getWorld().dropItem(p.getLocation(), it);
            }
        }
        if (withKit) {
            inv.setItem(Hotbar.KIT, kit(l, msg));
        }
        List<FoundItem> found = l.found();
        for (int i = 0; i < found.size(); i++) {
            inv.setItem(Hotbar.foundSlot(i), found(found.get(i), i, msg));
        }
    }

    private static void tag(PersistentDataContainer pdc, ItemType t, int level, String origin) {
        pdc.set(TYPE, PersistentDataType.STRING, t.name());
        pdc.set(LEVEL, PersistentDataType.INTEGER, level);
        pdc.set(ORIGIN, PersistentDataType.STRING, origin);
    }

    private static Component name(ItemType t, int level, Msg msg) {
        return msg.get("objeto-" + t.key()).append(Component.text(" · ")).append(msg.get("objeto-nivel", "level", String.valueOf(level)))
                .decoration(TextDecoration.ITALIC, false);
    }

    private static Component plain(Component c) {
        return c.decoration(TextDecoration.ITALIC, false);
    }
}
