package dev.two.slender.map.builders.asylum;

import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.map.gen.PlanStyle;
import java.util.List;

final class AsylumStyle implements PlanStyle {
    private final Builder b;

    AsylumStyle(Builder b) {
        this.b = b;
    }

    static String ward(int x, int y, int z) {
        if (x < 0) {
            return null;
        } else if (y >= 10) {
            return "blue_terracotta";
        } else if (y <= -10) {
            return "red_terracotta";
        } else {
            return z <= -9 ? "green_terracotta" : null;
        }
    }

    static boolean chapel(int x, int y, int z) {
        return x == 1 && z >= 3 && Math.abs(y) <= 8;
    }

    public String wall(FloorPlan.Cell cell, boolean inside) {
        if (cell.floor() < 0) {
            return this.b.pick("deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks", "cobbled_deepslate");
        } else {
            return inside ? this.b.pick("stone_bricks", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks") : this.b.pick("white_terracotta", "white_terracotta", "white_terracotta", "light_gray_terracotta", "white_concrete");
        }
    }

    public String stripe(FloorPlan.Cell cell) {
        return ward(cell.floor(), cell.x(), cell.z());
    }

    public String floor(FloorPlan.Cell cell) {
        if (cell.floor() < 0) {
            return this.b.pick("stone", "cobblestone", "andesite", "stone");
        } else if (chapel(cell.floor(), cell.x(), cell.z())) {
            return "dark_oak_planks";
        } else {
            boolean ok = Math.floorMod(cell.x() + cell.z(), 2) == 0;
            if (this.b.chance(0.08)) {
                return "cracked_stone_bricks";
            } else {
                return ok ? "light_gray_terracotta" : "white_terracotta";
            }
        }
    }

    public String roof(int b, int x) {
        return this.b.chance(0.9) ? "deepslate_tiles" : "cracked_deepslate_tiles";
    }

    public String door() {
        return "dark_oak_door";
    }

    public String stairs() {
        return "stone_brick_stairs";
    }

    public List<String> furniture(char c) {
        List stack;
        switch (c) {
            case 'a':
                stack = PlanStyle.stack("polished_andesite", "candle[candles=3,lit=false]");
                break;
            case 'b':
                stack = PlanStyle.stack("white_wool");
                break;
            case 'c':
                stack = PlanStyle.stack("barrel[facing=up]", "barrel[facing=up]");
                break;
            case 'd':
            case 'e':
            case 'f':
            case 'g':
            case 'h':
            case 'i':
            case 'j':
            case 'l':
            case 'n':
            case 'o':
            case 'q':
            case 's':
            default:
                stack = List.of();
                break;
            case 'k':
                stack = PlanStyle.stack("blast_furnace[facing=south]");
                break;
            case 'm':
                stack = PlanStyle.stack("smooth_stone", "smooth_stone");
                break;
            case 'p':
                stack = PlanStyle.stack("dark_oak_stairs[facing=north,half=bottom,shape=straight]");
                break;
            case 'r':
                stack = PlanStyle.stack("polished_andesite");
                break;
            case 't':
                stack = PlanStyle.stack("oak_fence", "oak_pressure_plate");
        }

        return stack;
    }
}
