package dev.two.slender.night.items;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Hacia dónde queda un punto, según mira el jugador (Mapa del Merodeador). Puro. */
public final class MapArrow {
    /** Lo que pesa un bloque de altura frente a uno andado, si no se conoce el camino. */
    private static final double STOREY = 4;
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

    /** El sitio más cercano en línea recta, antes uno de su piso que el de encima (1.22). */
    public static Optional<double[]> nearest(List<double[]> places, double x, double y, double z) {
        return places.stream().min(Comparator.comparingDouble(p -> Math.hypot(p[0] - x, p[2] - z) + STOREY * Math.abs(p[1] - y)));
    }
}
