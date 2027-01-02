package dev.two.slender.hub;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Builder;
import java.util.List;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * La garita de Xosé Lamas: donde se espera entre fases en la noche del instituto. Las medidas, las zonas y el tablón son los de
 * {@link Sala}; cambia la pinta. Va en su propia caja, lejos de la estación, y se construye con las fases de su noche.
 */
public final class Garita {
    /** Cómo se llama en {@code /slender build}. */
    public static final String ID = "garita";
    private static final int X = 6;
    private static final int Z1 = Sala.box().min().z();
    private static final int Z2 = Sala.box().max().z();
    private static final int TOP = Sala.box().max().y();
    /** El medio del círculo de listos, del altar y de la mesa. */
    private static final int MID = 30;
    private static final String TILE = "waxed_weathered_cut_copper";

    /** Una taquilla: dónde está, de qué color es y qué hay dentro, en dos líneas de cartel. */
    private record Locker(int z, String block, String name, String first, String second) {
    }

    private static final List<Locker> LOCKERS = List.of(new Locker(33, "red_concrete", "ROJA", "Linterna", "de Xosé"),
            new Locker(34, "blue_concrete", "AZUL", "Plano de", "evacuación"), new Locker(35, "yellow_concrete", "AMARILLA", "Termo", "de café"),
            new Locker(36, "green_concrete", "VERDE", "Extintor", ""));

    private Garita() {
    }

    /** ¿Está construida ahí? El mundo lo dice: no hay fichero que se pueda quedar viejo. */
    public static boolean standing(World w, BlockPos origin) {
        BlockPos h = Sala.hatStand();
        return w.getBlockAt(origin.x() + h.x(), origin.y() + h.y(), origin.z() + h.z()).getType() == Material.LECTERN;
    }

    public static void build(Builder b) {
        shell(b);
        meetingPoint(b);
        board(b);
        shrine(b);
        desk(b);
        lockers(b);
        exit(b);
        lights(b);
    }

    /** Azulejo verde hasta la cintura, blanco hasta arriba y dos ventanas a la noche a los lados de la puerta. */
    private static void shell(Builder b) {
        b.fill(-X - 1, -1, Z1, X + 1, -1, Z2, Material.STONE);
        for (int x = -X - 1; x <= X + 1; x++) {
            for (int z = Z1; z <= Z2; z++) {
                b.set(x, 0, z, (x + z & 1) == 0 ? "smooth_stone" : "light_gray_concrete");
                b.set(x, TOP, z, "smooth_quartz");
            }
        }
        for (int y = 1; y < TOP; y++) {
            String wall = y <= 2 ? TILE : y == 3 ? "gray_concrete" : "quartz_bricks";
            b.fill(-X - 1, y, Z1, X + 1, y, Z1, wall);
            b.fill(-X - 1, y, Z2 - 1, X + 1, y, Z2, wall);
            b.fill(-X - 1, y, Z1, -X - 1, y, Z2, wall);
            b.fill(X + 1, y, Z1, X + 1, y, Z2, wall);
        }
        b.air(-X, 1, Z1 + 1, X, TOP - 1, Z2 - 2);
        for (int side : new int[]{-1, 1}) {
            b.fill(3 * side, 2, Z2 - 1, 5 * side, 4, Z2 - 1, "light_gray_stained_glass");
            b.fill(3 * side, 2, Z2, 5 * side, 4, Z2, "black_concrete");
        }
    }

    /** El círculo de listos es el punto de reunión: verde, con las cuatro flechas al medio y luces de emergencia alrededor. */
    private static void meetingPoint(Builder b) {
        b.fill(-2, 0, MID - 2, 2, 0, MID + 2, "green_concrete");
        for (int s : new int[]{-1, 1}) {
            b.set(2 * s, 0, MID, "white_concrete");
            b.set(s, 0, MID, "white_concrete");
            b.set(0, 0, MID + 2 * s, "white_concrete");
            b.set(0, 0, MID + s, "white_concrete");
            for (int t : new int[]{-1, 1}) {
                b.set(3 * s, 0, MID + 3 * t, "verdant_froglight");
            }
            b.set(3 * s, 0, MID, "verdant_froglight");
            b.set(0, 0, MID + 3 * s, "verdant_froglight");
        }
    }

    /** El corcho con los ocho carteles, el libro de las taquillas y el llavero. */
    private static void board(Builder b) {
        b.fill(-3, 2, Z1, 2, 5, Z1, "stripped_spruce_wood");
        for (BlockPos p : Sala.boardSigns()) {
            b.sign(p.x(), p.y(), p.z(), "south", DyeColor.WHITE, "", "", "", "");
        }
        b.sign(-1, 5, Z1 + 1, "south", DyeColor.YELLOW, "", "LA GARITA", "de Xosé", "");
        BlockPos h = Sala.hatStand();
        b.set(h.x(), h.y(), h.z(), "lectern[facing=west]");
        b.sign(X, h.y() + 2, h.z(), "west", DyeColor.YELLOW, "TAQUILLAS", "¿Cuál es la", "tuya? Mira en", "el libro");
        // las llaves: falta la del tejado
        b.fill(3, 2, Z1, 6, 4, Z1, "stripped_spruce_wood");
        for (int x = 3; x <= 6; x++) {
            for (int y = 2; y <= 3; y++) {
                if (x != 5 || y != 3) {
                    b.set(x, y, Z1 + 1, "tripwire_hook[facing=south]");
                }
            }
        }
        b.sign(5, 4, Z1 + 1, "south", DyeColor.WHITE, "LLAVERO", "Falta la del", "tejado", "");
        // el perchero, al otro lado, con la chaqueta puesta a secar
        b.set(-5, 3, Z1 + 1, "light_blue_wall_banner[facing=south]");
        b.sign(-4, 3, Z1 + 1, "south", DyeColor.WHITE, "X. LAMAS", "Sale: 22:45", "Vuelve:", "");
    }

    /** El altar de la vela: un radiador, la vela y los papeles de quien no ha vuelto. */
    private static void shrine(Builder b) {
        for (int z = MID - 1; z <= MID + 1; z++) {
            b.set(-X, 1, z, "smooth_quartz");
        }
        b.set(-X, 2, MID, "candle[candles=1,lit=true]");
        b.set(-X, 2, MID - 1, "white_candle[candles=2,lit=true]");
        b.set(-X, 2, MID + 1, "white_candle[candles=2,lit=true]");
        b.sign(-X, 3, MID, "east", DyeColor.YELLOW, "UNA VELA", "por un", "perdido", "");
        b.sign(-X, 4, MID, "east", DyeColor.GREEN, "", "PUNTO", "DE REUNIÓN", "");
    }

    /** La mesa, con seis cámaras: cinco a oscuras, y en la del tejado, la luz de su linterna. */
    private static void desk(Builder b) {
        for (int z = MID - 2; z <= MID + 1; z++) {
            b.set(X, 1, z, "spruce_stairs[facing=east,half=top,shape=straight]");
        }
        b.set(X, 2, MID - 2, "flower_pot");
        b.set(X, 2, MID + 1, "lantern[hanging=false]");
        b.set(X - 1, 1, MID - 1, "dark_oak_stairs[facing=west,half=bottom,shape=straight]");
        b.fill(X + 1, 3, MID - 2, X + 1, 4, MID, "black_concrete");
        b.set(X + 1, 4, MID, "ochre_froglight");
        b.fill(X, 3, MID - 2, X, 4, MID, "gray_stained_glass");
        b.sign(X, 4, MID + 1, "west", DyeColor.WHITE, "CÁMARA 6", "Tejado", "sigue de ronda", "");
        b.sign(X, 3, MID + 1, "west", DyeColor.WHITE, "CÁMARAS 1 A 5", "sin imagen:", "agua", "");
    }

    /** Las cuatro taquillas de las que sale el objeto de cada uno. */
    private static void lockers(Builder b) {
        for (Locker l : LOCKERS) {
            b.fill(X + 1, 1, l.z(), X + 1, 2, l.z(), l.block());
            b.fill(X, 1, l.z(), X, 2, l.z(), "iron_trapdoor[facing=west,half=bottom,open=true]");
            b.set(X + 1, 3, l.z(), l.block());
            b.sign(X, 3, l.z(), "west", DyeColor.WHITE, l.name(), l.first(), l.second(), "");
        }
    }

    /** La puerta, donde siempre: un hueco con negro detrás. */
    private static void exit(Builder b) {
        b.fill(-1, 1, Z2 - 1, 1, 3, Z2 - 1, "gray_concrete");
        b.air(0, 1, Z2 - 1, 0, 2, Z2 - 1);
        b.fill(0, 1, Z2, 0, 2, Z2, "black_concrete");
        b.sign(0, 4, Z2 - 2, "north", DyeColor.RED, "", "SALIDA", "a la estación", "");
    }

    /** Fluorescentes: dos filas de tubos pegados al techo. */
    private static void lights(Builder b) {
        for (int z : new int[]{26, 29, 32, 35}) {
            for (int side : new int[]{-1, 1}) {
                for (int x = 2; x <= 5; x++) {
                    b.set(x * side, TOP - 1, z, "end_rod[facing=east]");
                }
            }
        }
    }
}
