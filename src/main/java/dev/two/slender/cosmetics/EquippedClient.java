package dev.two.slender.cosmetics;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * Pregunta a TwoEconomy qué cosméticos de Slender lleva equipados un jugador. TwoEconomy es el dueño de eso; aquí solo
 * se lee, por reflexión (sin enlazar sus clases ni depender de él) y con una caché corta. Si TwoEconomy no está, es otra
 * versión o falla, la respuesta es «nada»: nunca rompe el juego. Solo desde el hilo principal.
 */
public final class EquippedClient {
    public static final String GAME = "slender";
    public static final int API = 1;
    private static final long TTL_MS = 10_000L;
    private static final int MAX_SLOTS = 12;

    private record Cached(Map<String, String> slots, long at) {
    }

    private final Map<UUID, Cached> cache = new HashMap<>();

    public Map<String, String> of(UUID id) {
        long now = System.currentTimeMillis();
        Cached c = this.cache.get(id);
        if (c != null && now - c.at() < TTL_MS) {
            return c.slots();
        }
        Map<String, String> fresh = fetch(id);
        this.cache.put(id, new Cached(fresh, now));
        return fresh;
    }

    public void forget(UUID id) {
        this.cache.remove(id);
    }

    public void clear() {
        this.cache.clear();
    }

    private static Map<String, String> fetch(UUID id) {
        try {
            Plugin eco = Bukkit.getPluginManager().getPlugin("TwoEconomy");
            if (eco == null || !eco.isEnabled()) {
                return Map.of();
            }
            Object version = eco.getClass().getMethod("cosmeticsApiVersion").invoke(eco);
            if (!(version instanceof Number n) || n.intValue() != API) {
                return Map.of();
            }
            return validated(eco.getClass().getMethod("equippedCosmetics", UUID.class, String.class).invoke(eco, id, GAME));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return Map.of();
        }
    }

    /** Solo ranuras y efectos con forma razonable; cualquier otra cosa se descarta entera. Puro. */
    static Map<String, String> validated(Object raw) {
        if (!(raw instanceof Map<?, ?> map) || map.size() > MAX_SLOTS) {
            return Map.of();
        }
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : map.entrySet()) {
            if (!(e.getKey() instanceof String slot) || !(e.getValue() instanceof String effect)
                    || !slot.matches("[a-z_]{1,24}") || effect.isBlank() || effect.length() > 64) {
                return Map.of();
            }
            out.put(slot, effect);
        }
        return Map.copyOf(out);
    }
}
