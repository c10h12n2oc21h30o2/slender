package dev.two.slender.logic;

/** Cómo se ve cada luz cuando se apaga (1.19). En el mundo sigue encendida: solo cambia en las pantallas. Puro. */
public final class Lamps {
    private Lamps() {
    }

    /** ¿Puede ser una luz que se apague? Con el nombre del bloque, sin más: para mirar deprisa un mapa entero. */
    public static boolean candidate(String name) {
        return name.endsWith("torch") || name.endsWith("lantern") || name.endsWith("candle") || name.endsWith("candle_cake")
                || name.endsWith("copper_bulb") || name.equals("campfire") || name.equals("redstone_lamp") || name.equals("fire")
                || name.equals("soul_fire") || name.equals("end_rod");
    }

    /**
     * El mismo bloque, apagado; null si no es una luz encendida que se apague.
     *
     * @param state como lo da BlockData#getAsString: "minecraft:lantern[hanging=true,waterlogged=false]"
     */
    public static String out(String state) {
        int cut = state.indexOf('[');
        String name = (cut < 0 ? state : state.substring(0, cut)).replace("minecraft:", "");
        String props = cut < 0 ? "" : state.substring(cut);
        if (!candidate(name) || name.equals("soul_lantern") || name.equals("sea_lantern")) {
            return null;
        }
        if (name.endsWith("fire") && !name.equals("campfire")) {
            return "minecraft:air";
        }
        if (name.equals("jack_o_lantern")) {
            return "minecraft:carved_pumpkin" + props;
        }
        if (name.equals("end_rod")) {
            // las velas flotantes del Comedor: el mapa ya usa el pararrayos como vela sin encender
            return "minecraft:lightning_rod" + props;
        }
        if (name.endsWith("lantern")) {
            return "minecraft:soul_lantern" + props;
        }
        if (props.contains("lit=")) {
            return props.contains("lit=true") ? "minecraft:" + name + props.replace("lit=true", "lit=false") : null;
        }
        if (name.endsWith("wall_torch")) {
            return "minecraft:redstone_wall_torch" + props.replace("]", ",lit=false]");
        }
        return name.endsWith("torch") ? "minecraft:redstone_torch[lit=false]" : null;
    }
}
