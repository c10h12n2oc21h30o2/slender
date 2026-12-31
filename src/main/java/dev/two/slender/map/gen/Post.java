package dev.two.slender.map.gen;

import dev.two.slender.logic.Heightmap;
import java.util.List;

public record Post(int x, int z, String facing, List<String> targets) {
    public Post(int x, int z, String facing, List<String> targets) {
        targets = List.copyOf(targets);
        this.x = x;
        this.z = z;
        this.facing = facing;
        this.targets = targets;
    }

    public int base(Heightmap heights) {
        byte x = 0;
        byte z = 0;
        switch (this.facing) {
            case "NORTH" -> z = -1;
            case "SOUTH" -> z = 1;
            case "EAST" -> x = 1;
            default -> x = -1;
        }

        int at = Math.max(heights.at(this.x + x, this.z + z), heights.at(this.x + 2 * x, this.z + 2 * z));
        return Math.max(heights.at(this.x, this.z), at - 1);
    }

    public int x() {
        return this.x;
    }

    public int z() {
        return this.z;
    }

    public String facing() {
        return this.facing;
    }

    public List<String> targets() {
        return this.targets;
    }
}
