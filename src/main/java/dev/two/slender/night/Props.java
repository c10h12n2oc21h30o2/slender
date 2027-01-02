package dev.two.slender.night;

import dev.two.slender.night.items.ItemType;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.Particle;

/**
 * Con qué pinta sale cada cosa en cada noche. Las reglas y los números son los mismos en todas ({@link NightStory}), y los nombres van en los
 * textos; aquí, los iconos, los ruidos y los bloques. Los sonidos, por su nombre en {@code org.bukkit.Sound}. Puro.
 *
 * @param icons       cada objeto, en la barra
 * @param sounds      cómo suena al usarlo
 * @param cloud       de qué está hecha la nube que tapa
 * @param card        lo que se junta en la misión de las cartas, y su nombre
 * @param treat       la recompensa de una carga más
 * @param stand       lo que flota sobre el atril de la sala
 * @param candleBases sobre qué va lo que hay que encender: uno por fase
 * @param candle      lo que hay que encender, apagado
 * @param pet         cómo se llama el animal que hay que encontrar; vacío si no lo lleva puesto
 * @param light       la luz que se escapa
 */
public record Props(Map<ItemType, Material> icons, Map<ItemType, String> sounds, List<Particle> cloud, Material card, String cardName, Material treat,
                    Material stand, List<String> candleBases, String candle, String pet, Light light) {
    /** Lo que se ve, el rastro que deja y cómo zumba. */
    public record Light(Material item, Particle trail, String hum, double pitch) {
    }

    static final Props HOGWARTS = new Props(
            Map.of(ItemType.VARITA, Material.STICK, ItemType.MAPA, Material.MAP, ItemType.CHOCOLATE, Material.COOKIE, ItemType.POLVO, Material.GUNPOWDER,
                    ItemType.CAPA, Material.PHANTOM_MEMBRANE, ItemType.POCION, Material.POTION),
            Map.of(ItemType.VARITA, "ENTITY_ILLUSIONER_CAST_SPELL", ItemType.MAPA, "ITEM_BOOK_PAGE_TURN", ItemType.CHOCOLATE, "ENTITY_GENERIC_EAT",
                    ItemType.POLVO, "ENTITY_SQUID_SQUIRT", ItemType.CAPA, "ITEM_ARMOR_EQUIP_ELYTRA", ItemType.POCION, "ENTITY_WITCH_DRINK"),
            List.of(Particle.LARGE_SMOKE, Particle.SQUID_INK), Material.PAPER, HeadItems.CARD_NAME, Material.SLIME_BALL, Material.LEATHER_HELMET,
            List.of("red_wool", "green_wool", "blue_wool", "yellow_wool"), "campfire[lit=false]", "",
            new Light(Material.GOLD_NUGGET, Particle.WAX_ON, "ENTITY_BEE_LOOP", 2.0));

    static final Props INSTITUTO = new Props(
            Map.of(ItemType.VARITA, Material.LANTERN, ItemType.MAPA, Material.MAP, ItemType.CHOCOLATE, Material.HONEY_BOTTLE, ItemType.POLVO, Material.RED_CANDLE,
                    ItemType.CAPA, Material.LIGHT_BLUE_CARPET, ItemType.POCION, Material.WHITE_CONCRETE),
            Map.of(ItemType.VARITA, "BLOCK_COPPER_BULB_TURN_ON", ItemType.MAPA, "ITEM_BOOK_PAGE_TURN", ItemType.CHOCOLATE, "ENTITY_GENERIC_DRINK",
                    ItemType.POLVO, "BLOCK_FIRE_EXTINGUISH", ItemType.CAPA, "ITEM_ARMOR_EQUIP_LEATHER", ItemType.POCION, "ITEM_ARMOR_EQUIP_GENERIC"),
            List.of(Particle.CLOUD, Particle.WHITE_SMOKE), Material.PAINTING, "Foto de la orla", Material.BREAD, Material.TRIPWIRE_HOOK,
            List.of("chiseled_stone_bricks"), "white_candle[candles=4,lit=false]", "Lúa",
            new Light(Material.HEART_OF_THE_SEA, Particle.SOUL_FIRE_FLAME, "BLOCK_AMETHYST_BLOCK_RESONATE", 0.7));

    public static Props of(NightStory story) {
        return story == NightStory.INSTITUTO ? INSTITUTO : HOGWARTS;
    }

    public Material icon(ItemType t) {
        return this.icons.get(t);
    }

    public String sound(ItemType t) {
        return this.sounds.get(t);
    }

    /** Sobre qué va el que se enciende en la i-ésima fase de la misión. */
    public String candleBase(int i) {
        return this.candleBases.get(Math.max(0, i) % this.candleBases.size());
    }
}
