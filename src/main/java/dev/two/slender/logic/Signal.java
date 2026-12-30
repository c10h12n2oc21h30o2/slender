package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * La estática propia (1.20): qué fotograma del paquete tapa la pantalla. Los de una misma fuerza dan la misma luz y se
 * cambian cada dos ticks; de fuerza se cambia con la calma de {@link Snow#CALM}. Puro.
 */
public final class Signal {
    /** A partir de esta fuerza tapa de verdad; las de menos solo ensucian los bordes. */
    private static final int COVERS = 3;
    private static final double SOFT = 20;
    private static final double BURSTS = 45;
    private static final double OFTEN = 70;
    private static final double ALWAYS = 85;
    /** Lo que dura el salto de imagen al irse uno, y lo que se queda la figura dentro del ruido, como mucho (ticks). */
    private static final int JUMP = 6;
    private static final int GHOST = 4;
    /** El tick de {@link DeathShot} en el que empieza a irse la señal de quien muere. */
    public static final int DYING = DeathShot.BLACK - 2 * Snow.CALM - 6;
    private static final List<String> SAME = List.of("a", "b", "c", "d");
    private static final List<String> PAIR = List.of("_a", "_b");

    private int strength;
    private long changed = -Snow.CALM;
    private long jump;
    private long ghost;
    private long nextGhost;
    private String last = "";

    /**
     * Cada 2 ticks; vacío: nada.
     *
     * @param level la estática, de 0 a 100
     * @param seen  está viendo a uno falso: los bordes, que no lo tapan
     * @param cut   acaba de desaparecer: la imagen salta aunque no tenga estática
     */
    public String next(double level, boolean seen, boolean cut, long tick, Random rnd) {
        boolean calm = tick - this.changed >= Snow.CALM;
        int want = cut && this.strength < COVERS ? COVERS : this.pick(level, seen, rnd);
        if (want != this.strength && (calm || Math.max(want, this.strength) < COVERS)) {
            if (Math.max(want, this.strength) >= COVERS) {
                this.changed = tick;
            }
            this.jump = cut && want == COVERS ? tick + JUMP : 0;
            this.strength = want;
        }
        this.last = this.frame(tick, rnd);
        return this.last;
    }

    private int pick(double level, boolean seen, Random rnd) {
        if (level >= ALWAYS) {
            return rnd.nextDouble() < (this.strength == COVERS ? 0.6 : 0.05) ? COVERS : 4;
        }
        if (level < BURSTS) {
            return level >= SOFT || seen ? 1 : 0;
        }
        boolean on = this.strength >= COVERS;
        double chance = level < OFTEN ? on ? 0 : 0.03 + 0.07 * (level - BURSTS) / (OFTEN - BURSTS) : on ? 0.5 : 0.2;
        return rnd.nextDouble() < chance ? COVERS : 2;
    }

    private String frame(long tick, Random rnd) {
        if (this.strength == 0) {
            return "";
        }
        if (tick < this.jump) {
            return this.other("salto", PAIR, rnd);
        }
        if (this.strength >= COVERS && tick >= this.nextGhost && rnd.nextDouble() < 0.06) {
            this.ghost = tick + 2 + rnd.nextInt(GHOST - 1);
            this.nextGhost = this.ghost + 20 + rnd.nextInt(40);
        }
        return tick < this.ghost && this.strength >= COVERS ? this.other(this.strength + "silueta", PAIR, rnd)
                : this.other(String.valueOf(this.strength), SAME, rnd);
    }

    /** Cualquiera menos el de antes: el ruido no se para. */
    private String other(String what, List<String> versions, Random rnd) {
        List<String> left = versions.stream().map(v -> what + v).filter(f -> !f.equals(this.last)).toList();
        return left.get(rnd.nextInt(left.size()));
    }

    /** Al morir: primero se le ve llegar; luego se va la señal y, justo antes del negro, su cara. t: el tick de {@link DeathShot}. */
    public static String dying(int t) {
        int left = DeathShot.BLACK - t;
        if (left <= 0 || t < DYING) {
            return "";
        }
        return left > 2 * Snow.CALM ? "2" + SAME.get(t / 2 % 4) : left > Snow.CALM ? "3" + SAME.get(t / 2 % 4) : "cara" + PAIR.get(t / 2 % 2);
    }

    /** Cuánto tapa un fotograma: 1 y 2, los bordes; 3, a medias; 4, todo. */
    public static int strength(String frame) {
        return frame.isEmpty() ? 0 : frame.startsWith("cara") ? 4 : frame.startsWith("salto") ? COVERS : frame.charAt(0) - '0';
    }

    /** Todos los que trae el paquete. */
    public static List<String> frames() {
        List<String> out = new ArrayList<>();
        for (int k = 1; k <= 4; k++) {
            for (String v : SAME) {
                out.add(k + v);
            }
        }
        for (String what : List.of("3silueta", "4silueta", "salto", "cara")) {
            PAIR.forEach(v -> out.add(what + v));
        }
        return List.copyOf(out);
    }
}
