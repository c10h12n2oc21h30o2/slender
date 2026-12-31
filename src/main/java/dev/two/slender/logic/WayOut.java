package dev.two.slender.logic;

import dev.two.slender.map.BlockPos;
import dev.two.slender.map.Zone;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * El camino andando hasta la salida (1.16): desde cada sitio al que se llega desde los spawns, cuánto queda y por
 * dónde seguir. Se anda como en tools/hogwarts/hogwarts/reach.py (alturas en 1/16 de bloque, salto de uno y cuarto) y
 * además se nada. Saltar desde más de 3 bloques solo se indica si no hay otro camino. También el camino a cualquier otro
 * sitio (1.21, {@link #to}). Todo en listas planas de números: un mapa grande tiene más de cien mil sitios (1.22). Puro: se
 * calcula fuera del hilo principal.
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

    /** Hasta dónde llega de una vez quien va a por alguien, y lo que le queda (1.22). */
    public record Step(double x, double y, double z, double left) {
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
    private final Steps back;
    private final Paths out;
    /** Los sitios de cada columna, seguidos y en orden: los de la columna c van de columnStart[c] a columnStart[c + 1]. */
    private final LongInts columns;
    private final int[] columnStart;
    private final int[] columnNodes;

    private WayOut(Nodes nodes, Steps back, Paths out) {
        this.xs = nodes.x.toArray();
        this.zs = nodes.z.toArray();
        this.heights = nodes.s.toArray();
        this.back = back;
        this.out = out;
        this.columns = new LongInts(this.xs.length);
        int[] of = new int[this.xs.length];
        for (int i = 0; i < of.length; i++) {
            of[i] = this.columns.putIfAbsent(column(this.xs[i], this.zs[i]), this.columns.size());
        }
        this.columnStart = starts(of, this.columns.size());
        this.columnNodes = new int[of.length];
        int[] at = this.columnStart.clone();
        for (int i = 0; i < of.length; i++) {
            this.columnNodes[at[of[i]]++] = i;
        }
    }

    /** Dónde empieza cada grupo si se ponen seguidos; of dice de qué grupo es cada uno. */
    private static int[] starts(int[] of, int groups) {
        int[] start = new int[groups + 1];
        for (int g : of) {
            start[g + 1]++;
        }
        for (int g = 0; g < groups; g++) {
            start[g + 1] += start[g];
        }
        return start;
    }

    /** Los sitios de una columna, de first(x, z) a last(x, z) en columnNodes; ninguno si no se pisa. */
    private int first(int x, int z) {
        int c = this.columns.get(column(x, z));
        return c < 0 ? 0 : this.columnStart[c];
    }

    private int last(int x, int z) {
        int c = this.columns.get(column(x, z));
        return c < 0 ? 0 : this.columnStart[c + 1];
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
                    for (int k = this.first(cx, cz), end = this.last(cx, cz); k < end; k++) {
                        int i = this.columnNodes[k];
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
                for (int k = this.first(cx, cz), end = this.last(cx, cz); k < end; k++) {
                    int n = this.columnNodes[k];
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
        BlockPos last = null;
        for (int i = 0; i < this.xs.length; i++) {
            int x = this.xs[i] >> 4;
            int y = this.heights[i] >> 8;
            int z = this.zs[i] >> 4;
            if (this.out.reaches(i) && (last == null || last.x() != x || last.y() != y || last.z() != z)) {
                last = new BlockPos(x, y, z);
                walked.add(last);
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
        // los pasos de todos, seguidos: los del sitio i van de start[i] a start[i + 1]
        Ints steps = new Ints();
        Ints start = new Ints();
        for (int i = 0; i < nodes.size(); i++) {
            start.add(steps.size);
            walk.moves(nodes, i, steps);
        }
        start.add(steps.size);
        return distances(nodes, steps.data, start.data, walk, exit);
    }

    /** En diagonal solo si los dos lados de la esquina están libres. */
    private static WayOut distances(Nodes nodes, int[] steps, int[] start, Walk walk, Zone exit) {
        int size = nodes.size();
        int[] x = nodes.x.data;
        int[] z = nodes.z.data;
        int[] s = nodes.s.data;
        Ints to = new Ints();
        Ints from = new Ints();
        Ints corners = new Ints();
        Ints sides = new Ints();
        for (int i = 0; i < size; i++) {
            corners.size = 0;
            sides.size = 0;
            for (int a = start[i]; a < start[i + 1]; a++) {
                int m = steps[a];
                to.add(m);
                from.add(Steps.pack(i, false, s[i] - s[m] > HIGH_DROP));
                int side = x[m] == x[i] ? 1 : 2;
                for (int b = start[m]; b < start[m + 1]; b++) {
                    int k = steps[b];
                    if (x[k] != x[i] && z[k] != z[i]) {
                        int at = corners.indexOf(k);
                        if (at < 0) {
                            corners.add(k);
                            sides.add(side);
                        } else {
                            sides.data[at] |= side;
                        }
                    }
                }
            }
            for (int c = 0; c < corners.size; c++) {
                if (sides.data[c] == 3) {
                    int k = corners.data[c];
                    to.add(k);
                    from.add(Steps.pack(i, true, s[i] - s[k] > HIGH_DROP));
                }
            }
        }
        boolean[] wet = new boolean[size];
        Ints goals = new Ints();
        for (int i = 0; i < size; i++) {
            wet[i] = BlockShape.wet(walk.at(x[i], s[i] >> 4, z[i]));
            if (x[i] >= exit.min().x() && x[i] <= exit.max().x() && z[i] >= exit.min().z() && z[i] <= exit.max().z()
                    && s[i] > (exit.min().y() - 1) * 16 && s[i] <= exit.max().y() * 16 + 16) {
                goals.add(i);
            }
        }
        Steps back = Steps.sorted(to.toArray(), from.data, wet);
        return new WayOut(nodes, back, search(back, goals.toArray(), Float.POSITIVE_INFINITY));
    }

    /** Dijkstra hacia atrás desde donde se quiere llegar, sin pasar de limit. */
    private static Paths search(Steps back, int[] goals, float limit) {
        int size = back.wet.length;
        float[] cost = new float[size];
        float[] distance = new float[size];
        float[] effort = new float[size];
        int[] next = new int[size];
        Arrays.fill(cost, Float.POSITIVE_INFINITY);
        Arrays.fill(distance, Float.POSITIVE_INFINITY);
        Arrays.fill(next, -1);
        Queue queue = new Queue();
        for (int goal : goals) {
            cost[goal] = 0;
            distance[goal] = 0;
            queue.add(goal, 0);
        }
        while (queue.size > 0) {
            float so = queue.costs[0];
            int at = queue.poll();
            if (so > cost[at]) {
                continue;
            }
            for (int e = back.start[at]; e < back.start[at + 1]; e++) {
                int from = back.node(e);
                float through = so + back.cost(at, e);
                if (through < cost[from] && through <= limit) {
                    cost[from] = through;
                    distance[from] = distance[at] + back.distance(e);
                    effort[from] = effort[at] + back.effort(at, e);
                    next[from] = at;
                    queue.add(from, through);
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
        return this.toAny(List.of(new double[]{x, y, z}), limit);
    }

    /** El camino al que quede más cerca andando de unos sitios (1.22); los que no se pisan no cuentan. */
    public Optional<Approach> toAny(List<double[]> places, double limit) {
        int[] goals = places.stream().mapToInt(p -> this.near(p[0], p[1], p[2], i -> true)).filter(i -> i >= 0).distinct().toArray();
        return goals.length == 0 ? Optional.empty() : Optional.of(new Approach(goals[0], search(this.back, goals, (float) limit)));
    }

    /** Cómo se llega andando a un sitio que no es la salida, o al más cercano de varios. */
    public final class Approach {
        private final int goal;
        private final Paths paths;

        private Approach(int goal, Paths paths) {
            this.goal = goal;
            this.paths = paths;
        }

        /** Dónde es, si es uno: {x, y, z} de los pies. */
        public double[] place() {
            return WayOut.this.feet(this.goal);
        }

        /** A cuál de los sitios lleva desde ahí: {x, y, z} de los pies (1.22). */
        public Optional<double[]> place(double x, double y, double z) {
            int at = WayOut.this.near(x, y, z, this.paths::reaches);
            if (at < 0) {
                return Optional.empty();
            }
            while (this.paths.next[at] >= 0) {
                at = this.paths.next[at];
            }
            return Optional.of(WayOut.this.feet(at));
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

    /** Para ir a por alguien; cada uno que persiga, con el suyo. */
    public Hunt hunt() {
        return new Hunt();
    }

    /**
     * Quien va andando a por alguien (1.22): por el camino más corto, sin nadar ni saltar desde alto. Se le pregunta cada
     * medio segundo, así que reaprovecha sus cuentas y deja de buscar en cuanto da con él. Para un solo hilo.
     */
    public final class Hunt {
        private final float[] cost = new float[WayOut.this.size()];
        private final int[] next = new int[WayOut.this.size()];
        /** De qué búsqueda es lo que hay en cost y next: así no hay que borrarlos. */
        private final int[] of = new int[WayOut.this.size()];
        private final Queue queue = new Queue();
        private int run;

        private Hunt() {
        }

        /** Avanza hasta blocks por el camino a (tx, ty, tz); vacío si no lo hay o pasa de limit. */
        public Optional<Step> step(double x, double y, double z, double tx, double ty, double tz, double blocks, double limit) {
            int start = WayOut.this.near(x, y, z, i -> true);
            int goal = WayOut.this.near(tx, ty, tz, i -> true);
            if (start < 0 || goal < 0 || !this.search(start, goal, (float) limit)) {
                return Optional.empty();
            }
            double left = blocks;
            int at = start;
            while (at != goal && left > 0) {
                int to = this.next[at];
                double dx = WayOut.this.xs[to] + 0.5 - x;
                double dz = WayOut.this.zs[to] + 0.5 - z;
                double d = Math.hypot(dx, dz);
                if (d > left) {
                    x += dx / d * left;
                    z += dz / d * left;
                    // la altura, la de la casilla en la que ha quedado
                    int on = (int) Math.floor(x) == WayOut.this.xs[to] && (int) Math.floor(z) == WayOut.this.zs[to] ? to : at;
                    return Optional.of(new Step(x, WayOut.this.heights[on] / 16.0, z, this.cost[to] + d - left));
                }
                x += dx;
                z += dz;
                left -= d;
                at = to;
            }
            return Optional.of(new Step(x, WayOut.this.heights[at] / 16.0, z, this.cost[at]));
        }

        private boolean search(int start, int goal, float limit) {
            Steps back = WayOut.this.back;
            this.run++;
            this.queue.size = 0;
            this.reach(goal, 0, -1);
            this.queue.add(goal, 0);
            while (this.queue.size > 0) {
                float so = this.queue.costs[0];
                int at = this.queue.poll();
                if (at == start) {
                    return true;
                }
                if (so > this.cost[at] || back.wet[at]) {
                    continue;       // a donde se nada no se va
                }
                for (int e = back.start[at]; e < back.start[at + 1]; e++) {
                    int from = back.node(e);
                    float through = so + back.distance(e);
                    if (!back.high(e) && through <= limit && (this.of[from] != this.run || through < this.cost[from])) {
                        this.reach(from, through, at);
                        this.queue.add(from, through);
                    }
                }
            }
            return false;
        }

        private void reach(int node, float through, int then) {
            this.of[node] = this.run;
            this.cost[node] = through;
            this.next[node] = then;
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
                    for (int k = this.first(cx + dx, cz + dz), end = this.last(cx + dx, cz + dz); k < end; k++) {
                        int n = this.columnNodes[k];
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
    public static double off(double px, double pz, double ax, double az, double bx, double bz) {
        double dx = bx - ax;
        double dz = bz - az;
        double len = dx * dx + dz * dz;
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / len));
        return Math.hypot(px - ax - t * dx, pz - az - t * dz);
    }

    /**
     * Los pasos hacia atrás: los que llegan al sitio n van seguidos, de start[n] a start[n + 1], y cada uno dice desde dónde
     * viene, si va en diagonal y si es una caída larga.
     *
     * @param wet los sitios donde se nada
     */
    private record Steps(int[] start, int[] from, boolean[] wet) {
        private static final int DIAGONALLY = 1;
        private static final int HIGH = 2;
        private static final float[] STRAIGHT = {1, (float) SWIM_COST};
        private static final float[] ACROSS = {(float) DIAGONAL, (float) (DIAGONAL * SWIM_COST)};

        static int pack(int node, boolean diagonal, boolean high) {
            return node << 2 | (high ? HIGH : 0) | (diagonal ? DIAGONALLY : 0);
        }

        /** Los junta por el sitio al que llegan, sin cambiar el orden en que se encontraron. */
        static Steps sorted(int[] to, int[] from, boolean[] wet) {
            int[] start = starts(to, wet.length);
            int[] at = start.clone();
            int[] sorted = new int[to.length];
            for (int e = 0; e < to.length; e++) {
                sorted[at[to[e]]++] = from[e];
            }
            return new Steps(start, sorted, wet);
        }

        int node(int e) {
            return this.from[e] >>> 2;
        }

        boolean high(int e) {
            return (this.from[e] & HIGH) != 0;
        }

        /** Sus bloques. */
        float distance(int e) {
            return (this.from[e] & DIAGONALLY) != 0 ? ACROSS[0] : STRAIGHT[0];
        }

        /** Los bloques, contando más los que se nadan. */
        float effort(int to, int e) {
            return ((this.from[e] & DIAGONALLY) != 0 ? ACROSS : STRAIGHT)[this.wet[to] ? 1 : 0];
        }

        /** Lo que pesa al elegir camino. */
        float cost(int to, int e) {
            float effort = this.effort(to, e);
            return this.high(e) ? effort + DROP_PENALTY : effort;
        }
    }

    /** Los sitios por visitar, el de menos coste delante; en caso de empate, como java.util.PriorityQueue. */
    private static final class Queue {
        private int[] nodes = new int[1024];
        private float[] costs = new float[1024];
        private int size;

        void add(int node, float cost) {
            if (this.size == this.nodes.length) {
                this.nodes = Arrays.copyOf(this.nodes, this.size * 2);
                this.costs = Arrays.copyOf(this.costs, this.size * 2);
            }
            int k = this.size++;
            while (k > 0) {
                int parent = (k - 1) >>> 1;
                if (cost >= this.costs[parent]) {
                    break;
                }
                this.set(k, this.nodes[parent], this.costs[parent]);
                k = parent;
            }
            this.set(k, node, cost);
        }

        /** Quita el primero y lo devuelve; lo que cuesta, en costs[0] antes de llamar. */
        int poll() {
            int first = this.nodes[0];
            int n = --this.size;
            int node = this.nodes[n];
            float cost = this.costs[n];
            int k = 0;
            while (k < n >>> 1) {
                int child = 2 * k + 1;
                if (child + 1 < n && this.costs[child] > this.costs[child + 1]) {
                    child++;
                }
                if (cost <= this.costs[child]) {
                    break;
                }
                this.set(k, this.nodes[child], this.costs[child]);
                k = child;
            }
            this.set(k, node, cost);
            return first;
        }

        private void set(int k, int node, float cost) {
            this.nodes[k] = node;
            this.costs[k] = cost;
        }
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

        int indexOf(int value) {
            for (int i = 0; i < this.size; i++) {
                if (this.data[i] == value) {
                    return i;
                }
            }
            return -1;
        }

        int[] toArray() {
            return Arrays.copyOf(this.data, this.size);
        }
    }

    /** De un long a un int que no sea negativo, sin crear objetos. */
    private static final class LongInts {
        private long[] keys;
        private int[] values;
        private int size;

        LongInts(int expected) {
            int length = Integer.highestOneBit(Math.max(8, expected)) * 4;
            this.keys = new long[length];
            this.values = new int[length];
            Arrays.fill(this.values, -1);
        }

        int size() {
            return this.size;
        }

        private int slot(long key) {
            long h = key * 0x9E3779B97F4A7C15L;
            int i = (int) (h ^ h >>> 32) & this.keys.length - 1;
            while (this.values[i] >= 0 && this.keys[i] != key) {
                i = i + 1 & this.keys.length - 1;
            }
            return i;
        }

        /** -1 si no está. */
        int get(long key) {
            return this.values[this.slot(key)];
        }

        /** Lo que había, o value si no había nada. */
        int putIfAbsent(long key, int value) {
            int i = this.slot(key);
            if (this.values[i] < 0) {
                this.keys[i] = key;
                this.values[i] = value;
                if (++this.size > this.keys.length / 2) {
                    this.grow();
                }
                return value;
            }
            return this.values[i];
        }

        private void grow() {
            long[] keys = this.keys;
            int[] values = this.values;
            this.keys = new long[keys.length * 2];
            this.values = new int[keys.length * 2];
            Arrays.fill(this.values, -1);
            for (int i = 0; i < keys.length; i++) {
                if (values[i] >= 0) {
                    int slot = this.slot(keys[i]);
                    this.keys[slot] = keys[i];
                    this.values[slot] = values[i];
                }
            }
        }
    }

    private static final class Nodes {
        final Ints x = new Ints();
        final Ints z = new Ints();
        final Ints s = new Ints();
        private final LongInts ids = new LongInts(1 << 14);

        int id(int x, int z, int s) {
            int next = this.x.size;
            int id = this.ids.putIfAbsent(key(x, z, s), next);
            if (id == next) {
                this.x.add(x);
                this.z.add(z);
                this.s.add(s);
            }
            return id;
        }

        /** Las columnas caben en 24 bits (el mundo del plugin no pasa de ocho millones) y la altura, en 16. */
        static long key(int x, int z, int s) {
            return (x & 0xFFFFFFL) << 40 | (z & 0xFFFFFFL) << 16 | s & 0xFFFFL;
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
        /** Las alturas ya buscadas, seguidas: en found, dónde empiezan las de cada columna y sección, con cuántas son delante. */
        private final LongInts found = new LongInts(1 << 15);
        private final Ints heights = new Ints();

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

        /**
         * Alturas donde estar de pie cuyo píxel cae en la sección sy (16 bloques), de menor a mayor: van en heights, detrás de
         * cuántas son.
         */
        private int surfaces(int x, int z, int sy) {
            long key = Nodes.key(x, z, sy);
            int at = this.found.get(key);
            if (at >= 0) {
                return at;
            }
            at = this.heights.size;
            this.heights.add(0);
            for (int cy = sy * 16 - 2; cy < sy * 16 + 16; cy++) {
                int shape = this.at(x, cy, z);
                if (shape == BlockShape.EMPTY) {
                    continue;
                }
                int hi = BlockShape.hi(shape);
                if (hi > 0 && (cy * 16 + hi) >> 8 == sy && this.free(x, z, cy * 16 + hi, cy * 16 + hi + PLAYER)) {
                    this.keep(at, cy * 16 + hi);
                }
                if (BlockShape.climbable(shape) && cy >> 4 == sy && this.free(x, z, cy * 16, cy * 16 + PLAYER)) {
                    this.keep(at, cy * 16);
                }
            }
            this.found.putIfAbsent(key, at);
            return at;
        }

        /** Mete una altura en su sitio, si no estaba. */
        private void keep(int at, int height) {
            int i = this.heights.size;
            while (i > at + 1 && this.heights.data[i - 1] > height) {
                i--;
            }
            if (i > at + 1 && this.heights.data[i - 1] == height) {
                return;
            }
            this.heights.add(height);
            System.arraycopy(this.heights.data, i, this.heights.data, i + 1, this.heights.size - 1 - i);
            this.heights.data[i] = height;
            this.heights.data[at]++;
        }

        /** Los pies en la columna, a la altura más cercana a la celda y; MIN_VALUE si no hay dónde. */
        int standing(int x, int y, int z) {
            int best = Integer.MIN_VALUE;
            for (int sy = (y - 2) >> 4; sy <= (y + 2) >> 4; sy++) {
                int at = this.surfaces(x, z, sy);
                for (int k = at + 1; k <= at + this.heights.data[at]; k++) {
                    int s = this.heights.data[k];
                    if (best == Integer.MIN_VALUE || Math.abs(s - y * 16) < Math.abs(best - y * 16)) {
                        best = s;
                    }
                }
            }
            return best;
        }

        /** Apunta en out a dónde se puede pasar desde el nodo i (sin diagonales). */
        void moves(Nodes nodes, int i, Ints out) {
            int x = nodes.x.get(i);
            int z = nodes.z.get(i);
            int s = nodes.s.get(i);
            for (int side = 0; side < 4; side++) {
                int nx = x + (side == 0 ? 1 : side == 1 ? -1 : 0);
                int nz = z + (side == 2 ? 1 : side == 3 ? -1 : 0);
                if (!this.inside(nx, nz)) {
                    continue;
                }
                for (int sy = (s + 1) >> 8; sy <= (s + JUMP) >> 8; sy++) {   // subir andando o saltando
                    int at = this.surfaces(nx, nz, sy);
                    for (int k = at + 1; k <= at + this.heights.data[at]; k++) {
                        int t = this.heights.data[k];
                        if (s < t && t <= s + JUMP && this.free(x, z, s + PLAYER, t + PLAYER)) {
                            out.add(nodes.id(nx, nz, t));
                        }
                    }
                }
                for (int sy = s >> 8; sy * 256 + 255 >= this.floor - 16; sy--) {   // seguir al mismo nivel o bajar
                    int below = Integer.MIN_VALUE;
                    int at = this.surfaces(nx, nz, sy);
                    for (int k = at + 1; k <= at + this.heights.data[at] && this.heights.data[k] <= s; k++) {
                        below = this.heights.data[k];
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
        }
    }
}
