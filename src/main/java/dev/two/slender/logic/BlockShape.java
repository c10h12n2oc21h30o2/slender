package dev.two.slender.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Cómo estorba una celda a quien anda: desde dónde y hasta dónde la llena (en 1/16 de bloque), si se trepa, si corta
 * el paso y si tiene agua. Las mismas formas que tools/hogwarts/hogwarts/reach.py, más el agua, por la que se nada
 * (1.16). Todo cabe en un int. Puro.
 */
public final class BlockShape {
    private static final int CLIMB = 1 << 10;
    private static final int BLOCKS = 1 << 11;
    private static final int WET = 1 << 12;

    public static final int EMPTY = make(0, 0);
    private static final int FULL = make(0, 16);
    private static final int TALL = make(0, 24);
    private static final int WATER = EMPTY | CLIMB | WET;

    private static final Set<String> WATERS = Set.of("water", "bubble_column", "seagrass", "tall_seagrass", "kelp",
            "kelp_plant");
    private static final Set<String> NOTHING = Set.of(("air cave_air void_air torch wall_torch soul_torch "
            + "soul_wall_torch redstone_torch redstone_wall_torch redstone_wire tripwire tripwire_hook lever fire "
            + "soul_fire cobweb short_grass grass tall_grass fern large_fern dead_bush sugar_cane sweet_berry_bush "
            + "rail powered_rail detector_rail activator_rail nether_portal end_portal light lily_pad crimson_roots "
            + "warped_roots nether_sprouts wheat carrots potatoes beetroots melon_stem pumpkin_stem "
            + "attached_melon_stem attached_pumpkin_stem nether_wart bamboo_sapling poppy dandelion blue_orchid "
            + "allium azure_bluet oxeye_daisy cornflower lily_of_the_valley wither_rose sunflower lilac rose_bush "
            + "peony brown_mushroom red_mushroom crimson_fungus warped_fungus structure_void leaf_litter wildflowers "
            + "pink_petals bush firefly_bush short_dry_grass tall_dry_grass cactus_flower hanging_roots "
            + "pale_hanging_moss spore_blossom glow_lichen sculk_vein resin_clump torchflower pitcher_plant "
            + "powder_snow frogspawn closed_eyeblossom open_eyeblossom vine twisting_vines twisting_vines_plant "
            + "weeping_vines weeping_vines_plant cave_vines cave_vines_plant").split(" "));
    private static final String[] NOTHING_SUFFIX = {"_sign", "_banner", "_button", "_pressure_plate", "_sapling",
            "_coral", "_coral_fan", "_tulip", "_wall_fan", "_torch"};
    private static final Map<String, Integer> LOW = Map.ofEntries(Map.entry("flower_pot", 6), Map.entry("cake", 8),
            Map.entry("campfire", 7), Map.entry("soul_campfire", 7), Map.entry("stonecutter", 9),
            Map.entry("daylight_detector", 6), Map.entry("chest", 14), Map.entry("trapped_chest", 14),
            Map.entry("ender_chest", 14), Map.entry("enchanting_table", 12), Map.entry("end_portal_frame", 13),
            Map.entry("brewing_stand", 14), Map.entry("conduit", 11), Map.entry("sea_pickle", 6),
            Map.entry("turtle_egg", 7), Map.entry("farmland", 15), Map.entry("dirt_path", 15),
            Map.entry("soul_sand", 14), Map.entry("mud", 14), Map.entry("honey_block", 15), Map.entry("lectern", 14),
            Map.entry("repeater", 2), Map.entry("comparator", 2));

    private BlockShape() {
    }

    private static int make(int lo, int hi) {
        return lo | hi << 5 | BLOCKS;
    }

    public static int lo(int shape) {
        return shape & 31;
    }

    public static int hi(int shape) {
        return shape >> 5 & 31;
    }

    public static boolean climbable(int shape) {
        return (shape & CLIMB) != 0;
    }

    public static boolean blocks(int shape) {
        return (shape & BLOCKS) != 0;
    }

    public static boolean wet(int shape) {
        return (shape & WET) != 0;
    }

    /** Lo mismo, pero trepable (una trampilla abierta encima de una escalera). */
    static int asLadder(int shape) {
        return shape & ~BLOCKS | CLIMB;
    }

    /** @param state como lo da BlockData#getAsString: "minecraft:oak_slab[type=top,waterlogged=false]" */
    public static int of(String state) {
        int cut = state.indexOf('[');
        String name = cut < 0 ? state : state.substring(0, cut);
        name = name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
        Map<String, String> props = new HashMap<>();
        if (cut >= 0) {
            for (String pair : state.substring(cut + 1, state.length() - 1).split(",")) {
                int eq = pair.indexOf('=');
                if (eq > 0) {
                    props.put(pair.substring(0, eq), pair.substring(eq + 1));
                }
            }
        }
        if (WATERS.contains(name)) {
            return WATER;
        }
        int shape = dry(name, props);
        return "true".equals(props.get("waterlogged")) ? shape | CLIMB | WET : shape;
    }

    private static int dry(String name, Map<String, String> props) {
        boolean open = "true".equals(props.get("open"));
        if (name.equals("ladder") || name.equals("scaffolding")) {
            return EMPTY | CLIMB;
        }
        if (NOTHING.contains(name)) {
            return EMPTY;
        }
        for (String suffix : NOTHING_SUFFIX) {
            if (name.endsWith(suffix)) {
                return EMPTY;
            }
        }
        if (name.endsWith("_fence") || name.endsWith("_wall")) {
            return TALL;
        }
        if (name.endsWith("_fence_gate")) {
            return open ? EMPTY : TALL;
        }
        if (name.endsWith("_door")) {
            return name.equals("iron_door") && !open ? FULL : EMPTY;
        }
        if (name.endsWith("_trapdoor")) {
            boolean iron = name.equals("iron_trapdoor");   // las demás se abren con clic: se pisan, pero no cortan
            if (open) {
                return iron ? EMPTY : 0;
            }
            int part = "top".equals(props.get("half")) ? make(13, 16) : make(0, 3);
            return iron ? part : part & ~BLOCKS;
        }
        if (name.endsWith("_slab")) {
            String type = props.getOrDefault("type", "bottom");
            return type.equals("bottom") ? make(0, 8) : type.equals("top") ? make(8, 16) : FULL;
        }
        if (name.endsWith("_carpet")) {
            return make(0, 1);
        }
        if (name.equals("snow")) {
            int layers = Integer.parseInt(props.getOrDefault("layers", "1"));
            return layers < 2 ? EMPTY : make(0, 2 * (layers - 1));
        }
        if (name.endsWith("_bed")) {
            return make(0, 9);
        }
        if ((name.endsWith("_head") || name.endsWith("_skull")) && !name.equals("piston_head")) {
            return name.contains("_wall_") ? make(4, 12) : make(0, 8);
        }
        if (name.endsWith("candle")) {
            return make(0, 6);
        }
        if (name.endsWith("lantern") && !name.equals("sea_lantern") && !name.equals("jack_o_lantern")) {
            return "true".equals(props.get("hanging")) ? make(1, 10) : make(0, 9);
        }
        Integer low = LOW.get(name);
        return low != null ? make(0, low) : FULL;
    }
}
