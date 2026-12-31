package dev.two.slender.world;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.World.Environment;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;

public final class WorldSetup {
    private WorldSetup() {
    }

    public static World ensure(Plugin plugin, String name) {
        World world = Bukkit.getWorld(name);
        if (world == null) {
            plugin.getLogger().info("Creando el mundo vacío '" + name + "'…");
            world = (new WorldCreator(name)).generator((ChunkGenerator)(new VoidGenerator())).environment(Environment.NORMAL).generateStructures(false).createWorld();
        }

        if (world != null) {
            applyRules(world);
        }

        return world;
    }

    public static void applyRules(World world) {
        world.setGameRule(GameRules.ADVANCE_TIME, false);
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        world.setGameRule(GameRules.SPAWN_MOBS, false);
        world.setGameRule(GameRules.SPAWN_MONSTERS, false);
        world.setGameRule(GameRules.SPAWN_PHANTOMS, false);
        world.setGameRule(GameRules.SPAWN_PATROLS, false);
        world.setGameRule(GameRules.SPAWN_WANDERING_TRADERS, false);
        world.setGameRule(GameRules.SPAWN_WARDENS, false);
        world.setGameRule(GameRules.FALL_DAMAGE, false);
        world.setGameRule(GameRules.FIRE_DAMAGE, false);
        world.setGameRule(GameRules.MOB_GRIEFING, false);
        world.setGameRule(GameRules.KEEP_INVENTORY, true);
        world.setGameRule(GameRules.IMMEDIATE_RESPAWN, true);
        world.setGameRule(GameRules.SHOW_ADVANCEMENT_MESSAGES, false);
        world.setGameRule(GameRules.SHOW_DEATH_MESSAGES, false);
        world.setGameRule(GameRules.LOCATOR_BAR, false);
        world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
        world.setDifficulty(Difficulty.EASY);
        world.setTime(18000L);
        world.setStorm(false);
        world.setThundering(false);
    }
}
