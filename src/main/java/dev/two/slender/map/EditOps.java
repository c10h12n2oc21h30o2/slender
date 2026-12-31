package dev.two.slender.map;

import java.util.ArrayList;
import java.util.List;

public final class EditOps {
    private EditOps() {
    }

    public static int nearest(List<BlockPos> places, double x, double y, double z, double reach) {
        int best = -1;
        double closest = reach * reach;

        for(int i = 0; i < places.size(); ++i) {
            BlockPos pos = places.get(i);
            double d = pos.x() + 0.5 - x;
            double y2 = pos.y() + 0.5 - y;
            double z2 = pos.z() + 0.5 - z;
            double d2 = d * d + y2 * y2 + z2 * z2;
            if (d2 <= closest) {
                closest = d2;
                best = i;
            }
        }

        return best;
    }

    public static boolean wallFace(String face) {
        boolean ok;
        switch (face) {
            case "NORTH":
            case "SOUTH":
            case "EAST":
            case "WEST":
                ok = true;
                break;
            default:
                ok = false;
        }

        return ok;
    }

    public static BlockPos front(BlockPos at, String face) {
        BlockPos offset;
        switch (face) {
            case "NORTH" -> offset = at.offset(0, 0, -1);
            case "SOUTH" -> offset = at.offset(0, 0, 1);
            case "EAST" -> offset = at.offset(1, 0, 0);
            case "WEST" -> offset = at.offset(-1, 0, 0);
            default -> throw new IllegalArgumentException("Cara no válida: " + face);
        }

        return offset;
    }

    public static <T> List<T> plus(List<T> list, T one) {
        ArrayList out = new ArrayList<>(list);
        out.add(one);
        return List.copyOf(out);
    }

    public static <T> List<T> minus(List<T> list, int i) {
        ArrayList out = new ArrayList<>(list);
        out.remove(i);
        return List.copyOf(out);
    }
}
