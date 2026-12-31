package dev.two.slender.map.gen;

import dev.two.slender.map.Builder;
import java.util.List;
import org.bukkit.Material;

public final class PlanPainter {
    private static final String WALLISH = "#WdD%";
    private static final String SHELL = " %E";

    private PlanPainter() {
    }

    public static void paint(Builder b, FloorPlan plan, int y, PlanStyle style) {
        List<FloorPlan.Stair> stairs = plan.stairs();

        int floor;
        int z;
        int x;
        for(floor = plan.lowest(); floor <= plan.highest(); ++floor) {
            for(z = plan.minZ(); z <= plan.maxZ(); ++z) {
                for(x = plan.minX(); x <= plan.maxX(); ++x) {
                    FloorPlan.Cell cell = new FloorPlan.Cell(floor, x, z);
                    if (plan.at(cell) != ' ') {
                        cell(b, plan, stairs, y, style, cell);
                    }
                }
            }
        }

        floor = plan.storey();

        for(z = plan.lowest(); z <= plan.highest(); ++z) {
            for(x = plan.minZ(); x <= plan.maxZ(); ++x) {
                for(int minX = plan.minX(); minX <= plan.maxX(); ++minX) {
                    char at = plan.at(z, minX, x);
                    if (at != ' ' && at != 'x' && plan.at(z + 1, minX, x) == ' ') {
                        b.set(minX, y + (z + 1) * floor, x, style.roof(minX, x));
                    }
                }
            }
        }

        lamps(b, plan, y);
    }

    public static void paintInside(Builder b, FloorPlan plan, int y, PlanStyle style) {
        List<FloorPlan.Stair> stairs = plan.stairs();

        for(int lowest = plan.lowest(); lowest <= plan.highest(); ++lowest) {
            for(int minZ = plan.minZ(); minZ <= plan.maxZ(); ++minZ) {
                for(int minX = plan.minX(); minX <= plan.maxX(); ++minX) {
                    FloorPlan.Cell cell = new FloorPlan.Cell(lowest, minX, minZ);
                    if (" %E".indexOf(plan.at(cell)) < 0) {
                        cell(b, plan, stairs, y, style, cell);
                    }
                }
            }
        }

        lamps(b, plan, y);
    }

    private static void lamps(Builder b, FloorPlan plan, int y) {
        for (FloorPlan.Cell cell : plan.cells('L')) {
            b.set(cell.x(), y + plan.lampDy(cell.floor()), cell.z(), "redstone_lamp[lit=true]");
        }

    }

    private static void cell(Builder b, FloorPlan plan, List<FloorPlan.Stair> stairs, int y, PlanStyle style, FloorPlan.Cell cell) {
        int storey = plan.storey();
        int x = cell.x();
        int z = cell.z();
        int n = y + cell.floor() * storey;
        char at = plan.at(cell);
        if (at != 'o') {
            b.set(x, n, z, style.floor(cell));
        }

        for(int i = 1; i < storey; ++i) {
            b.set(x, n + i, z, Material.AIR);
        }

        boolean inside = outer(plan, cell);
        int y2;
        int index;
        String block;
        switch (at) {
            case '#':
                for(y2 = 1; y2 < storey; ++y2) {
                    b.set(x, n + y2, z, style.wall(cell, inside));
                }

                block = inside ? null : style.stripe(cell);
                if (block != null) {
                    b.set(x, n + 2, z, block);
                }
            case '.':
            case 'E':
            case 'L':
            case 'o':
                break;
            case 'D':
                for(y2 = 3; y2 < storey; ++y2) {
                    b.set(x, n + y2, z, style.wall(cell, inside));
                }

                return;
            case 'W':
                boolean alongX = alongX(plan, cell);
                block = "glass_pane[" + (alongX ? "east=true,west=true" : "north=true,south=true") + "]";

                for(index = 1; index < storey; ++index) {
                    if (index != 2 && index != 3) {
                        b.set(x, n + index, z, style.wall(cell, inside));
                    } else if (!b.chance(0.35)) {
                        b.set(x, n + index, z, block);
                    }
                }

                return;
            case 'd':
                b.door(x, n + 1, z, style.door(), doorFacing(plan, cell));

                for(y2 = 3; y2 < storey; ++y2) {
                    b.set(x, n + y2, z, style.wall(cell, inside));
                }

                return;
            case 'x':
                if (b.chance(0.7)) {
                    b.set(x, n + 1, z, b.pick("cobblestone", "gravel", "andesite", "cobblestone_slab[type=bottom]"));
                }
                break;
            case '~':
                b.set(x, n + 1, z, Material.WATER);
                break;
            default:
                FloorPlan.Stair stairAt = stairAt(stairs, cell);
                int y3;
                if (stairAt != null) {
                    index = stairAt.index(x, z);

                    for(y3 = 1; y3 <= index; ++y3) {
                        b.set(x, n + y3, z, style.wall(cell, false));
                    }

                    int y4 = n + 1 + index;
                    String text = style.stairs();
                    b.set(x, y4, z, text + "[facing=" + facing(stairAt) + ",half=bottom,shape=straight]");

                    for(y3 = index + 2; y3 <= storey; ++y3) {
                        b.set(x, n + y3, z, Material.AIR);
                    }
                } else {
                    List<String> furniture = style.furniture(at);

                    for(y3 = 0; y3 < furniture.size() && y3 < storey - 1; ++y3) {
                        b.set(x, n + 1 + y3, z, furniture.get(y3));
                    }
                }
        }

    }

    static boolean outer(FloorPlan plan, FloorPlan.Cell cell) {
        return plan.at(cell.floor(), cell.x() + 1, cell.z()) == ' ' || plan.at(cell.floor(), cell.x() - 1, cell.z()) == ' ' || plan.at(cell.floor(), cell.x(), cell.z() + 1) == ' ' || plan.at(cell.floor(), cell.x(), cell.z() - 1) == ' ';
    }

    static boolean alongX(FloorPlan plan, FloorPlan.Cell cell) {
        return "#WdD%".indexOf(plan.at(cell.floor(), cell.x() - 1, cell.z())) >= 0 || "#WdD%".indexOf(plan.at(cell.floor(), cell.x() + 1, cell.z())) >= 0;
    }

    static String doorFacing(FloorPlan plan, FloorPlan.Cell cell) {
        return alongX(plan, cell) ? "south" : "east";
    }

    static String facing(FloorPlan.Stair stair) {
        if (stair.dx() == 1) {
            return "east";
        } else if (stair.dx() == -1) {
            return "west";
        } else {
            return stair.dz() == -1 ? "north" : "south";
        }
    }

    private static FloorPlan.Stair stairAt(List<FloorPlan.Stair> stairs, FloorPlan.Cell cell) {
        for (FloorPlan.Stair out : stairs) {
            if (out.floor() == cell.floor() && out.contains(cell.x(), cell.z())) {
                return out;
            }
        }

        return null;
    }
}
