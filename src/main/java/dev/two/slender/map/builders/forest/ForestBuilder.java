package dev.two.slender.map.builders.forest;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.PageSpot;
import dev.two.slender.logic.Heightmap;
import dev.two.slender.logic.Noise;
import dev.two.slender.map.Ambience;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.Builder;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapBuilder;
import dev.two.slender.map.gen.Decor;
import dev.two.slender.map.gen.TerrainPainter;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

public final class ForestBuilder implements MapBuilder {
    private static final int R = 80;

    public String id() {
        return "bosque";
    }

    public String displayName() {
        return "Bosque";
    }

    public Material icon() {
        return Material.SPRUCE_SAPLING;
    }

    public int radius() {
        return 96;
    }

    public ArenaMap build(Builder b, String world, long seed) {
        Heightmap heights = ForestLayout.terrain(seed);
        Noise noise = new Noise(seed ^ 24301L);
        TerrainPainter.paint(b, heights, (x, z, n) -> {
            return ForestNature.surface(b, heights, noise, x, z);
        });
        ForestNature.plant(b, heights, noise);
        List<BlockPos> gate = Decor.border(b, heights, 80);
        Decor.exitRoad(b, 80);
        ForestPlaces.build(b, heights);
        Decor.posts(b, heights, ForestLayout.POSTS, ForestLayout::place, 80);
        Decor.board(b, ForestLayout.PLACES, "BOSQUE DE", "VALDEMORA");
        Decor.notes(b, heights, ForestLayout.NOTES, ForestLayout::place);
        List<PageSpot> pageSpots = Decor.pages(b, heights, ForestLayout.PAGES, ForestLayout::place);
        ArrayList<BlockPos> batterySpots = new ArrayList<>();
        int[][] batteries = ForestLayout.BATTERIES;
        int length = batteries.length;

        int n;
        for(n = 0; n < length; ++n) {
            int[] c = batteries[n];
            batterySpots.add(b.abs(c[0], heights.at(c[0], c[1]) + 1, c[1]));
        }

        ArrayList<Loc> spawns = new ArrayList<>();
        int[][] ints = ForestLayout.SPAWNS;
        n = ints.length;

        for(int i = 0; i < n; ++i) {
            int[] c = ints[i];
            spawns.add(b.loc((double)c[0], (double)(heights.at(c[0], c[1]) + 1), (double)c[1], 180.0F));
        }

        Ambience ambience = ForestLayout.ambience(heights).offset(b.ox, b.oy, b.oz);
        return new ArenaMap(this.id(), this.displayName(), world, b.abs(0, 0, 0), b.abs(-80, -8, -80), b.abs(80, 45, 90), spawns.get(0), spawns, pageSpots, batterySpots, gate, "minecraft:iron_bars[east=true,west=true]", b.abs(-3, 1, 83), b.abs(3, 4, 89), seed, ambience);
    }
}
