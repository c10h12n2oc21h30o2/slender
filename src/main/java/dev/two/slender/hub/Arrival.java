package dev.two.slender.hub;

/** Quien entra al mundo de Slender sin pasar por /slender (un portal de Multiverse, /mv tp…) va a la estación. Puro. */
public final class Arrival {
    private Arrival() {
    }

    /** ¿Hay que apuntar de dónde venía? Solo al saltar de otro mundo al de Slender (portal, /mv tp…). */
    public static boolean remembersReturn(String fromWorld, String toWorld, String slenderWorld) {
        return toWorld.equals(slenderWorld) && !fromWorld.equals(slenderWorld);
    }

    /** ¿Foto del jugador en el teletransporte (antes de que Multiverse-Inventories cambie el inventario)? */
    public static boolean snapshotAtTeleport(String fromWorld, String toWorld, String slenderWorld, boolean hasSnapshot) {
        return remembersReturn(fromWorld, toWorld, slenderWorld) && !hasSnapshot;
    }

    /** "mundo,x,y,z,yaw,pitch", como lo guarda SnapshotStore. */
    public static String locationText(String world, double x, double y, double z, float yaw, float pitch) {
        return world + "," + x + "," + y + "," + z + "," + yaw + "," + pitch;
    }

    public static boolean toStation(String arrivedWorld, String slenderWorld, boolean insideHub, boolean inGame) {
        return arrivedWorld.equals(slenderWorld) && !insideHub && !inGame;
    }
}
