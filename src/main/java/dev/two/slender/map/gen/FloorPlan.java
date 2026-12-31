package dev.two.slender.map.gen;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class FloorPlan {
    private static final String WALK = ".LDd~E";
    private static final String ARROWS = "><^v";
    private final int originX;
    private final int originZ;
    private final int lowest;
    private final int storey;
    private final List<List<String>> floors;

    public FloorPlan(int originX, int originZ, int lowest, int storey, List<List<String>> lists) {
        this.originX = originX;
        this.originZ = originZ;
        this.lowest = lowest;
        this.storey = storey;
        this.floors = lists.stream().map(List::copyOf).toList();
    }

    public int lowest() {
        return this.lowest;
    }

    public int highest() {
        return this.lowest + this.floors.size() - 1;
    }

    public int storey() {
        return this.storey;
    }

    public int lampDy(int floor) {
        return floor * this.storey + this.storey - 1;
    }

    public int minX() {
        return this.originX;
    }

    public int minZ() {
        return this.originZ;
    }

    public int maxX() {
        return this.originX + this.floors.stream().flatMap(Collection::stream).mapToInt(String::length).max().orElse(1) - 1;
    }

    public int maxZ() {
        return this.originZ + this.floors.stream().mapToInt(List::size).max().orElse(1) - 1;
    }

    public char at(int floor, int x, int z) {
        if (floor >= this.lowest && floor <= this.highest()) {
            List list = this.floors.get(floor - this.lowest);
            int n = z - this.originZ;
            int n2 = x - this.originX;
            return n >= 0 && n < list.size() && n2 >= 0 && n2 < ((String)list.get(n)).length() ? ((String)list.get(n)).charAt(n2) : ' ';
        } else {
            return ' ';
        }
    }

    public char at(Cell cell) {
        return this.at(cell.floor(), cell.x(), cell.z());
    }

    public boolean walkable(Cell cell) {
        return ".LDd~E".indexOf(this.at(cell)) >= 0;
    }

    public List<Cell> cells(char symbol) {
        ArrayList<FloorPlan.Cell> out = new ArrayList<>();

        for(int floor = this.lowest; floor <= this.highest(); ++floor) {
            for(int z = this.minZ(); z <= this.maxZ(); ++z) {
                for(int x = this.minX(); x <= this.maxX(); ++x) {
                    if (this.at(floor, x, z) == symbol) {
                        out.add(new Cell(floor, x, z));
                    }
                }
            }
        }

        return out;
    }

    private static int[] dir(char symbol) {
        int[] out;
        switch (symbol) {
            case '<' -> out = new int[]{-1, 0};
            case '>' -> out = new int[]{1, 0};
            case '^' -> out = new int[]{0, -1};
            case 'v' -> out = new int[]{0, 1};
            default -> out = null;
        }

        return out;
    }

    public List<Stair> stairs() {
        ArrayList<FloorPlan.Stair> out = new ArrayList<>();

        for(int floor = this.lowest; floor <= this.highest(); ++floor) {
            for(int z = this.minZ(); z <= this.maxZ(); ++z) {
                for(int x = this.minX(); x <= this.maxX(); ++x) {
                    char at = this.at(floor, x, z);
                    int[] dir = dir(at);
                    if (dir != null && this.at(floor, x - dir[0], z - dir[1]) != at) {
                        int length;
                        for(length = 0; this.at(floor, x + dir[0] * length, z + dir[1] * length) == at; ++length) {
                        }

                        out.add(new Stair(floor, x, z, dir[0], dir[1], length));
                    }
                }
            }
        }

        return out;
    }

    public List<String> problems() {
        ArrayList<String> out = new ArrayList<>();
        for (Stair stair : this.stairs()) {
            String text = "escalera " + String.valueOf(stair);
            if (stair.length() != this.storey) {
                out.add(text + ": tiene " + stair.length() + " peldaños y la planta mide " + this.storey);
            }

            if (stair.floor() >= this.highest()) {
                out.add(text + ": no hay planta encima");
            }

            for(int i = 0; i < stair.length(); ++i) {
                if (this.at(stair.floor() + 1, stair.x() + stair.dx() * i, stair.z() + stair.dz() * i) != 'o') {
                    out.add(text + ": falta el hueco 'o' encima del peldaño " + i);
                }
            }

            if (!this.walkable(stair.below())) {
                out.add(text + ": no se puede llegar al primer peldaño");
            }

            if (!this.walkable(stair.above())) {
                out.add(text + ": no hay suelo al final");
            }
        }

        for (Cell cell : this.cells('o')) {
            boolean ok = false;
            for (Stair stair : this.stairs()) {
                if (stair.floor() == cell.floor() - 1 && stair.contains(cell.x(), cell.z())) {
                    ok = true;
                }
            }

            if (!ok) {
                out.add("hueco 'o' sin escalera debajo en " + String.valueOf(cell));
            }
        }

        return out;
    }

    public static record Cell(int floor, int x, int z) {
        public Cell(int floor, int x, int z) {
            this.floor = floor;
            this.x = x;
            this.z = z;
        }

        public int floor() {
            return this.floor;
        }

        public int x() {
            return this.x;
        }

        public int z() {
            return this.z;
        }
    }

    public static record Stair(int floor, int x, int z, int dx, int dz, int length) {
        public Stair(int floor, int x, int z, int dx, int dz, int length) {
            this.floor = floor;
            this.x = x;
            this.z = z;
            this.dx = dx;
            this.dz = dz;
            this.length = length;
        }

        public Cell below() {
            return new Cell(this.floor, this.x - this.dx, this.z - this.dz);
        }

        public Cell above() {
            return new Cell(this.floor + 1, this.x + this.dx * this.length, this.z + this.dz * this.length);
        }

        public boolean contains(int n, int n2) {
            return this.index(n, n2) >= 0;
        }

        public int index(int n, int n2) {
            for(int i = 0; i < this.length; ++i) {
                if (this.x + this.dx * i == n && this.z + this.dz * i == n2) {
                    return i;
                }
            }

            return -1;
        }

        public int floor() {
            return this.floor;
        }

        public int x() {
            return this.x;
        }

        public int z() {
            return this.z;
        }

        public int dx() {
            return this.dx;
        }

        public int dz() {
            return this.dz;
        }

        public int length() {
            return this.length;
        }
    }
}
