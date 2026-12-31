package dev.two.slender.map.builders.asylum;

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
import dev.two.slender.map.gen.PlanPainter;
import dev.two.slender.map.gen.TerrainPainter;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

public final class AsylumBuilder implements MapBuilder {
    public String id() {
        return "sanatorio";
    }

    public String displayName() {
        return "Sanatorio";
    }

    public Material icon() {
        return Material.IRON_BARS;
    }

    public int radius() {
        return 92;
    }

    public ArenaMap build(Builder b, String world, long seed) {
        Heightmap heights = AsylumLayout.terrain(seed);
        Noise noise = new Noise(seed ^ 24301L);
        TerrainPainter.paint(b, heights, (x, z, n) -> {
            return AsylumNature.surface(b, heights, noise, x, z);
        });
        AsylumNature.plant(b, heights, noise);
        List<BlockPos> gate = Decor.border(b, heights, 76);
        Decor.exitRoad(b, 76);
        AsylumPlaces.grounds(b);
        PlanPainter.paint(b, AsylumLayout.PLAN, 8, new AsylumStyle(b));
        AsylumPlaces.tower(b);
        Decor.posts(b, heights, AsylumLayout.POSTS, AsylumLayout::place, 76);
        Decor.board(b, AsylumLayout.PLACES, "SANATORIO DE", "VALDEMORA");
        Decor.notes(b, heights, AsylumLayout.NOTES, AsylumLayout::place);
        Decor.notes(b, heights, AsylumLayout.SIGNS, AsylumLayout::place);
        List<PageSpot> pageSpots = Decor.pages(b, heights, AsylumLayout.PAGES, AsylumLayout::place);
        ArrayList<BlockPos> batterySpots = new ArrayList<>();
        int[][] batteriesout = AsylumLayout.BATTERIES_OUT;
        int length = batteriesout.length;

        int n;
        int[] c;
        for(n = 0; n < length; ++n) {
            c = batteriesout[n];
            batterySpots.add(b.abs(c[0], heights.at(c[0], c[1]) + 1, c[1]));
        }

        batteriesout = AsylumLayout.BATTERIES_IN;
        length = batteriesout.length;

        for(n = 0; n < length; ++n) {
            c = batteriesout[n];
            batterySpots.add(b.abs(c[1], 8 + c[0] * 5 + 1, c[2]));
        }

        ArrayList<Loc> spawns = new ArrayList<>();
        int[][] ints = AsylumLayout.SPAWNS;
        n = ints.length;

        for(int i = 0; i < n; ++i) {
            int[] a = ints[i];
            spawns.add(b.loc((double)a[0], (double)(heights.at(a[0], a[1]) + 1), (double)a[1], 180.0F));
        }

        Ambience ambience = AsylumLayout.ambience(heights).offset(b.ox, b.oy, b.oz);
        return new ArenaMap(this.id(), this.displayName(), world, b.abs(0, 0, 0), b.abs(-76, -8, -76), b.abs(76, 45, 86), spawns.get(0), spawns, pageSpots, batterySpots, gate, "minecraft:iron_bars[east=true,west=true]", b.abs(-3, 1, 79), b.abs(3, 4, 85), seed, ambience);
    }
}
