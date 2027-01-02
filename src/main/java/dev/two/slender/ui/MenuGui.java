package dev.two.slender.ui;

import dev.two.slender.SlenderPlugin;
import dev.two.slender.config.Msg;
import dev.two.slender.game.Game;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.MapBuilder;
import dev.two.slender.map.MapValidator;
import dev.two.slender.night.NightStory;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class MenuGui {
    /** 6 filas: caben 28 mapas (4 filas de 7 sin tocar los bordes); con Hogwarts ya son 11 de serie. */
    static final int SIZE = 54;
    static final int[] MAP_SLOTS = new int[]{10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43};
    /** Lo que se puede pedir en una puerta, además de los dos modos: la noche que pasa en ese mapa. */
    static final String NIGHT = "noche";
    private final SlenderPlugin plugin;

    /** Qué hay en el menú de una puerta: hueco → modo, o {@link #NIGHT}. */
    static Map<Integer, String> choices(String mapId) {
        Map<Integer, String> out = new TreeMap<>(Map.of(11, "coop", 15, "asim"));
        if (NightStory.ofMap(mapId).isPresent()) {
            out.put(13, NIGHT);
        }
        return out;
    }

    /** ¿Se pregunta qué jugar? Con gente dentro se entra a la suya, salvo donde también hay noche: si no, no se llegaría a ella. */
    public static boolean asks(String mapId, int inside) {
        return inside == 0 || NightStory.ofMap(mapId).isPresent();
    }

    public MenuGui(SlenderPlugin plugin) {
        this.plugin = plugin;
    }

    public void openMaps(Player p) {
        Msg msg = this.plugin.msg();
        MenuHolder menuHolder = new MenuHolder(MenuHolder.Type.MAPS, (String)null);
        Inventory inventory = Bukkit.createInventory(menuHolder, SIZE, msg.get("menu-title"));
        menuHolder.setInventory(inventory);
        List<String> catalog = this.plugin.catalog();

        for(int i = 0; i < catalog.size() && i < MAP_SLOTS.length; ++i) {
            String id = catalog.get(i);
            Material material = this.plugin.builds().builder(id).map(MapBuilder::icon).orElse(Material.FILLED_MAP);
            inventory.setItem(MAP_SLOTS[i], this.icon(material, "<white>" + this.nameOf(id) + "</white>", this.statusLine(id)));
        }

        p.openInventory(inventory);
    }

    public String nameOf(String id) {
        ArenaMap maps = this.plugin.maps().get(id);
        return maps != null ? maps.displayName() : this.plugin.builds().builder(id).map(MapBuilder::displayName).orElse(id);
    }

    public Component statusLine(String id) {
        Msg msg = this.plugin.msg();
        ArenaMap maps = this.plugin.maps().get(id);
        Optional<Game> game = this.plugin.games().game(id);
        String key = maps == null ? "state-not-built" : (!MapValidator.playable(maps, this.plugin.cfg().pages) ? "state-incomplete" : (game.isPresent() && !game.get().acceptingPlayers() ? "state-running" : "state-waiting"));
        int n = game.map(Game::size).orElse(0);
        String mode = game.isPresent() && game.get().mode() != null ? game.get().mode().id() : "coop";
        return msg.get("list-line", "map", this.nameOf(id), "state", msg.raw(key), "count", String.valueOf(n), "max", String.valueOf(this.plugin.cfg().maxPlayers(mode)), "mode", n == 0 ? "-" : this.plugin.games().modeName(mode));
    }

    public void openModes(Player p, String mapId) {
        Msg msg = this.plugin.msg();
        MenuHolder menuHolder = new MenuHolder(MenuHolder.Type.MODES, mapId);
        Inventory inventory = Bukkit.createInventory(menuHolder, 27, msg.get("mode-title"));
        menuHolder.setInventory(inventory);
        choices(mapId).forEach((slot, what) -> inventory.setItem(slot, switch (what) {
            case "coop" -> this.icon(Material.PAPER, "<white>" + msg.raw("mode-coop") + "</white>", null);
            case "asim" -> this.icon(Material.ENDER_EYE, "<dark_red>" + msg.raw("mode-asim") + "</dark_red>", null);
            default -> this.icon(Material.CANDLE, msg.raw("mode-noche"), msg.get("mode-noche-detalle"));
        }));
        p.openInventory(inventory);
    }

    private ItemStack icon(Material material, String text, Component text2) {
        ItemStack out = new ItemStack(material);
        out.editMeta((meta) -> {
            meta.displayName(this.plugin.msg().parse(text).decoration(TextDecoration.ITALIC, false));
            if (text2 != null) {
                meta.lore(List.of(text2.decoration(TextDecoration.ITALIC, false)));
            }

        });
        return out;
    }

    public void click(Player p, MenuHolder menuHolder, int slot) {
        if (menuHolder.type() == MenuHolder.Type.NIGHT) {
            this.plugin.night().click(p, slot);
            return;
        }
        if (menuHolder.type() == MenuHolder.Type.REWARD) {
            this.plugin.night().rewardClick(p, slot);
            return;
        }
        if (menuHolder.type() != MenuHolder.Type.MAPS) {
            String what = choices(menuHolder.mapId()).get(slot);
            if (NIGHT.equals(what)) {
                this.later(p, () -> this.plugin.night().openMenu(p, NightStory.ofMap(menuHolder.mapId()).orElseThrow()));
            } else if (what != null) {
                this.later(p, () -> this.plugin.hub().join(p, menuHolder.mapId(), what));
            }

        } else {
            List<String> catalog = this.plugin.catalog();

            for(int i = 0; i < MAP_SLOTS.length && i < catalog.size(); ++i) {
                if (MAP_SLOTS[i] == slot) {
                    String id = catalog.get(i);
                    Optional<Game> game = this.plugin.games().game(id);
                    if (!asks(id, game.map(Game::size).orElse(0))) {
                        this.later(p, () -> {
                            this.plugin.hub().join(p, id, (String)null);
                        });
                    } else {
                        Bukkit.getScheduler().runTask(this.plugin, (Runnable)(() -> {
                            this.openModes(p, id);
                        }));
                    }
                }
            }

        }
    }

    private void later(Player p, Runnable task) {
        Bukkit.getScheduler().runTask(this.plugin, (Runnable)(() -> {
            p.closeInventory();
            task.run();
        }));
    }
}
