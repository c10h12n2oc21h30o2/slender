package dev.two.slender.map.builders.instituto;

import dev.two.slender.logic.BlockShape;
import dev.two.slender.map.BlockPos;
import dev.two.slender.map.PageSpot;
import dev.two.slender.map.gen.FloorPlan;
import dev.two.slender.map.gen.Note;
import dev.two.slender.map.gen.PageWall;
import dev.two.slender.map.gen.Place;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Amuebla una planta del instituto sobre su plano (1.22). La altura h va de 0 (el suelo) a 4 (la de las lámparas). Sabe qué
 * no se puede tapar (el paso de las puertas, las pilas, las páginas y los carteles) y apunta lo que se pierde. Puro.
 */
final class Interior {
    /** Dónde van los bloques; con líneas, es un cartel. */
    interface Sink {
        void put(int x, int y, int z, String state, List<String> lines);
    }

    enum Side {
        NORTH(0, -1), SOUTH(0, 1), WEST(-1, 0), EAST(1, 0);

        final int dx;
        final int dz;

        Side(int dx, int dz) {
            this.dx = dx;
            this.dz = dz;
        }

        Side back() {
            return switch (this) {
                case NORTH -> SOUTH;
                case SOUTH -> NORTH;
                case WEST -> EAST;
                case EAST -> WEST;
            };
        }

        String key() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    private static final String INSIDE = ".L";
    private static final String WALLS = "#W%dDE";
    private static final int PLAYER = 3;

    final Random rnd;
    private final FloorPlan plan;
    private final int floor;
    private final Sink sink;
    private final Set<BlockPos> hung = new HashSet<>();
    private final Set<BlockPos> path = new HashSet<>();
    private final List<int[]> wanted = new ArrayList<>();
    private final List<String> lost = new ArrayList<>();

    private Interior(FloorPlan plan, int floor, long seed, Sink sink) {
        this.plan = plan;
        this.floor = floor;
        this.sink = sink;
        this.rnd = new Random(seed);
        for (char c : "dDE".toCharArray()) {
            for (FloorPlan.Cell cell : this.plan.cells(c)) {
                if (cell.floor() == floor) {
                    this.doorway(cell);
                }
            }
        }
    }

    /** Una planta del mapa suelto, con sus pilas, sus páginas y sus carteles. */
    Interior(String building, int floor, Sink sink) {
        this(InstitutoLayout.plan(building), floor, building.hashCode() * 31L + floor, sink);
        for (int[] c : InstitutoLayout.BATTERIES_IN) {
            if (c[0] == floor && this.inside(c[1], c[2])) {
                this.reach(c[1], c[2]);
            }
        }
        for (PageWall p : InstitutoLayout.PAGES) {
            Side face = Side.valueOf(p.facing());
            Place at = InstitutoLayout.place(p.place());
            int x = at.x() + p.dx() + face.dx;
            int z = at.z() + p.dz() + face.dz;
            if (this.hang(x, p.dy(), z)) {
                this.reach(x + face.dx, z + face.dz);
            }
        }
        List<Note> notes = new ArrayList<>(InstitutoLayout.NOTES);
        notes.addAll(InstitutoLayout.signs());
        for (Note n : notes) {
            Place at = InstitutoLayout.place(n.place());
            this.hang(at.x() + n.dx(), n.dy(), at.z() + n.dz());
        }
    }

    /** Una planta alta del A (2 o 3), con las páginas, las pilas y el caldero de la última fase de la noche. */
    static Interior upper(int floor, Sink sink) {
        Interior in = new Interior(UpperA.plan(), floor, 1958L + floor, sink);
        int feet = 2 + floor * InstitutoLayout.STOREY;
        InstitutoSections.Section s = InstitutoSections.DATA.get(4);
        for (int[] c : s.batteries()) {
            if (c[1] == feet) {
                in.reach(c[0], c[2]);
            }
        }
        for (PageSpot p : s.pages()) {
            BlockPos at = p.pos();
            if (in.hang(at.x(), at.y() - 1, at.z())) {
                in.hang(at.x(), at.y(), at.z());     // la luz de la página
                Side face = Side.valueOf(p.facing());
                in.reach(at.x(), at.z());
                in.reach(at.x() + face.dx, at.z() + face.dz);
            }
        }
        for (int d = 0; d < 9 && s.altar().y() == feet; d++) {
            in.reach(s.altar().x() + d % 3 - 1, s.altar().z() + d / 3 - 1);
        }
        return in;
    }

    /** @param dy la altura sobre el suelo de la calle, como en InstitutoLayout: 2 es la de los ojos en la planta baja */
    private boolean hang(int x, int dy, int z) {
        int h = dy - this.floor * InstitutoLayout.STOREY;
        if (h < 0 || h >= InstitutoLayout.STOREY || !this.inside(x, z)) {
            return false;
        }
        this.hung.add(new BlockPos(x, h, z));
        return true;
    }

    private void doorway(FloorPlan.Cell c) {
        boolean alongX = WALLS.indexOf(this.at(c.x() - 1, c.z())) >= 0 && WALLS.indexOf(this.at(c.x() + 1, c.z())) >= 0;
        for (Side s : alongX ? List.of(Side.NORTH, Side.SOUTH) : List.of(Side.WEST, Side.EAST)) {
            if (this.inside(c.x() + s.dx, c.z() + s.dz)) {
                this.keepWalkable(c.x() + 2 * s.dx, c.z() + 2 * s.dz);
                this.reach(c.x() + s.dx, c.z() + s.dz);
            }
        }
    }

    private void keepWalkable(int x, int z) {
        this.path.add(new BlockPos(x, 0, z));
    }

    /** Ahí hay que poder llegar. */
    private void reach(int x, int z) {
        this.keepWalkable(x, z);
        this.wanted.add(new int[]{x, z});
    }

    /** Casillas a las que hay que poder llegar andando: las de las puertas, las pilas y delante de las páginas. */
    List<int[]> wanted() {
        return this.wanted;
    }

    /** Lo que no se ha podido poner, por caer fuera de una sala o en un sitio reservado. */
    List<String> lost() {
        return this.lost;
    }

    char at(int x, int z) {
        return this.plan.at(this.floor, x, z);
    }

    boolean inside(int x, int z) {
        return INSIDE.indexOf(this.at(x, z)) >= 0;
    }

    /** ¿Es una casilla de sala sin nada reservado? */
    boolean free(int x, int z) {
        if (!this.inside(x, z) || this.path.contains(new BlockPos(x, 0, z))) {
            return false;
        }
        for (int h = 1; h <= PLAYER; h++) {
            if (this.hung.contains(new BlockPos(x, h, z))) {
                return false;
            }
        }
        return true;
    }

    private boolean allowed(int x, int h, int z, String state) {
        return this.inside(x, z) && !this.hung.contains(new BlockPos(x, h, z)) && !(h == 4 && this.at(x, z) == 'L')
                && !(h >= 1 && h <= PLAYER && this.path.contains(new BlockPos(x, 0, z)) && BlockShape.hi(BlockShape.of(state)) > 2);
    }

    private void send(int x, int h, int z, String state, List<String> lines) {
        if (this.allowed(x, h, z, state)) {
            this.raw(x, h, z, state, lines);
        } else {
            this.lost.add(state + " en " + x + "," + h + "," + z);
        }
    }

    private void raw(int x, int h, int z, String state, List<String> lines) {
        this.sink.put(x, 1 + this.floor * InstitutoLayout.STOREY + h, z, state, lines);
    }

    void put(int x, int h, int z, String state) {
        this.send(x, h, z, state, null);
    }

    /** El mismo bloque en toda una caja. */
    void fill(int x1, int h1, int z1, int x2, int h2, int z2, String state) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                for (int h = h1; h <= h2; h++) {
                    this.put(x, h, z, state);
                }
            }
        }
    }

    void ground(int x1, int z1, int x2, int z2, String... states) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                if (this.inside(x, z)) {
                    this.raw(x, 0, z, this.pick(states), null);
                }
            }
        }
    }

    /** El fondo bajo el suelo, para los hoyos. */
    void under(int x, int z, String state) {
        this.beyond(x, -1, z, state);
    }

    /** Más abajo del suelo o por encima de las lámparas: ahí el plano no manda, y de no abrir un boquete se encarga quien llama. */
    void beyond(int x, int h, int z, String state) {
        if (h >= 0 && h < InstitutoLayout.STOREY) {
            throw new IllegalArgumentException("dentro de la planta: " + h);
        }
        this.raw(x, h, z, state, null);
    }

    void sign(int x, int h, int z, Side face, String wood, String... lines) {
        this.send(x, h, z, wood + "_wall_sign[facing=" + face.key() + "]", Arrays.asList(lines));
    }

    /** Una foto que cuelga de un cordel, mirando a face. En cada línea caben unas diez letras. */
    void photo(int x, int h, int z, Side face, String... lines) {
        this.send(x, h, z, "pale_oak_hanging_sign[rotation=" + rotation(face) + ",attached=true]", Arrays.asList(lines));
    }

    private static int rotation(Side face) {
        return switch (face) {
            case SOUTH -> 0;
            case WEST -> 4;
            case NORTH -> 8;
            case EAST -> 12;
        };
    }

    /** Un cartel de pie, mirando a face: la tarjeta de un pupitre, un letrero en el suelo. */
    void card(int x, int h, int z, Side face, String wood, String... lines) {
        this.send(x, h, z, wood + "_sign[rotation=" + rotation(face) + "]", Arrays.asList(lines));
    }

    /** Una figura alta y quieta: el traje negro y la cabeza en blanco. */
    void figure(int x, int z) {
        this.fill(x, 1, z, x, 2, z, "polished_blackstone_wall[up=true]");
        this.put(x, 3, z, "diorite_wall[up=true]");
    }

    String pick(String... options) {
        return options[this.rnd.nextInt(options.length)];
    }

    boolean chance(double p) {
        return this.rnd.nextDouble() < p;
    }

    Side anySide() {
        return Side.values()[this.rnd.nextInt(4)];
    }

    // ------------------------------------------------------------------ paredes y techo

    /** Zócalo de azulejo en todas las paredes de dentro, y blanco liso de ahí para arriba. */
    void walls(String low) {
        for (int z = this.plan.minZ(); z <= this.plan.maxZ(); z++) {
            for (int x = this.plan.minX(); x <= this.plan.maxX(); x++) {
                char c = this.at(x, z);
                for (int h = c == '#' ? 1 : 3; h <= 4 && (c == '#' || c == 'd' || c == 'D'); h++) {
                    this.raw(x, h, z, h <= 2 ? low : "white_concrete", null);
                }
            }
        }
    }

    /** Las paredes de dentro de una caja, con lo que haya a elegir en cada altura, de h = 1 a 4. También encima de las puertas. */
    void walls(int x1, int z1, int x2, int z2, String[]... layers) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                char c = this.at(x, z);
                for (int h = c == '#' ? 1 : 3; h <= 4 && (c == '#' || c == 'd' || c == 'D'); h++) {
                    this.raw(x, h, z, this.pick(layers[h - 1]), null);
                }
            }
        }
    }

    /** Un bloque en una pared de dentro: ventanas, vigas y cuadros. */
    void inWall(int x, int h, int z, String state) {
        if (this.at(x, z) != '#' || h < 1 || h > 4) {
            throw new IllegalArgumentException("ahí no hay pared: " + x + "," + h + "," + z);
        }
        this.raw(x, h, z, state, null);
    }

    /** Cambia la puerta de una sala por otra. */
    void frontDoor(int x, int z, String type) {
        if (this.at(x, z) != 'd') {
            throw new IllegalArgumentException("ahí no hay puerta: " + x + "," + z);
        }
        String facing = WALLS.indexOf(this.at(x - 1, z)) >= 0 ? "south" : "east";
        for (int h = 1; h <= 2; h++) {
            this.raw(x, h, z, type + "[facing=" + facing + ",half=" + (h == 1 ? "lower" : "upper") + ",hinge=left,open=false]", null);
        }
    }

    /** Falso techo, con alguna placa caída. */
    void ceiling(int x1, int z1, int x2, int z2, String slab, double missing) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                if (this.at(x, z) == '.' && !this.chance(missing)) {
                    this.put(x, 4, z, slab + "[type=top]");
                }
            }
        }
    }

    // ------------------------------------------------------------------ muebles

    void desk(int x, int z) {
        this.put(x, 1, z, "iron_trapdoor[facing=north,half=top,open=false]");
    }

    void table(int x1, int z1, int x2, int z2, String wood) {
        this.fill(x1, 1, z1, x2, 1, z2, wood + "_slab[type=top]");
    }

    void chair(int x, int z, Side look, String wood) {
        this.stairs(x, 1, z, look.back(), wood, false);
    }

    void stairs(int x, int h, int z, Side facing, String wood, boolean upside) {
        this.put(x, h, z, wood + "_stairs[facing=" + facing.key() + ",half=" + (upside ? "top" : "bottom") + ",shape=straight]");
    }

    void paper(int x, int h, int z) {
        this.put(x, h, z, "heavy_weighted_pressure_plate");
    }

    void candles(int x, int h, int z, String color, int n, boolean lit) {
        this.put(x, h, z, color + "candle[candles=" + n + ",lit=" + lit + "]");
    }

    /** Puerta de dentro de una sala: hay que darle pared a los lados. */
    void door(int x, int z, String type, Side facing, boolean open) {
        for (String half : List.of("lower", "upper")) {
            this.put(x, half.equals("lower") ? 1 : 2, z, type + "[facing=" + facing.key() + ",half=" + half + ",hinge=left,open=" + open + "]");
        }
    }

    /** Taquillas finas pegadas a la pared, mirando a face; se salta lo reservado. */
    void lockers(int x1, int z1, int x2, int z2, Side face) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                if (this.free(x, z)) {
                    for (int h = 1; h <= 2; h++) {
                        this.put(x, h, z, "iron_trapdoor[facing=" + face.key() + ",half=bottom,open=true]");
                    }
                }
            }
        }
    }

    /** Pizarra pegada a la pared, con lo escrito en carteles de cuatro líneas, repartidos a lo largo. */
    void board(int x1, int z1, int x2, int z2, Side face, String[]... texts) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                this.stairs(x, 1, z, face.back(), "dark_oak", true);
                this.fill(x, 2, z, x, 3, z, "black_concrete");
            }
        }
        for (int i = 0; i < texts.length; i++) {
            double t = (i + 1.0) / (texts.length + 1);
            this.sign((int) Math.round(x1 + (x2 - x1) * t) + face.dx, 3, (int) Math.round(z1 + (z2 - z1) * t) + face.dz, face, "dark_oak", texts[i]);
        }
    }

    /** Librería de casillas, con más o menos libros. */
    void books(int x, int h, int z, Side face) {
        StringBuilder s = new StringBuilder("chiseled_bookshelf[facing=" + face.key());
        for (int i = 0; i < 6; i++) {
            s.append(",slot_").append(i).append("_occupied=").append(this.chance(0.55));
        }
        this.put(x, h, z, s.append("]").toString());
    }

    /** Un montón de muebles tirados, de alto h como mucho. */
    void pile(int x, int z, int height) {
        for (int h = 1; h <= height; h++) {
            switch (this.rnd.nextInt(5)) {
                case 0 -> this.put(x, h, z, "iron_trapdoor[facing=" + this.anySide().key() + ",half=top,open=false]");
                case 1 -> this.put(x, h, z, "birch_slab[type=" + this.pick("top", "bottom") + "]");
                case 2 -> this.put(x, h, z, "iron_trapdoor[facing=" + this.anySide().key() + ",half=bottom,open=true]");
                default -> this.stairs(x, h, z, this.anySide(), "birch", this.chance(0.6));
            }
        }
    }

    /** Pisadas de barro por una línea, sin repetir pie. */
    void footprints(int x1, int z1, int x2, int z2) {
        int n = Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1));
        for (int i = 0; i <= n; i += 2) {
            int x = x1 + (x2 - x1) * i / Math.max(1, n) + (z1 != z2 && i % 4 == 0 ? 1 : 0);
            int z = z1 + (z2 - z1) * i / Math.max(1, n) + (z1 == z2 && i % 4 == 0 ? 1 : 0);
            this.ground(x, z, x, z, "packed_mud");
        }
    }
}
