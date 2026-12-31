package dev.two.slender.game;

import dev.two.slender.config.Msg;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public final class Items {
    public static final String FLASHLIGHT = "flashlight";
    public static final String TELEPORT = "teleport";
    public static final String WHISPER = "whisper";
    public static final String APPARITION = "apparition";
    public static final String BLACKOUT = "blackout";
    public static final String PAGE = "page";
    public static final String BATTERY = "battery";
    public static final String HUB_MENU = "hub-menu";
    public static final String HUB_EXIT = "hub-exit";
    private final NamespacedKey key;
    private final Msg msg;

    public Items(Plugin plugin, Msg msg) {
        this.key = new NamespacedKey(plugin, "item");
        this.msg = msg;
    }

    public ItemStack make(String key) {
        Material blazerod;
        switch (key) {
            case "flashlight" -> blazerod = Material.BLAZE_ROD;
            case "teleport" -> blazerod = Material.ENDER_EYE;
            case "whisper" -> blazerod = Material.ECHO_SHARD;
            case "apparition" -> blazerod = Material.PHANTOM_MEMBRANE;
            case "blackout" -> blazerod = Material.BLACK_DYE;
            case "page" -> blazerod = Material.PAPER;
            case "battery" -> blazerod = Material.COPPER_INGOT;
            case "hub-menu" -> blazerod = Material.COMPASS;
            case "hub-exit" -> blazerod = Material.DARK_OAK_DOOR;
            default -> throw new IllegalArgumentException("objeto desconocido: " + key);
        }

        Material material = blazerod;
        ItemStack out = new ItemStack(material);
        out.editMeta((meta) -> {
            meta.displayName(this.msg.get("item-" + key).decoration(TextDecoration.ITALIC, false));
            meta.getPersistentDataContainer().set(this.key, PersistentDataType.STRING, key);
        });
        return out;
    }

    public String idOf(ItemStack item) {
        return item != null && !item.getType().isAir() && item.hasItemMeta() ? item.getItemMeta().getPersistentDataContainer().get(this.key, PersistentDataType.STRING) : null;
    }
}
