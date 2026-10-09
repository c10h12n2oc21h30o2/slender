package dev.two.slender.hub;

/** Quien entra al mundo de Slender sin pasar por /slender (un portal de Multiverse, /mv tp…) va a la estación. Puro. */
public final class Arrival {
    private Arrival() {
    }

    public static boolean toStation(String arrivedWorld, String slenderWorld, boolean insideHub, boolean inGame) {
        return arrivedWorld.equals(slenderWorld) && !insideHub && !inGame;
    }
}
