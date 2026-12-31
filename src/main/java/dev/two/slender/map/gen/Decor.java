package dev.two.slender.map.gen;

import dev.two.slender.logic.Heightmap;
import dev.two.slender.logic.Signposts;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Builder;
import dev.two.slender.map.EditOps;
import dev.two.slender.map.PageSpot;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import org.bukkit.DyeColor;
import org.bukkit.Material;

public final class Decor {
    private Decor() {
    }

    public static void signpost(Builder b, int x, int y, int z, String facing, List<String> lines) {
        b.fill(x, y + 1, z, x, y + 3, z, "spruce_log");
        b.set(x, y + 4, z, "lantern[hanging=false]");
        BlockPos front = EditOps.front(new BlockPos(x, y + 2, z), facing);
        b.sign(front.x(), front.y(), front.z(), facing.toLowerCase(Locale.ROOT), DyeColor.WHITE, lines.toArray(new String[0]));
    }

    public static void note(Builder b, int x, int y, int z, String facing, List<String> lines, String color) {
        BlockPos front = EditOps.front(new BlockPos(x, y, z), opposite(facing));
        b.set(front.x(), front.y(), front.z(), color);
        b.sign(x, y, z, facing.toLowerCase(Locale.ROOT), DyeColor.LIGHT_GRAY, lines.toArray(new String[0]));
    }

    public static String opposite(String facing) {
        String text;
        switch (facing) {
            case "NORTH" -> text = "SOUTH";
            case "SOUTH" -> text = "NORTH";
            case "EAST" -> text = "WEST";
            case "WEST" -> text = "EAST";
            default -> throw new IllegalArgumentException("Cara no válida: " + facing);
        }

        return text;
    }

    public static List<BlockPos> border(Builder b, Heightmap heights, int margin) {
        for(int x = -margin; x <= margin; ++x) {
            column(b, heights, x, -margin, "spruce_fence[east=true,west=true]");
            if (Math.abs(x) > 2) {
                column(b, heights, x, margin, "spruce_fence[east=true,west=true]");
            }

            column(b, heights, -margin, x, "spruce_fence[north=true,south=true]");
            column(b, heights, margin, x, "spruce_fence[north=true,south=true]");
        }

        ArrayList<BlockPos> out = new ArrayList<>();

        for(int x = -2; x <= 2; ++x) {
            int y;
            for(y = 1; y <= 3; ++y) {
                b.set(x, y, margin, "iron_bars[east=true,west=true]");
                out.add(b.abs(x, y, margin));
            }

            for(y = 4; y <= 16; ++y) {
                b.set(x, y, margin, Material.BARRIER);
            }
        }

        return out;
    }

    private static void column(Builder b, Heightmap heights, int x, int z, String block) {
        int at = heights.at(x, z);
        b.set(x, at + 1, z, block);
        b.set(x, at + 2, z, block);

        for(int y = at + 3; y <= at + 16; ++y) {
            b.set(x, y, z, Material.BARRIER);
        }

    }

    public static void exitRoad(Builder b, int z) {
        int x;
        int y;
        for(x = z + 1; x <= z + 10; ++x) {
            for(y = -3; y <= 3; ++y) {
                b.set(y, 0, x, Material.GRAVEL);
            }

            for(y = 1; y <= 14; ++y) {
                b.set(-5, y, x, Material.BARRIER);
                b.set(5, y, x, Material.BARRIER);
            }
        }

        for(x = -5; x <= 5; ++x) {
            for(y = 1; y <= 14; ++y) {
                b.set(x, y, z + 11, Material.BARRIER);
            }
        }

        b.fill(0, 1, z + 9, 0, 2, z + 9, "spruce_fence");
        b.set(0, 3, z + 9, "lantern[hanging=false]");
    }

    public static void board(Builder b, List<Place> places, String title, String here) {
        board(b, 6, 0, 61, places, title, here);
    }

    public static void board(Builder b, int x, int y, int z, List<Place> places, String title, String here) {
        b.fill(x, y + 1, z, x, y + 3, z + 5, "dark_oak_planks");
        b.fill(x, y + 4, z + 2, x, y + 4, z + 3, "dark_oak_planks");
        b.sign(x - 1, y + 4, z + 2, "west", DyeColor.WHITE, title, here, "", "");
        b.sign(x - 1, y + 4, z + 3, "west", DyeColor.WHITE, "", "Lugares", "desde aquí", "");

        for(int i = 0; i < places.size() && i < 12; ++i) {
            Place place = places.get(i);
            int n = z + i % 6;
            int y2 = y + 3 - i / 6;
            int dx = place.x() - (x - 1);
            int dz = place.z() - n;
            int x2 = x - 1;
            DyeColor white = DyeColor.WHITE;
            String[] lines = new String[]{Signposts.line("WEST", place.name(), dx, dz), "", null, null};
            long distance = Math.round(Math.hypot((double)dx, (double)dz));
            lines[2] = "" + distance + " m";
            lines[3] = "";
            b.sign(x2, y2, n, "west", white, lines);
        }

    }

    public static void posts(Builder b, Heightmap heights, List<Post> posts, Function<String, Place> places, int y) {
        posts(b, heights, posts, places, 0, y);
    }

    public static void posts(Builder b, Heightmap heights, List<Post> posts, Function<String, Place> places, int y, int max) {
        for (Post post : posts) {
            int at = heights.at(post.x(), post.z());
            int base = post.base(heights);
            if (base > at) {
                b.fill(post.x(), at + 1, post.z(), post.x(), base, post.z(), "spruce_log");
            }

            ArrayList<String> lines = new ArrayList<>();
            for (String text : post.targets()) {
                if (text.equals("salida")) {
                    lines.add(Signposts.line(post.facing(), "Salida", y - post.x(), max - post.z()));
                } else {
                    Place place = places.apply(text);
                    lines.add(Signposts.line(post.facing(), place.name(), place.x() - post.x(), place.z() - post.z()));
                }
            }

            signpost(b, post.x(), base, post.z(), post.facing(), lines);
        }

    }

    public static void notes(Builder b, Heightmap heights, List<Note> notes, Function<String, Place> how) {
        for (Note note : notes) {
            Place place = how.apply(note.place());
            note(b, place.x() + note.dx(), heights.at(place.x(), place.z()) + note.dy(), place.z() + note.dz(), note.facing(), note.lines(), note.support());
        }

    }

    public static List<PageSpot> pages(Builder b, Heightmap heights, List<PageWall> pageWalls, Function<String, Place> how) {
        ArrayList<PageSpot> out = new ArrayList<>();
        for (PageWall pageWall : pageWalls) {
            Place place = how.apply(pageWall.place());
            int x = place.x() + pageWall.dx();
            int y = heights.at(place.x(), place.z()) + pageWall.dy();
            int z = place.z() + pageWall.dz();
            b.set(x, y, z, pageWall.material());
            out.add(b.pageOnWall(x, y, z, pageWall.facing(), pageWall.label()));
        }

        return out;
    }
}
