package dev.two.slender.map.builders.instituto;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * El suelo al que llegan los jugadores en cada fase (las casillas de los pies, en coordenadas del plano): ahí van los baúles y ahí
 * puede aparecer él. Sale de la obra y se guarda hecho; si cambia el mapa, InstitutoFloorTest lo vuelve a sacar. Puro.
 */
final class FloorTable {
    private static final int W = 400;
    private static final int L = 450;
    /** La casilla más baja que se puede apuntar. */
    private static final int LOW = -12;

    private FloorTable() {
    }

    static int index(int x, int y, int z) {
        return x < 0 || x >= W || z < 0 || z >= L || y < LOW ? -1 : ((y - LOW) * L + z) * W + x;
    }

    static int x(int index) {
        return index % W;
    }

    static int y(int index) {
        return index / W / L + LOW;
    }

    static int z(int index) {
        return index / W % L;
    }

    static Map<String, int[]> resource(String name) {
        try (InputStream in = FloorTable.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("No está en el jar: " + name);
            }
            return read(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Las casillas van en orden, y de cada una se guarda lo que va desde la anterior. */
    static void write(OutputStream to, Map<String, int[]> floors) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(to))) {
            out.writeInt(floors.size());
            for (Map.Entry<String, int[]> e : floors.entrySet()) {
                int[] cells = e.getValue().clone();
                Arrays.sort(cells);
                out.writeUTF(e.getKey());
                out.writeInt(cells.length);
                int last = 0;
                for (int c : cells) {
                    int step = c - last;
                    last = c;
                    for (; step > 127; step >>>= 7) {
                        out.writeByte(step & 127 | 128);
                    }
                    out.writeByte(step);
                }
            }
        }
    }

    static Map<String, int[]> read(InputStream from) throws IOException {
        Map<String, int[]> out = new LinkedHashMap<>();
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(from, 8192))) {
            for (int n = in.readInt(); n > 0; n--) {
                String id = in.readUTF();
                int[] cells = new int[in.readInt()];
                int last = 0;
                for (int i = 0; i < cells.length; i++) {
                    int step = 0;
                    int b;
                    int shift = 0;
                    do {
                        b = in.readUnsignedByte();
                        step |= (b & 127) << shift;
                        shift += 7;
                    } while (b > 127);
                    last += step;
                    cells[i] = last;
                }
                out.put(id, cells);
            }
        }
        return out;
    }
}
