package dev.two.slender.game;

import dev.two.slender.logic.ClientKind;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Con qué cliente entra cada uno. */
final class Clients {
    private Clients() {
    }

    static ClientKind of(Player p) {
        return new ClientKind(Atmosphere.bedrock(p), protocol(p.getUniqueId()));
    }

    /** Se lo pregunta a ViaVersion, si está, sin depender de él. */
    private static int protocol(UUID id) {
        Plugin via = Bukkit.getPluginManager().getPlugin("ViaVersion");
        if (via == null || !via.isEnabled()) {
            return ClientKind.UNKNOWN;
        }
        try {
            ClassLoader theirs = via.getClass().getClassLoader();
            Object api = theirs.loadClass("com.viaversion.viaversion.api.Via").getMethod("getAPI").invoke(null);
            return (int) theirs.loadClass("com.viaversion.viaversion.api.ViaAPI").getMethod("getPlayerVersion", UUID.class).invoke(api, id);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return ClientKind.UNKNOWN;
        }
    }
}
