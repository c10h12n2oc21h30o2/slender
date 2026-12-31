package dev.two.slender.hub;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Builder;
import dev.two.slender.map.Hub;
import dev.two.slender.map.Zone;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.bukkit.DyeColor;
import org.bukkit.Material;

public final class HubBuilder {
    public static final BlockPos ORIGIN = new BlockPos(-2000, 64, 0);
    public static final int RADIUS = 41;
    private static final int[] ARCH_X = new int[]{-25, -15, -5, 5, 15, 25};
    private static final String[] ARCH_MAP = new String[]{null, "bosque", "sanatorio", "maizal", "instituto", null};
    private static final String[] ARCH_LABEL = new String[]{"???", "BOSQUE", "SANATORIO", "MAIZAL", "INSTITUTO", "???"};
    private static final DyeColor[] ARCH_COLOR;
    private static final Material[] WALL;
    private static final String[] WEEDS;

    private HubBuilder() {
    }

    public static Hub build(Builder x1, String world) {
        ground(x1);
        walls(x1);
        tunnels(x1);
        platform(x1);
        tracks(x1);
        station(x1);
        Zone exit = exitRoom(x1);
        Map<String, Zone> arches = arches(x1);
        Sala.build(x1);
        wagon(x1);
        yard(x1);
        LinkedHashMap<String, Zone> doors = new LinkedHashMap<>(arches);
        doors.putAll(Anden934.build(x1));
        return new Hub(world, x1.loc(0.0, 2.0, 3.0, 0.0F), exit, doors);
    }

    /** La puerta de un mapa que tiene su arco en la estación, donde lo deja {@link #arches}. */
    public static Optional<Zone> arch(String map) {
        for (int n = 0; n < ARCH_X.length; n++) {
            if (map.equals(ARCH_MAP[n])) {
                return Optional.of(archDoor(ORIGIN, ARCH_X[n]));
            }
        }
        return Optional.empty();
    }

    /** La estación con la puerta de ese mapa abierta; igual que estaba si ya la tenía o si no tiene arco (1.22). */
    public static Hub opened(Hub hub, String map) {
        return hub.doors().containsKey(map) ? hub : arch(map).map(door -> hub.withDoor(map, door)).orElse(hub);
    }

    private static Zone archDoor(BlockPos origin, int x) {
        return Zone.of(origin.offset(x - 1, 1, 18), origin.offset(x + 1, 3, 19));
    }

    private static void stone(Builder x1, int y1, int z1, int x2, int y2, int z2, int n) {
        for(int x = Math.min(y1, y2); x <= Math.max(y1, y2); ++x) {
            for(int y = Math.min(z1, z2); y <= Math.max(z1, z2); ++y) {
                for(int z = Math.min(x2, n); z <= Math.max(x2, n); ++z) {
                    x1.set(x, y, z, x1.pick(WALL));
                }
            }
        }

    }

    private static void weed(Builder b, int x, int z) {
        b.set(x, 0, z, Material.COARSE_DIRT);
        b.set(x, 1, z, (String)(b.pick(WEEDS)));
    }

    private static void ground(Builder b) {
        for(int x = -35; x <= 35; ++x) {
            for(int z = -25; z <= 21; ++z) {
                b.set(x, 0, z, (Material)(b.pick(Material.COARSE_DIRT, Material.COARSE_DIRT, Material.GRAVEL, Material.DIRT, Material.PODZOL, Material.ROOTED_DIRT)));
            }
        }

    }

    private static void walls(Builder x1) {
        stone(x1, -35, 1, -25, 35, 9, -25);
        stone(x1, -35, 1, 20, 35, 9, 21);
        stone(x1, -35, 1, -25, -35, 9, 21);
        stone(x1, 35, 1, -25, 35, 9, 21);
        x1.fill(-35, 10, -25, 35, 13, -25, Material.BARRIER);
        x1.fill(-35, 10, 21, 35, 13, 21, Material.BARRIER);
        x1.fill(-35, 10, -25, -35, 13, 21, Material.BARRIER);
        x1.fill(35, 10, -25, 35, 13, 21, Material.BARRIER);

        for(int i = 0; i < 28; ++i) {
            int range = x1.range(-34, 34);
            int n = x1.range(6, 9);
            int range2 = x1.range(2, 5);

            for(int y = n; y > n - range2; --y) {
                x1.set(range, y, -24, "vine[north=true]");
            }
        }

    }

    private static void tunnels(Builder x1) {
        int[] a = new int[]{-1, 1};
        int length = a.length;

        for(int i = 0; i < length; ++i) {
            int x2 = a[i];
            int x = 35 * x2;
            x1.air(x, 1, 9, x, 5, 15);
            int[][] ints = new int[][]{{5, 9}, {5, 10}, {5, 14}, {5, 15}, {4, 9}, {4, 15}};
            int y1 = ints.length;

            for(int j = 0; j < y1; ++j) {
                int[] c = ints[j];
                x1.set(x, c[0], c[1], x1.pick(WALL));
            }

            for(int j = 1; j <= 5; ++j) {
                y1 = x + j * x2;
                stone(x1, y1, 1, 8, y1, 6, 8);
                stone(x1, y1, 1, 16, y1, 6, 16);
                stone(x1, y1, 6, 9, y1, 6, 15);
                x1.fill(y1, 0, 8, y1, 0, 16, Material.GRAVEL);
                x1.air(y1, 1, 9, y1, 5, 15);
                x1.set(y1, 1, 10, "rail[shape=east_west]");
                x1.set(y1, 1, 14, "rail[shape=east_west]");
            }

            x1.fill(x + 6 * x2, 0, 8, x + 6 * x2, 6, 16, Material.BLACK_CONCRETE);
            x1.fill(x + x2, 1, 9, x + x2, 5, 15, Material.BARRIER);
        }

    }

    private static void platform(Builder b) {
        b.fill(-30, 0, -2, 30, 0, 7, Material.STONE);

        int x;
        int z;
        for(x = -30; x <= 30; ++x) {
            for(z = -2; z <= 7; ++z) {
                b.set(x, 1, z, (Material)(z == 7 ? Material.SMOOTH_SANDSTONE : b.pick(Material.SMOOTH_STONE, Material.SMOOTH_STONE, Material.SMOOTH_STONE, Material.POLISHED_ANDESITE, Material.ANDESITE, Material.CRACKED_STONE_BRICKS)));
            }
        }

        for(x = -28; x <= 28; x += 8) {
            boolean ok = x == -28 || x == 20;
            b.fill(x, 2, 5, x, ok ? 3 : 4, 5, "dark_oak_fence");
            if (!ok) {
                b.set(x, 5, 5, "lantern[hanging=false]");
            }
        }

        int[] a = new int[]{-9, 7, 15};
        z = a.length;

        for(int i = 0; i < z; ++i) {
            int n = a[i];

            for(int j = n; j < n + 3; ++j) {
                b.stairs(j, 2, 1, "spruce_stairs", "north");
            }
        }

        b.set(-1, 2, 6, "barrel[facing=up]");
        b.set(11, 2, 0, "barrel[facing=north]");
        b.set(12, 2, 0, "chest[facing=south]");

        for(x = -34; x <= 34; ++x) {
            if (x < -24 || x > -6) {
                b.fill(x, 1, -3, x, 2, -3, "dark_oak_fence[east=true,west=true]");
            }
        }

        b.fill(-2, 2, -2, 2, 4, -2, Material.DARK_OAK_PLANKS);
        b.sign(0, 4, -1, "south", DyeColor.WHITE, "ESTACIÓN DE", "VALDEMORA", "- andén 1 -", "");
        b.sign(-1, 3, -1, "south", DyeColor.WHITE, "Cruza las vías", "y entra en un", "arco para", "jugar");
        b.sign(1, 3, -1, "south", DyeColor.RED, "SE BUSCA", "Íñigo Varela", "salió al bosque", "y no volvió");
        b.sign(0, 2, -1, "south", DyeColor.GRAY, "La puerta", "SALIDA de la", "estación te", "lleva a casa");
    }

    private static void tracks(Builder b) {
        int x;
        for(x = -34; x <= 34; ++x) {
            for(int z = 8; z <= 16; ++z) {
                b.set(x, 0, z, (Material)(b.chance(0.85) ? Material.GRAVEL : Material.COARSE_DIRT));
            }
        }

        for(x = -35; x <= 35; ++x) {
            if (!b.chance(0.04)) {
                b.set(x, 1, 10, "rail[shape=east_west]");
            }

            if (!b.chance(0.04)) {
                b.set(x, 1, 14, "rail[shape=east_west]");
            }
        }

        for(x = 0; x < 70; ++x) {
            weed(b, b.range(-34, 34), b.pick(8, 9, 11, 12, 13, 15, 16));
        }

    }

    private static void station(Builder b) {
        b.room(-24, 1, -18, -6, 7, -3, Material.STONE_BRICKS, Material.SPRUCE_PLANKS, Material.DARK_OAK_PLANKS);
        b.wallsMixed(-24, 2, -18, -6, 6, -3, Material.STONE_BRICKS, Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS, Material.MOSSY_STONE_BRICKS);

        int x;
        int length;
        for(x = -25; x <= -5; ++x) {
            for(length = -19; length <= -1; ++length) {
                if (!b.chance(0.06)) {
                    b.set(x, 8, length, "dark_oak_slab[type=bottom]");
                }
            }
        }

        b.air(-16, 2, -3, -14, 4, -3);
        int[] a = new int[]{-21, -20, -19, -11, -10, -9};
        length = a.length;

        int n;
        for(n = 0; n < length; ++n) {
            int x2 = a[n];

            for(int y = 3; y <= 4; ++y) {
                b.set(x2, y, -3, (String)(b.chance(0.4) ? "air" : "iron_bars[east=true,west=true]"));
            }
        }

        b.fill(-23, 2, -12, -19, 2, -12, Material.POLISHED_ANDESITE);
        b.fill(-23, 3, -12, -19, 4, -12, "iron_bars[east=true,west=true]");
        b.sign(-21, 2, -11, "south", DyeColor.WHITE, "TAQUILLA", "", "CERRADA", "");

        for(x = -22; x <= -18; ++x) {
            b.stairs(x, 2, -7, "spruce_stairs", "south");
        }

        for(x = -12; x <= -8; ++x) {
            b.stairs(x, 2, -7, "spruce_stairs", "south");
            b.stairs(x, 2, -11, "spruce_stairs", "north");
        }

        b.sign(-23, 3, -15, "east", DyeColor.WHITE, "DESAPARECIDA", "Lucía Abad", "vista en el", "sanatorio");
        b.sign(-23, 3, -8, "east", DyeColor.WHITE, "DESAPARECIDOS", "familia Roldán", "camino del", "maizal");
        b.sign(-7, 3, -14, "west", DyeColor.RED, "NO MIRES", "AL HOMBRE", "SIN CARA", "");
        b.sign(-7, 3, -9, "west", DyeColor.WHITE, "ÚLTIMO TREN", "02:13", "", "no esperes");
        b.sign(-7, 3, -5, "west", DyeColor.WHITE, "DESAPARECIDO", "Xosé Lamas", "conserje del", "instituto");
        b.sign(-23, 3, -5, "east", DyeColor.WHITE, "DESAPARECIDO", "Argus Filch", "conserje de", "Hogwarts");
        b.set(-20, 6, -8, "lantern[hanging=true]");
        b.set(-10, 6, -14, "lantern[hanging=true]");
        b.set(-15, 6, -16, "soul_lantern[hanging=true]");
        int[][] ints = new int[][]{{-23, -17}, {-7, -17}, {-23, -4}, {-7, -4}, {-15, -10}};
        length = ints.length;

        for(n = 0; n < length; ++n) {
            int[] c = ints[n];
            b.set(c[0], 6, c[1], Material.COBWEB);
        }

        b.sign(-15, 6, -2, "south", DyeColor.WHITE, "", "VALDEMORA", "", "");
    }

    private static Zone exitRoom(Builder b) {
        b.air(-16, 2, -18, -14, 4, -18);
        b.fill(-17, 1, -22, -13, 5, -19, Material.BLACK_CONCRETE);
        b.air(-16, 2, -21, -14, 4, -19);
        b.sign(-15, 5, -17, "south", DyeColor.RED, "", "SALIDA", "", "");
        return Zone.of(b.abs(-16, 2, -21), b.abs(-14, 4, -20));
    }

    private static Map<String, Zone> arches(Builder x1) {
        LinkedHashMap<String, Zone> out = new LinkedHashMap<>();

        int n;
        int x;
        int z;
        for(n = 0; n < ARCH_X.length; ++n) {
            x = ARCH_X[n];
            stone(x1, x - 2, 1, 17, x + 2, 6, 19);
            x1.air(x - 1, 1, 17, x + 1, 4, 19);

            for(z = 17; z <= 19; ++z) {
                x1.set(x - 1, 4, z, (Material)(x1.pick(WALL)));
                x1.set(x + 1, 4, z, (Material)(x1.pick(WALL)));
            }

            x1.fill(x - 1, 0, 17, x + 1, 0, 19, Material.POLISHED_DEEPSLATE);
            x1.fill(x - 1, 1, 20, x + 1, 4, 20, Material.BLACK_CONCRETE);
            x1.set(x, 4, 18, "soul_lantern[hanging=true]");
            x1.sign(x, 5, 16, "north", ARCH_COLOR[n], "", ARCH_LABEL[n], "", "");
            if (ARCH_MAP[n] != null) {
                out.put(ARCH_MAP[n], archDoor(x1.abs(0, 0, 0), x));
            }
        }

        for(n = 0; n < 10; ++n) {
            x = ARCH_X[x1.range(0, ARCH_X.length - 2)] + x1.range(3, 7);
            z = x1.range(6, 9);

            for(int y = z; y > z - x1.range(2, 4); --y) {
                x1.set(x, y, 19, "vine[south=true]");
            }
        }

        return out;
    }

    private static void wagon(Builder b) {
        int[] a = new int[]{-33, -29};
        int length = a.length;

        int n;
        int x;
        for(n = 0; n < length; ++n) {
            x = a[n];
            for (int z : new int[]{8, 12}) {
                b.set(x, 1, z, Material.POLISHED_BLACKSTONE);
            }
        }

        b.fill(-34, 2, 8, -28, 2, 12, Material.OXIDIZED_CUT_COPPER);
        b.walls(-34, 3, 8, -28, 5, 12, Material.WEATHERED_COPPER);
        b.air(-33, 3, 9, -29, 5, 11);
        a = new int[]{-33, -32, -30, -29};
        length = a.length;

        for(n = 0; n < length; ++n) {
            x = a[n];
            b.set(x, 4, 8, "iron_bars[east=true,west=true]");
            b.set(x, 4, 12, "iron_bars[east=true,west=true]");
        }

        b.air(-31, 3, 8, -31, 4, 8);
        b.fill(-34, 6, 8, -28, 6, 12, "oxidized_cut_copper_slab[type=bottom]");
        b.set(-33, 5, 11, Material.COBWEB);
        b.set(-29, 3, 9, Material.COBWEB);
    }

    private static void yard(Builder b) {
        int n;
        int x;
        int z;
        for(n = 0; n < 120; ++n) {
            x = b.range(-34, 34);
            z = b.range(-24, -4);
            if (x < -25 || x > -5 || z < -23) {
                weed(b, x, z);
            }
        }

        for(n = 0; n < 16; ++n) {
            x = b.range(-33, 33);
            z = b.range(-23, -6);
            if (x < -26 || x > -4) {
                int range = b.range(4, 8);
                b.fill(x, 1, z, x, range, z, "spruce_log");
                if (b.chance(0.6)) {
                    b.set(x + 1, range - 1, z, "spruce_log[axis=x]");
                }

                if (b.chance(0.6)) {
                    b.set(x, range - 2, z - 1, "spruce_log[axis=z]");
                }
            }
        }

    }

    static {
        ARCH_COLOR = new DyeColor[]{DyeColor.GRAY, DyeColor.LIME, DyeColor.LIGHT_BLUE, DyeColor.YELLOW, DyeColor.ORANGE, DyeColor.GRAY};
        WALL = new Material[]{Material.STONE_BRICKS, Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS, Material.MOSSY_STONE_BRICKS, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE};
        WEEDS = new String[]{"short_grass", "short_grass", "fern", "dead_bush"};
    }
}
