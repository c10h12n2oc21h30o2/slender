package dev.two.slender.logic;

/** El pueblo del fondo (última fase del instituto): cuántas casas hay encendidas y cuándo toca la campana. Puro. */
public final class Village {
    private static final int TOLLS = 6;
    private static final int GAP = 44;

    private Village() {
    }

    /** Una por página; con la última, todas. */
    public static int lit(int pages, int total, int houses) {
        return total > 0 && pages >= total ? houses : Math.min(pages, houses);
    }

    /** Ese bloque, encendido. */
    public static String on(String state) {
        return state.replace("lit=false", "lit=true");
    }

    /** ¿Da un toque en ese tick, contando desde el primero? */
    public static boolean tolls(long since) {
        return since >= 0 && since % GAP == 0 && since / GAP < TOLLS;
    }
}
