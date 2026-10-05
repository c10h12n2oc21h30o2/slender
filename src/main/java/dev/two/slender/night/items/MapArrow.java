package dev.two.slender.night.items;

/** Flecha hacia un punto, relativa a donde mira el jugador (Mapa del Merodeador). */
public final class MapArrow {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private MapArrow() {
    }

    /** yaw de Minecraft (0 = sur); dx, dz = destino − jugador. */
    public static String arrow(float yaw, double dx, double dz) {
        double y = Math.toRadians(yaw);
        double fx = -Math.sin(y);
        double fz = Math.cos(y);
        double rx = -Math.cos(y);
        double rz = -Math.sin(y);
        double forward = dx * fx + dz * fz;
        double right = dx * rx + dz * rz;
        double deg = Math.toDegrees(Math.atan2(right, forward));
        int sector = (int) Math.round(deg / 45.0);
        return ARROWS[Math.floorMod(sector, 8)];
    }
}
