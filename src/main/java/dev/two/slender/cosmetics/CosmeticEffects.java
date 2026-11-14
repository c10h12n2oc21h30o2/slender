package dev.two.slender.cosmetics;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Cómo se ve cada efecto que se puede equipar. Solo partículas y sonidos de vanilla (se ven igual en Java y en Bedrock;
 * nada de Display entities). Un efecto que no se conoce no hace nada: el catálogo de TwoEconomy puede ir por delante.
 */
public final class CosmeticEffects {
    private CosmeticEffects() {
    }

    /** Lo que sabe pintar esta versión, por ranura (para la documentación y las pruebas). */
    public static final java.util.Map<String, java.util.List<String>> KNOWN = java.util.Map.of(
            "aura", java.util.List.of("niebla", "estatica", "almas", "cartografo"),
            "trail", java.util.List.of("ceniza", "paginas"),
            "entrance", java.util.List.of("campanada", "apagon"),
            "victory", java.util.List.of("luciernagas", "campanas"));

    public static void aura(Player p, String effect, int budget) {
        World w = p.getWorld();
        Location at = p.getLocation().add(0, 1.1, 0);
        int n = Math.max(1, budget);
        switch (effect) {
            case "niebla" -> w.spawnParticle(Particle.CLOUD, at, n, 0.45, 0.5, 0.45, 0.005);
            case "estatica" -> w.spawnParticle(Particle.ELECTRIC_SPARK, at, n, 0.4, 0.6, 0.4, 0.02);
            case "almas" -> w.spawnParticle(Particle.SOUL, at, Math.max(1, n / 2), 0.35, 0.4, 0.35, 0.01);
            case "cartografo" -> w.spawnParticle(Particle.ENCHANT, at.add(0, 0.6, 0), n + 2, 0.5, 0.4, 0.5, 0.4);
            default -> { }
        }
    }

    public static void trail(Player p, String effect, int budget) {
        World w = p.getWorld();
        Location at = p.getLocation().add(0, 0.15, 0);
        int n = Math.max(1, budget);
        switch (effect) {
            case "ceniza" -> w.spawnParticle(Particle.WHITE_ASH, at, n * 2, 0.25, 0.1, 0.25, 0.0);
            case "paginas" -> w.spawnParticle(Particle.ITEM, at.add(0, 0.2, 0), n, 0.2, 0.15, 0.2, 0.03,
                    new ItemStack(Material.PAPER));
            default -> { }
        }
    }

    public static void entrance(Player p, String effect) {
        World w = p.getWorld();
        Location at = p.getLocation().add(0, 1.0, 0);
        switch (effect) {
            case "campanada" -> {
                w.playSound(at, Sound.BLOCK_BELL_USE, SoundCategory.PLAYERS, 0.9f, 0.6f);
                w.spawnParticle(Particle.NOTE, at.add(0, 1.0, 0), 4, 0.4, 0.2, 0.4, 1.0);
            }
            case "apagon" -> {
                w.playSound(at, Sound.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.8f, 0.6f);
                w.spawnParticle(Particle.LARGE_SMOKE, at, 14, 0.4, 0.6, 0.4, 0.02);
            }
            default -> { }
        }
    }

    public static void victory(Player p, String effect) {
        World w = p.getWorld();
        Location at = p.getLocation().add(0, 1.2, 0);
        switch (effect) {
            case "luciernagas" -> {
                w.spawnParticle(Particle.END_ROD, at, 16, 0.8, 0.8, 0.8, 0.02);
                w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0f, 1.2f);
            }
            case "campanas" -> {
                w.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 20, 0.5, 0.8, 0.5, 0.25);
                w.playSound(at, Sound.BLOCK_BELL_RESONATE, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
            default -> { }
        }
    }
}
