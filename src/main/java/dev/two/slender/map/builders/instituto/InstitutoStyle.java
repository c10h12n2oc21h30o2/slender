package dev.two.slender.map.builders.instituto;

import dev.two.slender.map.Builder;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.map.gen.PlanStyle;
import java.util.List;

final class InstitutoStyle implements PlanStyle {
    private final Builder b;
    private final String building;

    InstitutoStyle(Builder b, String building) {
        this.b = b;
        this.building = building;
    }

    static String stripe(String zone) {
        String text;
        switch (zone) {
            case "A" -> text = "light_blue_terracotta";
            case "B" -> text = "lime_terracotta";
            case "C" -> text = "orange_terracotta";
            default -> text = null;
        }

        return text;
    }

    static String floorFor(String zone, String kind) {
        if (kind == null) {
            return zone.equals("P") ? "spruce_planks" : "polished_andesite";
        } else {
            String text;
            switch (kind) {
                case "aula":
                case "biblioteca":
                case "profes":
                case "despacho":
                case "musica":
                case "plastica":
                case "info":
                case "salon":
                case "conserje":
                case "capilla":
                case "taberna":
                case "alcoba":
                case "cocina_casa":
                case "escuela":
                case "telar":
                case "septima":
                    text = "oak_planks";
                    break;
                case "banos":
                case "vestuario":
                case "cocina":
                    text = "white_concrete";
                    break;
                case "comedor":
                    text = "smooth_stone";
                    break;
                default:
                    text = "light_gray_concrete";
            }

            return text;
        }
    }

    static String kindAt(String zone, int x, int y, int z) {
        for (InstitutoLayout.Room room : InstitutoLayout.ROOMS) {
            if (room.building().equals(zone) && room.floor() == x && room.contains(y, z)) {
                return room.kind();
            }
        }

        for (InstitutoLayout.Room room : UpperA.ROOMS) {
            if (room.building().equals(zone) && room.floor() == x && room.contains(y, z)) {
                return room.kind();
            }
        }

        return null;
    }

    public String wall(FloorPlan.Cell cell, boolean inside) {
        return this.b.pick("white_concrete", "white_concrete", "white_concrete", "light_gray_concrete");
    }

    public String stripe(FloorPlan.Cell zone) {
        return stripe(this.building);
    }

    public String floor(FloorPlan.Cell cell) {
        return floorFor(this.building, kindAt(this.building, cell.floor(), cell.x(), cell.z()));
    }

    public String roof(int x, int z) {
        return "light_gray_concrete";
    }

    public String door() {
        return "birch_door";
    }

    public String stairs() {
        return "polished_andesite_stairs";
    }

    public List<String> furniture(char c) {
        List stack;
        switch (c) {
            case 'A':
                stack = PlanStyle.stack("anvil[facing=north]");
                break;
            case 'B':
            case 'C':
            case 'D':
            case 'E':
            case 'F':
            case 'H':
            case 'I':
            case 'J':
            case 'K':
            case 'L':
            case 'M':
            case 'N':
            case 'O':
            case 'R':
            case 'S':
            case 'T':
            case 'U':
            case 'V':
            case 'W':
            case 'X':
            case 'Y':
            case 'Z':
            case '[':
            case '\\':
            case ']':
            case '^':
            case '_':
            case '`':
            case 'd':
            case 'i':
            case 'l':
            case 'o':
            case 'q':
            case 's':
            case 'v':
            case 'x':
            default:
                stack = List.of();
                break;
            case 'G':
                stack = PlanStyle.stack("smooth_quartz", "smooth_quartz_stairs[facing=west,half=bottom,shape=straight]");
                break;
            case 'P':
                stack = PlanStyle.stack("white_concrete", "white_concrete");
                break;
            case 'Q':
                stack = PlanStyle.stack("air", "white_concrete");
                break;
            case 'a':
                stack = PlanStyle.stack("crafting_table");
                break;
            case 'b':
                stack = PlanStyle.stack("bookshelf", "bookshelf", "bookshelf");
                break;
            case 'c':
                stack = PlanStyle.stack("smoker[facing=south]");
                break;
            case 'e':
                stack = PlanStyle.stack("spruce_planks");
                break;
            case 'f':
                stack = PlanStyle.stack("polished_andesite");
                break;
            case 'g':
                stack = PlanStyle.stack("smooth_quartz_stairs[facing=west,half=bottom,shape=straight]");
                break;
            case 'h':
                stack = PlanStyle.stack("birch_stairs[facing=south,half=bottom,shape=straight]");
                break;
            case 'j':
                stack = PlanStyle.stack("spruce_slab[type=bottom]");
                break;
            case 'k':
                stack = PlanStyle.stack("dark_oak_planks", "black_concrete", "black_concrete");
                break;
            case 'm':
                stack = PlanStyle.stack("oak_fence", "oak_pressure_plate");
                break;
            case 'n':
                stack = PlanStyle.stack("note_block");
                break;
            case 'p':
                stack = PlanStyle.stack("birch_slab[type=top]");
                break;
            case 'r':
                stack = PlanStyle.stack("white_concrete", "brewing_stand");
                break;
            case 't':
                stack = PlanStyle.stack("blue_terracotta", "blue_terracotta");
                break;
            case 'u':
                stack = PlanStyle.stack("birch_slab[type=top]", "black_stained_glass_pane");
                break;
            case 'w':
                stack = PlanStyle.stack("cauldron");
                break;
            case 'y':
                stack = PlanStyle.stack("barrel[facing=up]", "barrel[facing=up]");
                break;
            case 'z':
                stack = PlanStyle.stack("loom[facing=south]");
        }

        return stack;
    }
}
