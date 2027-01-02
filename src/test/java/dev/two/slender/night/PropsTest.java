package dev.two.slender.night;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.two.slender.night.items.ItemType;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.junit.jupiter.api.Test;

/** Con qué pinta sale cada cosa en cada noche. */
class PropsTest {
    private static final Props H = Props.of(NightStory.HOGWARTS);
    private static final Props I = Props.of(NightStory.INSTITUTO);

    /** Las de Hogwarts, las de siempre. */
    @Test
    void hogwartsKeepsItsOwn() {
        assertEquals(Map.of(ItemType.VARITA, Material.STICK, ItemType.MAPA, Material.MAP, ItemType.CHOCOLATE, Material.COOKIE, ItemType.POLVO, Material.GUNPOWDER,
                ItemType.CAPA, Material.PHANTOM_MEMBRANE, ItemType.POCION, Material.POTION), H.icons());
        assertEquals(Material.PAPER, H.card());
        assertEquals("Cromo de rana de chocolate", H.cardName());
        assertEquals(Material.SLIME_BALL, H.treat());
        assertEquals(Material.LEATHER_HELMET, H.stand());
        assertEquals(List.of("red_wool", "green_wool", "blue_wool", "yellow_wool"), H.candleBases());
        assertEquals("campfire[lit=false]", H.candle());
        assertEquals(new Props.Light(Material.GOLD_NUGGET, Particle.WAX_ON, "ENTITY_BEE_LOOP", 2.0), H.light());
        assertEquals(List.of(Particle.LARGE_SMOKE, Particle.SQUID_INK), H.cloud());
        assertEquals("", H.pet());
    }

    /** En la barra se distinguen de un vistazo, entre sí y de lo que ya lleva cualquiera. */
    @Test
    void theInstituteHasDifferentOnes() {
        assertEquals(EnumSet.allOf(ItemType.class), I.icons().keySet());
        assertEquals(6, Set.copyOf(I.icons().values()).size());
        for (Material m : List.of(Material.BLAZE_ROD, Material.COPPER_INGOT, Material.PAPER, Material.PLAYER_HEAD, Material.GRAY_DYE, Material.NETHER_STAR, Material.CHEST)) {
            assertTrue(!I.icons().containsValue(m) && I.card() != m && I.treat() != m && I.light().item() != m, m + " ya es otra cosa");
        }
        for (ItemType t : ItemType.values()) {
            assertTrue(t == ItemType.MAPA || I.icons().get(t) != H.icons().get(t), t + " sale como en Hogwarts");
        }
        assertEquals("Foto de la orla", I.cardName());
        assertEquals("Lúa", I.pet());
        assertNotEquals(H.candle(), I.candle());
        assertNotEquals(H.light(), I.light());
    }

    /** Lo que se enciende con la mano tiene que tener mecha, y estar apagado al empezar. */
    @Test
    void theCandlesStartOut() {
        for (Props p : List.of(H, I)) {
            assertTrue(p.candle().endsWith("lit=false]"), p.candle());
        }
    }

    @Test
    void theirSoundsExistInTheGame() {
        for (Props p : List.of(H, I)) {
            assertEquals(EnumSet.allOf(ItemType.class), p.sounds().keySet());
            p.sounds().values().forEach(s -> assertDoesNotThrow(() -> Sound.class.getField(s), s));
            assertDoesNotThrow(() -> Sound.class.getField(p.light().hum()), p.light().hum());
        }
    }
}
