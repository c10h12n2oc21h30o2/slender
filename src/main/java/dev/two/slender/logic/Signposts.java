package dev.two.slender.logic;

public final class Signposts {
    private Signposts() {
    }

    public static String arrow(String facing, int dx, int dz) {
        byte b;
        byte b2;
        switch (facing) {
            case "NORTH":
                b = 0;
                b2 = 1;
                break;
            case "SOUTH":
                b = 0;
                b2 = -1;
                break;
            case "EAST":
                b = -1;
                b2 = 0;
                break;
            case "WEST":
                b = 1;
                b2 = 0;
                break;
            default:
                throw new IllegalArgumentException("Cara no válida: " + facing);
        }

        int n = -b2;
        double d = (double)(dx * b + dz * b2);
        double d2 = (double)(dx * n + dz * b);
        double degrees = Math.toDegrees(Math.atan2(d2, d));
        if (Math.abs(degrees) <= 45.0) {
            return "^";
        } else if (Math.abs(degrees) >= 135.0) {
            return "v";
        } else {
            return degrees > 0.0 ? ">" : "<";
        }
    }

    public static String line(String text, String facing, int dx, int dz) {
        String arrow = arrow(text, dx, dz);
        return arrow.equals(">") ? facing + " >" : arrow + " " + facing;
    }
}
