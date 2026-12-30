package dev.two.slender.game;

/** Un susto propio de un mapa, en marcha y para un solo jugador (1.19). */
interface OwnAct {
    /** Cada 2 ticks; false cuando se acaba. */
    boolean step(long tick);

    /** ¿Se ha dado cuenta? */
    boolean noticed();

    /** Recoge lo suyo, acabe como acabe. */
    void stop();
}
