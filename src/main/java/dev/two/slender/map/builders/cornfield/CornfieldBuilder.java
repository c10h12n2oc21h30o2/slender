package dev.two.slender.map.builders.cornfield;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.gen.Note;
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

public final class CornfieldBuilder implements MapBuilder {
    public String id() {
        return "maizal";
    }

    public String displayName() {
        return "Maizal";
    }

    public Material icon() {
        return Material.HAY_BLOCK;
    }

    public int radius() {
        return 92;
    }

    public ArenaMap build(Builder b, String world, long seed) {
        Heightmap heights = CornfieldLayout.terrain(seed);
        boolean[][] maze = CornfieldLayout.maze(seed);
        Noise noise = new Noise(seed ^ 24301L);
        List<int[]> poles = CornfieldLayout.poles(heights);
        TerrainPainter.paint(b, heights, (x, z, n) -> {
            return CornfieldNature.surface(b, heights, maze, x, z);
        });
        CornfieldNature.corn(b, heights, maze);
        CornfieldNature.plant(b, heights, noise, poles);
        List<BlockPos> gate = Decor.border(b, heights, 76);
        Decor.exitRoad(b, 76);
        CornfieldPlaces.build(b, heights, poles);
        int at = heights.at(CornfieldLayout.place("casa").x(), CornfieldLayout.place("casa").z());
        int y = heights.at(CornfieldLayout.place("granero").x(), CornfieldLayout.place("granero").z());
        PlanPainter.paint(b, CornfieldLayout.CASA, at, new FarmStyles.House(b));
        PlanPainter.paint(b, CornfieldLayout.GRANERO, y, new FarmStyles.Barn(b));
        CornfieldPlaces.roofs(b, heights);
        Decor.posts(b, heights, CornfieldLayout.POSTS, CornfieldLayout::place, 76);
        Decor.board(b, CornfieldLayout.PLACES, "GRANJA", "ROLDÁN");
        ArrayList<Note> out = new ArrayList<>(CornfieldLayout.NOTES);
        out.add(CornfieldLayout.HOUSE_SIGN);
        Decor.notes(b, heights, out, CornfieldLayout::place);
        List<PageSpot> pageSpots = Decor.pages(b, heights, CornfieldLayout.PAGES, CornfieldLayout::place);
        ArrayList<BlockPos> batterySpots = new ArrayList<>();
        int[][] batteriesout = CornfieldLayout.BATTERIES_OUT;
        int length = batteriesout.length;

        int n;
        int[] c;
        for(n = 0; n < length; ++n) {
            c = batteriesout[n];
            batterySpots.add(b.abs(c[0], heights.at(c[0], c[1]) + 1, c[1]));
        }

        batteriesout = CornfieldLayout.BATTERIES_CASA;
        length = batteriesout.length;

        for(n = 0; n < length; ++n) {
            c = batteriesout[n];
            batterySpots.add(b.abs(c[1], at + c[0] * CornfieldLayout.CASA.storey() + 1, c[2]));
        }

        batteriesout = CornfieldLayout.BATTERIES_GRANERO;
        length = batteriesout.length;

        for(n = 0; n < length; ++n) {
            c = batteriesout[n];
            batterySpots.add(b.abs(c[1], y + c[0] * CornfieldLayout.GRANERO.storey() + 1, c[2]));
        }

        ArrayList<Loc> spawns = new ArrayList<>();
        int[][] ints = CornfieldLayout.SPAWNS;
        n = ints.length;

        for(int i = 0; i < n; ++i) {
            int[] a = ints[i];
            spawns.add(b.loc((double)a[0], (double)(heights.at(a[0], a[1]) + 1), (double)a[1], 180.0F));
        }

        Ambience ambience = CornfieldLayout.ambience(heights).offset(b.ox, b.oy, b.oz);
        return new ArenaMap(this.id(), this.displayName(), world, b.abs(0, 0, 0), b.abs(-76, -8, -76), b.abs(76, 45, 86), spawns.get(0), spawns, pageSpots, batterySpots, gate, "minecraft:iron_bars[east=true,west=true]", b.abs(-3, 1, 79), b.abs(3, 4, 85), seed, ambience);
    }
}
