package dev.two.slender.map;

import java.util.Arrays;
import java.util.Optional;

/**
 * Zona del lago de una sección al aire libre (Terrenos): columnas permitidas, como índices x + z·ancho del schem,
 * llevadas al mundo con el origen (x, z) del schem. Fuera de ella la corriente devuelve a los jugadores.
 */
public final class LakeZone {
    private final int[] cells;
    private final int width;
    private final int length;
    private final int originX;
    private final int originZ;

    public LakeZone(int[] sortedCells, int width, int length, int originX, int originZ) {
        this.cells = sortedCells;
        this.width = width;
        this.length = length;
        this.originX = originX;
        this.originZ = originZ;
    }

    private boolean cell(int sx, int sz) {
        return sx >= 0 && sz >= 0 && sx < this.width && sz < this.length
                && Arrays.binarySearch(this.cells, sx + sz * this.width) >= 0;
    }

    public boolean contains(double wx, double wz) {
        return this.cell((int) Math.floor(wx) - this.originX, (int) Math.floor(wz) - this.originZ);
    }

    /** Columna del mundo {x, z} dentro de la zona más cercana a (wx, wz), buscando hasta maxRadius bloques. */
    public Optional<int[]> nearestInside(double wx, double wz, int maxRadius) {
        int cx = (int) Math.floor(wx);
        int cz = (int) Math.floor(wz);
        int[] best = null;
        double bd = Double.MAX_VALUE;
        int stop = maxRadius;
        for (int r = 0; r <= stop; r++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int x = cx + dx;
                    int z = cz + dz;
                    if (!this.cell(x - this.originX, z - this.originZ)) {
                        continue;
                    }
                    double d = Math.hypot(x + 0.5 - wx, z + 0.5 - wz);
                    if (d < bd) {
                        bd = d;
                        best = new int[]{x, z};
                    }
                }
            }
            if (best != null) {
                // un anillo más lejos (en diagonal) aún puede estar más cerca en línea recta
                stop = Math.min(stop, (int) Math.ceil(r * Math.sqrt(2)) + 1);
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * Columnas del mundo {x, z} del borde (dentro de la zona, con alguna vecina fuera) a ≤ radius de (wx, wz): ahí se
     * pinta el muro de niebla (1.12).
     */
    public java.util.List<int[]> edgeNear(double wx, double wz, double radius) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        int r = (int) Math.ceil(radius);
        int cx = (int) Math.floor(wx);
        int cz = (int) Math.floor(wz);
        for (int z = cz - r; z <= cz + r; z++) {
            for (int x = cx - r; x <= cx + r; x++) {
                if (Math.hypot(x + 0.5 - wx, z + 0.5 - wz) > radius) {
                    continue;
                }
                int sx = x - this.originX;
                int sz = z - this.originZ;
                if (this.cell(sx, sz) && (!this.cell(sx + 1, sz) || !this.cell(sx - 1, sz) || !this.cell(sx, sz + 1)
                        || !this.cell(sx, sz - 1))) {
                    out.add(new int[]{x, z});
                }
            }
        }
        return out;
    }

    /** 0 dentro; si no, distancia al centro de la columna de dentro más cercana (maxRadius + 1 si no hay). */
    public double distanceOutside(double wx, double wz, int maxRadius) {
        if (this.contains(wx, wz)) {
            return 0;
        }
        return this.nearestInside(wx, wz, maxRadius).map(c -> Math.hypot(c[0] + 0.5 - wx, c[1] + 0.5 - wz))
                .orElse((double) maxRadius + 1);
    }
}
