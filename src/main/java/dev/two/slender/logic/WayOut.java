package dev.two.slender.logic;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Zone;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * El camino andando hasta la salida (1.16): desde cada sitio al que se llega desde los spawns, cuánto queda y por
 * dónde seguir. Se anda como en tools/hogwarts/hogwarts/reach.py (alturas en 1/16 de bloque, salto de uno y cuarto) y
 * además se nada. Saltar desde más de 3 bloques solo se indica si no hay otro camino. También el camino a cualquier otro
 * sitio (1.21, {@link #to}). Puro: se calcula fuera del hilo principal.
 */
public final class WayOut {
    /** La forma de cada celda (BlockShape); lo que no se conozca, vacío. */
    public interface Cells {
        int shape(int x, int y, int z);
    }

    /** Las columnas por las que se puede andar (en Terrenos, no salirse del lago). */
    public interface Columns {
        boolean allowed(int x, int z);
    }

    /** Bloques que quedan, esfuerzo (nadando cuenta más: es para el tiempo) y hacia qué punto ir ahora. */
    public record Way(double distance, double effort, double x, double y, double z) {
    }

    /** Un sitio de pie: lo que cuesta ir desde él a donde se va (nadando, más) y lo que le queda a la salida (1.21). */
    public record Cell(double x, double y, double z, double walk, double toExit) {
    }

    /** Lo que se sabe de un sitio (1.19): con salida, sin ella o nada (en el aire, o encima de algo que no se pisa). */
    public enum Place { OUT, TRAPPED, UNKNOWN }

    private static final int PLAYER = 29;
    private static final int JUMP = 20;
    private static final double SWIM_COST = 2.2;
    private static final double DIAGONAL = Math.sqrt(2);
    /** Una caída mayor (en 1/16) solo compensa si ahorra más de estos bloques: la flecha no manda saltar al vacío. */
    private static final int HIGH_DROP = 48;
    private static final float DROP_PENALTY = 200;
    /** Cuántos pasos por delante se miran para apuntar. */
    private static final int LOOK = 10;
    /** Medio cuerpo del jugador, y a cuánto de sus pies puede quedar lo que pisa (nadando, la casilla de debajo). */
    private static final double HALF_BODY = 0.3;
    private static final double UNDERFOOT = 1.0;

    private final int[] xs;
    private final int[] zs;
    private final int[] heights;
    /** Desde dónde se puede llegar a cada sitio de un paso. */
    private final List<List<Edge>> back;
    private final Paths out;
    private final Map<Long, List<Integer>> columns = new HashMap<>();

    private WayOut(Nodes nodes, List<List<Edge>> back, Paths out) {
        this.xs = nodes.x.toArray();
        this.zs = nodes.z.toArray();
        this.heights = nodes.s.toArray();
        this.back = back;
        this.out = out;
        for (int i = 0; i < this.xs.length; i++) {
            this.columns.computeIfAbsent(column(this.xs[i], this.zs[i]), k -> new ArrayList<>()).add(i);
        }
    }

    /** Cuántos sitios donde estar de pie se han encontrado. */
    public int size() {
        return this.xs.length;
    }

    /** Los sitios de pie a menos de radius (en plano) desde los que se llega a la salida: {x, y, z} de los pies (1.17). */
    public List<double[]> around(double x, double y, double z, double radius) {
        List<double[]> out = new ArrayList<>();
        for (int cx = (int) Math.floor(x - radius); cx <= x + radius; cx++) {
            for (int cz = (int) Math.floor(z - radius); cz <= z + radius; cz++) {
                if (Math.hypot(cx + 0.5 - x, cz + 0.5 - z) <= radius) {
                    for (int i : this.columns.getOrDefault(column(cx, cz), List.of())) {
                        if (this.out.reaches(i)) {
                            out.add(new double[]{cx + 0.5, this.heights[i] / 16.0, cz + 0.5});
                        }
                    }
                }
            }
        }
        return out;
    }

    /** ¿Se llega a la salida desde donde está? Cuenta solo lo que pisa: el borde de un hoyo no saca a quien está dentro. */
    public Place place(double x, double y, double z) {
        int best = -1;
        double gap = UNDERFOOT;
        for (int cx = (int) Math.floor(x - HALF_BODY); cx <= x + HALF_BODY; cx++) {
            for (int cz = (int) Math.floor(z - HALF_BODY); cz <= z + HALF_BODY; cz++) {
                for (int n : this.columns.getOrDefault(column(cx, cz), List.of())) {
                    double dy = Math.abs(this.heights[n] / 16.0 - y);
                    if (dy < gap - 1e-6 || dy <= gap + 1e-6 && this.out.reaches(n)) {
                        best = n;
                        gap = dy;
                    }
                }
            }
        }
        return best < 0 ? Place.UNKNOWN : this.out.reaches(best) ? Place.OUT : Place.TRAPPED;
    }

    /**
     * Los trozos de 16×16×16 por donde se anda con salida, y los de alrededor (x, y y z de trozo): ahí están las lámparas y
     * las puertas que importan (1.19).
     */
    public Set<BlockPos> sections() {
        Set<BlockPos> walked = new HashSet<>();
        for (int i = 0; i < this.xs.length; i++) {
            if (this.out.reaches(i)) {
                walked.add(new BlockPos(this.xs[i] >> 4, this.heights[i] >> 8, this.zs[i] >> 4));
            }
        }
        Set<BlockPos> out = new HashSet<>();
        for (BlockPos s : walked) {
            for (int i = 0; i < 27; i++) {
                out.add(s.offset(i % 3 - 1, i / 3 % 3 - 1, i / 9 - 1));
            }
        }
        return out;
    }

    private static long column(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /**
     * @param starts  dónde aparecen los jugadores
     * @param bounds  columnas del mapa; su y mínima es la altura a la que se devuelve a quien cae
     * @param exit    la caja de salida, con la verja ya abierta en cells
     * @param allowed columnas permitidas además de estar dentro de bounds
     */
    public static WayOut compute(Cells cells, List<BlockPos> starts, Zone bounds, Zone exit, Columns allowed) {
        Walk walk = new Walk(cells, bounds, allowed);
        Nodes nodes = new Nodes();
        for (BlockPos start : starts) {
            int s = walk.standing(start.x(), start.y(), start.z());
            if (s != Integer.MIN_VALUE) {
                nodes.id(start.x(), start.z(), s);
            }
        }
        List<int[]> steps = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            steps.add(walk.moves(nodes, i));
        }
        return distances(nodes, steps, walk, exit);
    }

    /** En diagonal solo si los dos lados de la esquina están libres. */
    private static WayOut distances(Nodes nodes, List<int[]> steps, Walk walk, Zone exit) {
        int size = nodes.size();
        List<List<Edge>> back = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            back.add(new ArrayList<>(4));
        }
        Map<Integer, Integer> corners = new HashMap<>();
        for (int i = 0; i < size; i++) {
            corners.clear();
            for (int m : steps.get(i)) {
                back.get(m).add(walk.edge(nodes, i, m, 1));
                for (int k : steps.get(m)) {
                    if (nodes.x.get(k) != nodes.x.get(i) && nodes.z.get(k) != nodes.z.get(i)) {
                        int side = nodes.x.get(m) == nodes.x.get(i) ? 1 : 2;
                        corners.merge(k, side, (a, b) -> a | b);
                    }
                }
            }
            for (Map.Entry<Integer, Integer> corner : corners.entrySet()) {
                if (corner.getValue() == 3) {
                    back.get(corner.getKey()).add(walk.edge(nodes, i, corner.getKey(), DIAGONAL));
                }
            }
        }
        List<Integer> goals = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            int x = nodes.x.get(i);
            int z = nodes.z.get(i);
            int s = nodes.s.get(i);
            if (x >= exit.min().x() && x <= exit.max().x() && z >= exit.min().z() && z <= exit.max().z()
                    && s > (exit.min().y() - 1) * 16 && s <= exit.max().y() * 16 + 16) {
                goals.add(i);
            }
        }
        return new WayOut(nodes, back, search(back, goals, Float.POSITIVE_INFINITY));
    }

    /** Dijkstra hacia atrás desde donde se quiere llegar, sin pasar de limit. */
    private static Paths search(List<List<Edge>> back, List<Integer> goals, float limit) {
        int size = back.size();
        float[] cost = new float[size];
        float[] distance = new float[size];
        float[] effort = new float[size];
        int[] next = new int[size];
        Arrays.fill(cost, Float.POSITIVE_INFINITY);
        Arrays.fill(distance, Float.POSITIVE_INFINITY);
        Arrays.fill(next, -1);
        PriorityQueue<Visit> queue = new PriorityQueue<>((a, b) -> Float.compare(a.cost, b.cost));
        for (int goal : goals) {
            cost[goal] = 0;
            distance[goal] = 0;
            queue.add(new Visit(goal, 0));
        }
        while (!queue.isEmpty()) {
            Visit at = queue.poll();
            if (at.cost > cost[at.node]) {
                continue;
            }
            for (Edge from : back.get(at.node)) {
                float through = at.cost + from.cost;
                if (through < cost[from.node] && through <= limit) {
                    cost[from.node] = through;
                    distance[from.node] = distance[at.node] + from.distance;
                    effort[from.node] = effort[at.node] + from.effort;
                    next[from.node] = at.node;
                    queue.add(new Visit(from.node, through));
                }
            }
        }
        return new Paths(distance, effort, next);
    }

    /** El camino desde donde están los pies; vacío si desde ahí no se conoce ninguno. */
    public Optional<Way> from(double x, double y, double z) {
        return this.way(this.out, x, y, z);
    }

    /**
     * El camino a otro sitio (1.21), desde los que quedan a menos de limit; una caída larga no es camino. Vacío si ahí no se
     * pisa.
     */
    public Optional<Approach> to(double x, double y, double z, double limit) {
        int goal = this.near(x, y, z, i -> true);
        return goal < 0 ? Optional.empty() : Optional.of(new Approach(goal, search(this.back, List.of(goal), (float) limit)));
    }

    /** Cómo se llega andando a un sitio que no es la salida. */
    public final class Approach {
        private final int goal;
        private final Paths paths;

        private Approach(int goal, Paths paths) {
            this.goal = goal;
            this.paths = paths;
        }

        /** Dónde es: {x, y, z} de los pies. */
        public double[] place() {
            return WayOut.this.feet(this.goal);
        }

        /** Los sitios desde los que cuesta llegar entre min y max, y desde los que también se llega a la salida. */
        public List<Cell> cells(double min, double max) {
            List<Cell> cells = new ArrayList<>();
            for (int i = 0; i < WayOut.this.size(); i++) {
                if (this.paths.reaches(i) && this.paths.effort[i] >= min && this.paths.effort[i] <= max && WayOut.this.out.reaches(i)) {
                    double[] at = WayOut.this.feet(i);
                    cells.add(new Cell(at[0], at[1], at[2], this.paths.effort[i], WayOut.this.out.distance[i]));
                }
            }
            return cells;
        }

        /** Por dónde seguir; vacío si está más lejos de lo que se miró. */
        public Optional<Way> from(double x, double y, double z) {
            return WayOut.this.way(this.paths, x, y, z);
        }
    }

    private double[] feet(int node) {
        return new double[]{this.xs[node] + 0.5, this.heights[node] / 16.0, this.zs[node] + 0.5};
    }

    private Optional<Way> way(Paths paths, double x, double y, double z) {
        int start = this.near(x, y, z, paths::reaches);
        if (start < 0) {
            return Optional.empty();
        }
        int[] path = new int[LOOK + 1];
        int length = 0;
        for (int n = start; n >= 0 && length < path.length; n = paths.next[n]) {
            path[length++] = n;
        }
        double[] aim = this.feet(path[this.aim(x, z, path, length)]);
        return Optional.of(new Way(paths.distance[start], paths.effort[start], aim[0], aim[1], aim[2]));
    }

    /** El sitio de pie más cercano de los que valgan. */
    private int near(double x, double y, double z, IntPredicate fits) {
        int cx = (int) Math.floor(x);
        int cz = (int) Math.floor(z);
        for (int r = 0; r <= 2; r++) {
            int best = -1;
            double score = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    for (int n : this.columns.getOrDefault(column(cx + dx, cz + dz), List.of())) {
                        double dy = Math.abs(this.heights[n] / 16.0 - y);
                        double d = Math.hypot(this.xs[n] + 0.5 - x, this.zs[n] + 0.5 - z) + dy;
                        if (dy <= 2.5 && d < score && fits.test(n)) {
                            best = n;
                            score = d;
                        }
                    }
                }
            }
            if (best >= 0) {
                return best;
            }
        }
        return -1;
    }

    /** El paso más lejano del camino al que se puede ir casi en línea recta, sin cortar esquinas. */
    private int aim(double x, double z, int[] path, int length) {
        int best = Math.min(2, length - 1);
        for (int k = best + 1; k < length; k++) {
            double tx = this.xs[path[k]] + 0.5;
            double tz = this.zs[path[k]] + 0.5;
            for (int j = 1; j < k; j++) {
                if (off(this.xs[path[j]] + 0.5, this.zs[path[j]] + 0.5, x, z, tx, tz) > 0.8) {
                    return best;
                }
            }
            best = k;
        }
        return best;
    }

    /** Distancia del punto (px, pz) al segmento de (ax, az) a (bx, bz). */
    private static double off(double px, double pz, double ax, double az, double bx, double bz) {
        double dx = bx - ax;
        double dz = bz - az;
        double len = dx * dx + dz * dz;
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / len));
        return Math.hypot(px - ax - t * dx, pz - az - t * dz);
    }

    /** Un paso hacia atrás: desde node, con lo que pesa al elegir camino, sus bloques y su esfuerzo. */
    private record Edge(int node, float cost, float distance, float effort) {
    }

    private record Visit(int node, float cost) {
    }

    /** Lo que queda desde cada sitio hasta donde se va, en bloques y en esfuerzo, y el siguiente paso. */
    private record Paths(float[] distance, float[] effort, int[] next) {
        boolean reaches(int node) {
            return Float.isFinite(this.distance[node]);
        }
    }

    private static final class Ints {
        private int[] data = new int[1024];
        private int size;

        void add(int value) {
            if (this.size == this.data.length) {
                this.data = Arrays.copyOf(this.data, this.size * 2);
            }
            this.data[this.size++] = value;
        }

        int get(int i) {
            return this.data[i];
        }

        int[] toArray() {
            return Arrays.copyOf(this.data, this.size);
        }
    }

    private static final class Nodes {
        final Ints x = new Ints();
        final Ints z = new Ints();
        final Ints s = new Ints();
        private final Map<Key, Integer> ids = new HashMap<>();

        private record Key(int x, int z, int s) {
        }

        int id(int x, int z, int s) {
            return this.ids.computeIfAbsent(new Key(x, z, s), k -> {
                this.x.add(x);
                this.z.add(z);
                this.s.add(s);
                return this.x.size - 1;
            });
        }

        int size() {
            return this.x.size;
        }
    }

    /** Las reglas de andar, las de _Walk en reach.py. */
    private static final class Walk {
        private final Cells cells;
        private final Zone bounds;
        private final Columns allowed;
        private final int floor;
        private final Map<Nodes.Key, int[]> surfaces = new HashMap<>();

        Walk(Cells cells, Zone bounds, Columns allowed) {
            this.cells = cells;
            this.bounds = bounds;
            this.allowed = allowed;
            this.floor = bounds.min().y() * 16;
        }

        private int at(int x, int y, int z) {
            int shape = this.cells.shape(x, y, z);
            if (!BlockShape.blocks(shape) && BlockShape.climbable(this.at(x, y - 1, z))) {
                return BlockShape.asLadder(shape);   // trampilla sobre una escalera: abierta, se trepa
            }
            return shape;
        }

        private boolean inside(int x, int z) {
            return x >= this.bounds.min().x() && x <= this.bounds.max().x() && z >= this.bounds.min().z()
                    && z <= this.bounds.max().z() && this.allowed.allowed(x, z);
        }

        /** ¿Cabe el jugador entre las alturas a y b? */
        private boolean free(int x, int z, int a, int b) {
            for (int cy = (a >> 4) - 1; cy <= (b - 1) >> 4; cy++) {
                int shape = this.at(x, cy, z);
                int hi = BlockShape.hi(shape);
                if (BlockShape.blocks(shape) && hi > 0 && cy * 16 + BlockShape.lo(shape) < b && cy * 16 + hi > a) {
                    return false;
                }
            }
            return true;
        }

        /** Alturas donde estar de pie cuyo píxel cae en la sección sy (16 bloques), de menor a mayor. */
        private int[] surfaces(int x, int z, int sy) {
            Nodes.Key key = new Nodes.Key(x, z, sy);
            int[] out = this.surfaces.get(key);
            if (out == null) {
                java.util.TreeSet<Integer> found = new java.util.TreeSet<>();
                for (int cy = sy * 16 - 2; cy < sy * 16 + 16; cy++) {
                    int shape = this.at(x, cy, z);
                    int hi = BlockShape.hi(shape);
                    if (hi > 0 && (cy * 16 + hi) >> 8 == sy && this.free(x, z, cy * 16 + hi, cy * 16 + hi + PLAYER)) {
                        found.add(cy * 16 + hi);
                    }
                    if (BlockShape.climbable(shape) && cy >> 4 == sy && this.free(x, z, cy * 16, cy * 16 + PLAYER)) {
                        found.add(cy * 16);
                    }
                }
                out = found.stream().mapToInt(Integer::intValue).toArray();
                this.surfaces.put(key, out);
            }
            return out;
        }

        /** Los pies en la columna, a la altura más cercana a la celda y; MIN_VALUE si no hay dónde. */
        int standing(int x, int y, int z) {
            int best = Integer.MIN_VALUE;
            for (int sy = (y - 2) >> 4; sy <= (y + 2) >> 4; sy++) {
                for (int s : this.surfaces(x, z, sy)) {
                    if (best == Integer.MIN_VALUE || Math.abs(s - y * 16) < Math.abs(best - y * 16)) {
                        best = s;
                    }
                }
            }
            return best;
        }

        /** A dónde se puede pasar desde el nodo i (sin diagonales). */
        int[] moves(Nodes nodes, int i) {
            int x = nodes.x.get(i);
            int z = nodes.z.get(i);
            int s = nodes.s.get(i);
            Ints out = new Ints();
            int[][] sides = {{x + 1, z}, {x - 1, z}, {x, z + 1}, {x, z - 1}};
            for (int[] side : sides) {
                int nx = side[0];
                int nz = side[1];
                if (!this.inside(nx, nz)) {
                    continue;
                }
                for (int sy = (s + 1) >> 8; sy <= (s + JUMP) >> 8; sy++) {   // subir andando o saltando
                    for (int t : this.surfaces(nx, nz, sy)) {
                        if (s < t && t <= s + JUMP && this.free(x, z, s + PLAYER, t + PLAYER)) {
                            out.add(nodes.id(nx, nz, t));
                        }
                    }
                }
                for (int sy = s >> 8; sy * 256 + 255 >= this.floor - 16; sy--) {   // seguir al mismo nivel o bajar
                    int below = Integer.MIN_VALUE;
                    for (int t : this.surfaces(nx, nz, sy)) {
                        if (t <= s) {
                            below = t;
                        }
                    }
                    if (below != Integer.MIN_VALUE) {
                        if (below >= this.floor && this.free(nx, nz, below, s + PLAYER)) {
                            out.add(nodes.id(nx, nz, below));
                        }
                        break;
                    }
                }
            }
            if (BlockShape.climbable(this.at(x, s >> 4, z)) && this.free(x, z, s + 16, s + 16 + PLAYER)) {
                out.add(nodes.id(x, z, s + 16));
            }
            if (BlockShape.climbable(this.at(x, (s - 16) >> 4, z)) && s - 16 >= this.floor
                    && this.free(x, z, s - 16, s - 16 + PLAYER)) {
                out.add(nodes.id(x, z, s - 16));
            }
            return out.toArray();
        }

        Edge edge(Nodes nodes, int from, int to, double step) {
            boolean wet = BlockShape.wet(this.at(nodes.x.get(to), nodes.s.get(to) >> 4, nodes.z.get(to)));
            float effort = (float) (wet ? step * SWIM_COST : step);
            boolean high = nodes.s.get(from) - nodes.s.get(to) > HIGH_DROP;
            return new Edge(from, high ? effort + DROP_PENALTY : effort, (float) step, effort);
        }
    }
}
