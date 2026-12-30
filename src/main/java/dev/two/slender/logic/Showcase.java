package dev.two.slender.logic;

import dev.two.slender.logic.FigureShape.Pose;
import java.util.Optional;

/** El guion de /slender ver (1.20): la figura en todas sus posturas y luego la estática, con tiempo de mirarlo todo. Puro. */
public final class Showcase {
    /** Se abre; viene con las manos por delante; llega; de un salto, lejos y agachado; y se va la señal (ticks). */
    private static final int OPENS = 40;
    private static final int COMES = 140;
    private static final int GRABS = 180;
    private static final int CROUCHES = 220;
    public static final int GONE = 280;
    /** Lo que aguanta la estática en cada fuerza, y su cara. */
    private static final int HOLD = 40;
    private static final int FACE = 10;
    public static final int END = GONE + 3 * HOLD + FACE + 2;
    private static final double FAR = 6;
    private static final double NEAR = 1.6;
    private static final int SWAY = 20;

    private Showcase() {
    }

    /** De los ojos de quien mira a los pies de la figura, en horizontal. */
    public static double distance(int t) {
        return t < COMES || t >= CROUCHES ? FAR : FAR + (NEAR - FAR) * Math.min(1, (t - COMES) / (double) (GRABS - COMES));
    }

    /** La postura que empieza en ese tick. */
    public static Optional<FigureMotion.Step> pose(int t) {
        if (t < OPENS || t >= GONE || (t - OPENS) % SWAY != 0) {
            return Optional.empty();
        }
        int n = (t - OPENS) / SWAY;
        double tilt = n % 2 == 0 ? 24 : -18;
        return Optional.of(t < COMES ? new FigureMotion.Step(new Pose(1, n * 1.1, tilt, 0, 0), 14)
                : t < CROUCHES ? new FigureMotion.Step(new Pose(1.2, n * 1.1, tilt, 1, 0), 6)
                : new FigureMotion.Step(new Pose(1, n * 1.1, tilt, 0, 1), 14));
    }

    /** El fotograma de {@link Signal} de ese tick; vacío mientras se mira la figura y al acabar. */
    public static String frame(int t) {
        int since = t - GONE;
        if (since < 0 || since >= 3 * HOLD + FACE) {
            return "";
        }
        return since < 3 * HOLD ? 2 + since / HOLD + "abcd".substring(t / 2 % 4, t / 2 % 4 + 1) : t / 2 % 2 == 0 ? "cara_a" : "cara_b";
    }
}
