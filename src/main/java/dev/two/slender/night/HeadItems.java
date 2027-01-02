package dev.two.slender.night;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Cabezas de los caídos y lo que se junta en la misión de las cartas: cromos de ranas de chocolate o fotos de la orla. */
public final class HeadItems {
    public static final String KEY = "head";
    public static final String CARD_KEY = "cromo";
    public static final String CARD_NAME = "Cromo de rana de chocolate";
    private static final NamespacedKey HEAD = new NamespacedKey("slender", KEY);
    private static final NamespacedKey CARD = new NamespacedKey("slender", CARD_KEY);

    private HeadItems() {
    }

    public static String displayName(String player) {
        return "Cabeza de " + player;
    }

    public static ItemStack make(Player owner) {
        ItemStack it = ItemStack.of(Material.PLAYER_HEAD);
        it.editMeta(m -> {
            m.displayName(Component.text(displayName(owner.getName()), NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
            m.getPersistentDataContainer().set(HEAD, PersistentDataType.STRING, owner.getUniqueId().toString());
        });
        // lo último: el perfil va al objeto y no a su meta, que le preguntaría a Mojang por la skin que no hay
        it.setData(DataComponentTypes.PROFILE, ResolvableProfile.resolvableProfile(owner.getPlayerProfile()));
        return it;
    }

    public static Optional<UUID> ownerOf(ItemStack it) {
        if (it == null || !it.hasItemMeta()) {
            return Optional.empty();
        }
        String s = it.getItemMeta().getPersistentDataContainer().get(HEAD, PersistentDataType.STRING);
        return s == null ? Optional.empty() : Optional.of(UUID.fromString(s));
    }

    public static ItemStack card(Props props) {
        ItemStack it = new ItemStack(props.card());
        it.editMeta(m -> {
            m.displayName(Component.text(props.cardName(), NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
            m.getPersistentDataContainer().set(CARD, PersistentDataType.BYTE, (byte) 1);
        });
        return it;
    }

    public static boolean isCard(ItemStack it) {
        return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(CARD, PersistentDataType.BYTE);
    }

    /** Una cabeza o un cromo (etiqueta de la noche) que intenta coger alguien que no juega la fase: no. */
    public static boolean blockedForOutsider(java.util.Set<String> entityTags) {
        return entityTags.contains(NightPowers.TAG);
    }
}
