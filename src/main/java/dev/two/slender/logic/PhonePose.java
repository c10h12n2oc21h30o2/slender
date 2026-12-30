package dev.two.slender.logic;

import dev.two.slender.logic.FigureShape.Pose;

/**
 * La postura de la figura para los móviles (1.20): va en los grados con los que se gira la cabeza y el cuerpo de un soporte de
 * armadura, y Geyser le da al móvil cada trío en un número. Lo deshace packs/bedrock/entity/hueco.entity.json. Puro.
 */
public final class PhonePose {
    /** Tres giros de 0 a 99 grados enteros: con más, Geyser les quita las centenas. */
    public record Angles(int x, int y, int z) {
        /** Como le llega al móvil: query.mark_variant el de la cabeza y query.variant el del cuerpo. */
        public int number() {
            return this.x * 10_000 + this.y * 100 + this.z;
        }
    }

    private static final int MOST = 99;
    /** Cabeza recta; así el de la cabeza nunca es cero, que es lo que el móvil lee mientras no ha llegado. */
    private static final int STRAIGHT = 50;
    private static final int OPEN = 50;

    private PhonePose() {
    }

    /** Lo que ladea la cabeza, las manos y lo que se agacha. */
    public static Angles head(Pose p) {
        return new Angles(whole(Math.max(1, STRAIGHT + p.tilt())), whole(p.reach() * MOST), whole(p.stoop() * MOST));
    }

    /** Los tentáculos y en cuántos ticks llega a esa postura. El vaivén lo hace el móvil. */
    public static Angles body(Pose p, int ticks) {
        return new Angles(whole(p.open() * OPEN), whole(ticks), 0);
    }

    private static int whole(double v) {
        return (int) Math.round(Math.max(0, Math.min(MOST, v)));
    }
}
