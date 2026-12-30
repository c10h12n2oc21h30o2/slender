package dev.two.slender.logic;

import java.util.HashMap;
import java.util.Map;

/**
 * Lo fuerte que llega cada sonido (1.17). El juego los trae a volúmenes muy distintos: entre una campana y una gota hay
 * 40 dB, y la mitad de los ruidos de los mapas no se oía. Puro.
 */
public final class Loudness {
    /** Lo más flojo que se distingue con la ambientación de fondo (dB). */
    public static final double FLOOR = -36;
    /** Hasta dónde llega un sonido a volumen 1. */
    private static final double RANGE = 16;
    /** Medido en los archivos del juego: el medio segundo más fuerte de cada uno, en dB (0 = lo máximo). */
    private static final Map<String, Double> LEVELS = read("""
            BLOCK_BELL_USE -7.4 ENTITY_BAT_AMBIENT -9.6 ENTITY_MINECART_RIDING -10.5 ENTITY_LIGHTNING_BOLT_THUNDER -11.6
            ENTITY_WOLF_GROWL -12.5 AMBIENT_CAVE -14.6 ENTITY_COW_AMBIENT -15.4 ENTITY_CHICKEN_HURT -17.4
            ENTITY_BAT_TAKEOFF -18.6 ENTITY_GHAST_AMBIENT -19.7 ENTITY_ENDER_DRAGON_FLAP -20.1 BLOCK_BREWING_STAND_BREW -20.3
            ENTITY_ZOMBIE_VILLAGER_AMBIENT -20.5 ENTITY_CHICKEN_EGG -20.9 BLOCK_SCULK_SENSOR_CLICKING -21.0
            BLOCK_IRON_TRAPDOOR_CLOSE -21.1 BLOCK_WOODEN_DOOR_CLOSE -21.2 BLOCK_IRON_DOOR_CLOSE -21.2
            BLOCK_FIRE_EXTINGUISH -22.1 BLOCK_BELL_RESONATE -22.2 BLOCK_NOTE_BLOCK_HARP -22.3 ENTITY_SLIME_JUMP -24.3
            ENTITY_PLAYER_BREATH -24.3 BLOCK_WOODEN_DOOR_OPEN -25.9 WEATHER_RAIN -26.3 ENTITY_DOLPHIN_SWIM -26.4
            BLOCK_BEACON_AMBIENT -26.8 BLOCK_BAMBOO_STEP -27.0 ENTITY_FOX_SCREECH -27.6 BLOCK_WOOD_STEP -28.0
            ITEM_ELYTRA_FLYING -28.1 ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM -28.5 BLOCK_ROOTS_STEP -28.9 ITEM_ARMOR_EQUIP_CHAIN -29.3
            BLOCK_NOTE_BLOCK_CHIME -29.4 BLOCK_CHAIN_PLACE -29.5 BLOCK_CHAIN_STEP -29.5 ENTITY_CREAKING_AMBIENT -30.2
            BLOCK_FIRE_AMBIENT -31.7 ITEM_BOOK_PAGE_TURN -32.2 ENTITY_PHANTOM_FLAP -33.1 ENTITY_VEX_AMBIENT -34.5
            ENTITY_FROG_AMBIENT -35.5 BLOCK_CAMPFIRE_CRACKLE -40.0 BLOCK_WATER_AMBIENT -41.5 BLOCK_CANDLE_EXTINGUISH -42.9
            ENTITY_PARROT_FLY -43.7 BLOCK_GRASS_STEP -44.1 AMBIENT_SOUL_SAND_VALLEY_ADDITIONS -48.5
            BLOCK_POINTED_DRIPSTONE_DRIP_WATER -48.9 BLOCK_PALE_HANGING_MOSS_IDLE -49.7
            BLOCK_NETHER_WOOD_STEP -23.2 BLOCK_CHERRY_WOOD_STEP -25.2 BLOCK_NETHERITE_BLOCK_STEP -25.4 BLOCK_WOOL_STEP -27.1
            BLOCK_SAND_STEP -27.2 BLOCK_ROOTED_DIRT_STEP -27.5 BLOCK_TUFF_BRICKS_STEP -28.3 BLOCK_DEEPSLATE_BRICKS_STEP -29.5
            BLOCK_GRAVEL_STEP -30.9
            """);
    /** A estos no los levanta ni el volumen máximo: suena otro parecido. */
    private static final Map<String, String> LOUDER = Map.of(
            "BLOCK_CAMPFIRE_CRACKLE", "BLOCK_FIRE_AMBIENT", "BLOCK_WATER_AMBIENT", "ENTITY_DOLPHIN_SWIM",
            "BLOCK_CANDLE_EXTINGUISH", "BLOCK_FIRE_EXTINGUISH", "ENTITY_PARROT_FLY", "ENTITY_ENDER_DRAGON_FLAP",
            "BLOCK_GRASS_STEP", "BLOCK_ROOTS_STEP", "AMBIENT_SOUL_SAND_VALLEY_ADDITIONS", "ENTITY_VEX_AMBIENT",
            "BLOCK_POINTED_DRIPSTONE_DRIP_WATER", "ENTITY_CHICKEN_EGG", "BLOCK_PALE_HANGING_MOSS_IDLE", "ENTITY_CREAKING_AMBIENT");

    /** Los pasos de otro: a menos de esto, en según qué suelo no se oyen. */
    private static final double STEPS = -29;

    private Loudness() {
    }

    /** Qué sonido poner, a qué volumen y a cuántos bloques del jugador. */
    public record Placing(String sound, double volume, double blocks) {
    }

    public static boolean known(String sound) {
        return LEVELS.containsKey(sound);
    }

    public static double of(String sound) {
        return LEVELS.get(sound);
    }

    /** A cuántos dB llega a quien está a esos bloques. */
    public static double reach(double level, double volume, double blocks) {
        return level + 20 * Math.log10(Math.min(1, volume) * (1 - blocks / (RANGE * Math.max(1, volume))));
    }

    /** El volumen con el que llega a esos dB desde esa distancia (como mucho, 1). */
    public static double volume(double level, double wanted, double blocks) {
        return Math.min(1, Math.pow(10, (wanted - level) / 20) / (1 - blocks / RANGE));
    }

    /** Los pasos de otro en ese suelo: los de hierba, piedra o nieve apenas suenan, así que pisa uno parecido. */
    public static Placing step(String floor) {
        String name = switch (floor) {
            case "BLOCK_GRASS_STEP", "BLOCK_WET_GRASS_STEP", "BLOCK_MOSS_STEP", "BLOCK_MOSS_CARPET_STEP" -> "BLOCK_ROOTED_DIRT_STEP";
            case "BLOCK_STONE_STEP", "BLOCK_TUFF_STEP", "BLOCK_CALCITE_STEP", "BLOCK_GLASS_STEP" -> "BLOCK_TUFF_BRICKS_STEP";
            case "BLOCK_DEEPSLATE_STEP", "BLOCK_POLISHED_DEEPSLATE_STEP" -> "BLOCK_DEEPSLATE_BRICKS_STEP";
            case "BLOCK_METAL_STEP", "BLOCK_IRON_STEP", "BLOCK_COPPER_STEP" -> "BLOCK_NETHERITE_BLOCK_STEP";
            case "BLOCK_SNOW_STEP", "BLOCK_POWDER_SNOW_STEP" -> "BLOCK_GRAVEL_STEP";
            default -> floor;
        };
        return new Placing(name, known(name) ? volume(of(name), STEPS, 0) : 1, 0);
    }

    /** Tal cual si se oye; si no, lo justo para que se oiga: más volumen, más cerca u otro sonido parecido. */
    public static Placing audible(String sound, double volume, double blocks) {
        String name = LOUDER.getOrDefault(sound, sound);
        if (!known(name) || name.equals(sound) && reach(of(name), volume, blocks) >= FLOOR) {
            return new Placing(sound, volume, blocks);
        }
        // hasta dónde se puede alejar sin perderlo, aun a todo volumen
        double far = Math.max(0, RANGE * (1 - Math.pow(10, (FLOOR - of(name)) / 20)));
        double at = Math.min(blocks, far);
        return new Placing(name, volume(of(name), FLOOR, at), at);
    }

    private static Map<String, Double> read(String table) {
        Map<String, Double> out = new HashMap<>();
        String[] words = table.trim().split("\\s+");
        for (int i = 0; i < words.length; i += 2) {
            out.put(words[i], Double.valueOf(words[i + 1]));
        }
        return out;
    }
}
