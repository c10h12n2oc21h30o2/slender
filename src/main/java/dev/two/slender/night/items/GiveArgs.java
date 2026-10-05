package dev.two.slender.night.items;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;

/** Argumentos de /slender noche dar &lt;jugador&gt; &lt;objeto&gt; [nivel] (para probar). Puro. */
public final class GiveArgs {
    private GiveArgs() {
    }

    /** Objeto sin tildes ni mayúsculas; nivel 1–3 (sin nivel, 2); los raros siempre nivel 1. */
    public static Optional<FoundItem> parse(String type, String level) {
        if (type == null) {
            return Optional.empty();
        }
        String k = Normalizer.normalize(type, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        ItemType t = null;
        for (ItemType it : ItemType.values()) {
            if (it.key().equals(k)) {
                t = it;
            }
        }
        if (t == null) {
            return Optional.empty();
        }
        int n = 2;
        if (level != null) {
            try {
                n = Integer.parseInt(level.trim());
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
            if (n < 1 || n > Loadout.MAX_ITEM) {
                return Optional.empty();
            }
        }
        return Optional.of(new FoundItem(t, t.rare() ? 1 : n));
    }
}
