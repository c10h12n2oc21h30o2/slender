package dev.two.slender.world;

import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

public final class VoidGenerator extends ChunkGenerator {
    public boolean shouldGenerateNoise() {
        return false;
    }

    public boolean shouldGenerateSurface() {
        return false;
    }

    public boolean shouldGenerateBedrock() {
        return false;
    }

    public boolean shouldGenerateCaves() {
        return false;
    }

    public boolean shouldGenerateDecorations() {
        return false;
    }

    public boolean shouldGenerateMobs() {
        return false;
    }

    public boolean shouldGenerateStructures() {
        return false;
    }

    public BiomeProvider getDefaultBiomeProvider(WorldInfo world) {
        return new BiomeProvider() {

            public Biome getBiome(WorldInfo worldInfo, int n, int n2, int n3) {
                return Biome.PALE_GARDEN;
            }

            public List<Biome> getBiomes(WorldInfo worldInfo) {
                return List.of(Biome.PALE_GARDEN);
            }
        };
    }

    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 0.5, 65.0, 0.5);
    }
}
