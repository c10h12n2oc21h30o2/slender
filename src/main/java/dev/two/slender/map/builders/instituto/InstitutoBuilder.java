package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.gen.Note;
import dev.two.slender.logic.Heightmap;
import dev.two.slender.map.Ambience;
import dev.two.slender.map.ArenaMap;
import dev.two.slender.map.Builder;
import dev.two.slender.map.Loc;
import dev.two.slender.map.MapBuilder;
import dev.two.slender.map.gen.Decor;
import dev.two.slender.map.schem.Schematic;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

public final class InstitutoBuilder implements MapBuilder {
    public String id() {
        return "instituto";
    }

    public String displayName() {
        return "Instituto";
    }

    public Material icon() {
        return Material.BELL;
    }

    public int radius() {
        return 232;
    }

    public ArenaMap build(Builder b, String world, long seed) {
        Builder shifted = b.shifted(-200, -1, -218);
        Schematic resource = Campus.paint(shifted, Campus.plans());
        List<BlockPos> gate = InstitutoPlaces.gate(shifted);
        Heightmap ground = InstitutoLayout.ground();
        Decor.posts(shifted, ground, InstitutoLayout.POSTS, InstitutoLayout::place, 19, 432);
        Decor.board(shifted, InstitutoLayout.BOARD[0], 1, InstitutoLayout.BOARD[1], InstitutoLayout.PLACES, "IES LAGOA", "DE ANTELA");
        ArrayList<Note> out = new ArrayList<>(InstitutoLayout.NOTES);
        out.addAll(InstitutoLayout.signs());
        Decor.notes(shifted, ground, out, InstitutoLayout::place);
        List<PageSpot> pageSpots = Decor.pages(shifted, ground, InstitutoLayout.PAGES, InstitutoLayout::place);
        ArrayList<BlockPos> batterySpots = new ArrayList<>();
        int[][] batteriesout = InstitutoLayout.BATTERIES_OUT;
        int length = batteriesout.length;

        int n;
        int[] c;
        for(n = 0; n < length; ++n) {
            c = batteriesout[n];
            batterySpots.add(shifted.abs(c[0], 2, c[1]));
        }

        batteriesout = InstitutoLayout.BATTERIES_IN;
        length = batteriesout.length;

        for(n = 0; n < length; ++n) {
            c = batteriesout[n];
            batterySpots.add(shifted.abs(c[1], 1 + c[0] * 5 + 1, c[2]));
        }

        ArrayList<Loc> spawns = new ArrayList<>();
        int[][] ints = InstitutoLayout.SPAWNS;
        n = ints.length;

        for(int i = 0; i < n; ++i) {
            int[] a = ints[i];
            spawns.add(shifted.loc((double)a[0], 2.0, (double)a[1], 0.0F));
        }

        Ambience ambience = InstitutoLayout.ambience(resource).offset(shifted.ox, shifted.oy, shifted.oz);
        return new ArenaMap(this.id(), this.displayName(), world, b.abs(0, 0, 0), shifted.abs(InstitutoLayout.BOUNDS[0], InstitutoLayout.LOWEST, InstitutoLayout.BOUNDS[1]), shifted.abs(InstitutoLayout.BOUNDS[2], 40, InstitutoLayout.BOUNDS[3]), spawns.get(0), spawns, pageSpots, batterySpots, gate, "minecraft:red_concrete", shifted.abs(InstitutoLayout.EXIT[0], 2, InstitutoLayout.EXIT[1]), shifted.abs(InstitutoLayout.EXIT[2], 5, InstitutoLayout.EXIT[3]), seed, ambience);
    }
}
