package dev.two.slender.game;

import dev.two.slender.logic.WayOut;
import dev.two.slender.night.items.MapArrow;
import java.util.Optional;

/** Hacia dónde queda la salida para quien huye (1.13): flecha según mira, distancia y desnivel. Con el camino conocido
 * (1.16) la flecha sigue los pasillos y la distancia es la de andar. Puro. */
public record ExitHint(String arrow, int distance, int height, String heightKey) {
    /** Los desniveles de menos no se mencionan. */
    private static final int HEIGHT_WORTH_SAYING = 4;

    /** exit = {x, y, z} de EscapeBeacon.center: centro de la salida, a la altura de su suelo. */
    public static ExitHint from(double x, double y, double z, float yaw, double[] exit) {
        double dx = exit[0] - x;
        double dz = exit[2] - z;
        return of(MapArrow.arrow(yaw, dx, dz), Math.hypot(dx, dz), exit[1] - y);
    }

    /** (toX, toZ) = el siguiente punto del camino (WayOut); walking = lo que queda andando. */
    public static ExitHint along(double x, double y, double z, float yaw, double[] exit, double toX, double toZ,
                                 double walking) {
        return of(MapArrow.arrow(yaw, toX - x, toZ - z), walking, exit[1] - y);
    }

    /** Por el camino, si se conoce; si no, en línea recta. */
    public static ExitHint to(double x, double y, double z, float yaw, double[] goal, Optional<WayOut.Way> way) {
        return way.map(w -> along(x, y, z, yaw, goal, w.x(), w.z(), w.distance())).orElseGet(() -> from(x, y, z, yaw, goal));
    }

    private static ExitHint of(String arrow, double distance, double up) {
        long rise = Math.round(up);
        String key = Math.abs(rise) < HEIGHT_WORTH_SAYING ? "" : rise < 0 ? "salida-abajo" : "salida-arriba";
        return new ExitHint(arrow, (int) Math.round(distance), (int) Math.abs(rise), key);
    }
}
