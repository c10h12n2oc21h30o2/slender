package dev.two.slender.map.gen;

import java.util.List;

public interface PlanStyle {
    String wall(FloorPlan.Cell cell, boolean inside);

    String stripe(FloorPlan.Cell cell);

    String floor(FloorPlan.Cell cell);

    String roof(int x, int z);

    String door();

    String stairs();

    List<String> furniture(char c);

    static List<String> stack(String... texts) {
        return List.of(texts);
    }
}
