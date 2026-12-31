package dev.two.slender.map.builders.cornfield;

import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.map.gen.PlanStyle;
import java.util.List;

final class FarmStyles {
    private FarmStyles() {
    }

    static final class Barn implements PlanStyle {
        private final Builder b;

        Barn(Builder b) {
            this.b = b;
        }

        public String wall(FloorPlan.Cell cell, boolean ok) {
            return this.b.pick("red_terracotta", "red_terracotta", "red_terracotta", "brown_terracotta");
        }

        public String stripe(FloorPlan.Cell cell) {
            return null;
        }

        public String floor(FloorPlan.Cell cell) {
            return cell.floor() > 0 ? "spruce_planks" : this.b.pick("coarse_dirt", "coarse_dirt", "packed_mud", "spruce_planks");
        }

        public String roof(int n, int n2) {
            return "dark_oak_planks";
        }

        public String door() {
            return "spruce_door";
        }

        public String stairs() {
            return "spruce_stairs";
        }

        public List<String> furniture(char c) {
            List stack;
            switch (c) {
                case 'c' -> stack = PlanStyle.stack("barrel[facing=up]");
                case 'f' -> stack = PlanStyle.stack("oak_fence");
                case 'h' -> stack = PlanStyle.stack("hay_block[axis=y]", "hay_block[axis=y]");
                case 'w' -> stack = PlanStyle.stack("cauldron");
                default -> stack = List.of();
            }

            return stack;
        }
    }

    static final class House implements PlanStyle {
        private final Builder b;

        House(Builder b) {
            this.b = b;
        }

        public String wall(FloorPlan.Cell cell, boolean ok) {
            return ok ? this.b.pick("spruce_planks", "spruce_planks", "spruce_planks", "stripped_spruce_log[axis=y]") : this.b.pick("birch_planks", "birch_planks", "stripped_birch_log[axis=y]");
        }

        public String stripe(FloorPlan.Cell cell) {
            return null;
        }

        public String floor(FloorPlan.Cell cell) {
            return cell.floor() == 0 ? "oak_planks" : "spruce_planks";
        }

        public String roof(int n, int n2) {
            return "spruce_planks";
        }

        public String door() {
            return "spruce_door";
        }

        public String stairs() {
            return "oak_stairs";
        }

        public List<String> furniture(char c) {
            List stack;
            switch (c) {
                case 'b':
                    stack = PlanStyle.stack("white_wool");
                    break;
                case 'c':
                case 'u':
                    stack = PlanStyle.stack("cauldron");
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
                case 'p':
                case 'q':
                default:
                    stack = List.of();
                    break;
                case 'k':
                    stack = PlanStyle.stack("furnace[facing=east]");
                    break;
                case 'm':
                    stack = PlanStyle.stack("smooth_stone_slab[type=top]");
                    break;
                case 'r':
                    stack = PlanStyle.stack("bookshelf", "bookshelf");
                    break;
                case 's':
                    stack = PlanStyle.stack("spruce_stairs[facing=north,half=bottom,shape=straight]");
                    break;
                case 't':
                    stack = PlanStyle.stack("oak_fence", "oak_pressure_plate");
            }

            return stack;
        }
    }
}
