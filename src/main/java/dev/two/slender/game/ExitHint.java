package dev.two.slender.game;

import dev.two.slender.night.items.MapArrow;

/** Hacia dónde queda la salida para quien huye (1.13): flecha según mira, distancia en planta y desnivel. Puro. */
public record ExitHint(String arrow, int distance, int height, String heightKey) {
    /** Los desniveles de menos no se mencionan. */
    private static final int HEIGHT_WORTH_SAYING = 4;

    /** exit = {x, y, z} de EscapeBeacon.center: centro de la salida, a la altura de su suelo. */
    public static ExitHint from(double x, double y, double z, float yaw, double[] exit) {
        double dx = exit[0] - x;
        double dz = exit[2] - z;
        long rise = Math.round(exit[1] - y);
        String key = Math.abs(rise) < HEIGHT_WORTH_SAYING ? "" : rise < 0 ? "salida-abajo" : "salida-arriba";
        return new ExitHint(MapArrow.arrow(yaw, dx, dz), (int) Math.round(Math.hypot(dx, dz)), (int) Math.abs(rise), key);
    }
}
