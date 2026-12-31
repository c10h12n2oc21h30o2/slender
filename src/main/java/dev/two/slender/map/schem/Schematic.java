package dev.two.slender.map.schem;

import java.util.List;

public final class Schematic {
    private final int width;
    private final int height;
    private final int length;
    private final List<String> palette;
    private final int[] cells;
    private final boolean[] air;

    public Schematic(int width, int height, int length, List<String> lines, int[] cells) {
        if (width > 0 && height > 0 && length > 0) {
            if (cells.length != width * height * length) {
                throw new IllegalArgumentException("Faltan bloques: " + cells.length);
            } else {
                this.width = width;
                this.height = height;
                this.length = length;
                this.palette = List.copyOf(lines);
                this.cells = cells;
                this.air = new boolean[lines.size()];

                for(int i = 0; i < this.air.length; ++i) {
                    this.air[i] = isAirState(lines.get(i));
                }

                int[] a = cells;
                int n = cells.length;

                for(int i = 0; i < n; ++i) {
                    int n2 = a[i];
                    if (n2 < 0 || n2 >= lines.size()) {
                        throw new IllegalArgumentException("Índice de paleta fuera de rango: " + n2);
                    }
                }

            }
        } else {
            throw new IllegalArgumentException("Medidas no válidas");
        }
    }

    public static boolean isAirState(String state) {
        String substring = state.contains("[") ? state.substring(0, state.indexOf(91)) : state;
        return substring.equals("minecraft:air") || substring.equals("minecraft:cave_air") || substring.equals("minecraft:void_air");
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    public int length() {
        return this.length;
    }

    public List<String> palette() {
        return this.palette;
    }

    public int size() {
        return this.cells.length;
    }

    public boolean inside(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < this.width && y < this.height && z < this.length;
    }

    public int index(int x, int y, int z) {
        return x + z * this.width + y * this.width * this.length;
    }

    public int paletteAt(int i) {
        return this.cells[i];
    }

    public String state(int x, int y, int z) {
        return this.inside(x, y, z) ? this.palette.get(this.cells[this.index(x, y, z)]) : "minecraft:air";
    }

    public boolean isAir(int x, int y, int z) {
        return !this.inside(x, y, z) || this.air[this.cells[this.index(x, y, z)]];
    }

    public boolean paletteIsAir(int i) {
        return this.air[i];
    }

    public int solidCount() {
        int n = 0;
        for (int n2 : this.cells) {
            if (!this.air[n2]) {
                ++n;
            }
        }

        return n;
    }
}
