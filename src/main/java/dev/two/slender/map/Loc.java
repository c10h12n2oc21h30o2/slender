package dev.two.slender.map;

public record Loc(double x, double y, double z, float yaw) {
    public Loc(double x, double y, double z, float yaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
    }

    public String serialize() {
        return this.x + "," + this.y + "," + this.z + "," + this.yaw;
    }

    public static Loc parse(String text) {
        String[] split = text.split(",");
        if (split.length != 4) {
            throw new IllegalArgumentException("Loc inválida: " + text);
        } else {
            try {
                return new Loc(Double.parseDouble(split[0]), Double.parseDouble(split[1]), Double.parseDouble(split[2]), Float.parseFloat(split[3]));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Loc inválida: " + text, e);
            }
        }
    }

    public double x() {
        return this.x;
    }

    public double y() {
        return this.y;
    }

    public double z() {
        return this.z;
    }

    public float yaw() {
        return this.yaw;
    }
}
