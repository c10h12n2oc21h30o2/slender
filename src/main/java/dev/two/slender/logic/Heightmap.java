package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Heightmap {
    public static final byte ROAD = 1;
    public static final byte WATER = 2;
    public static final byte PAD = 4;
    public static final byte BANK = 8;
    private static final int[][] DIRS = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private final int r;
    private final int size;
    private final int water;
    private final int[] h;
    private final byte[] tags;

    public Heightmap(int r, int water) {
        this.r = r;
        this.size = r * 2 + 1;
        this.water = water;
        this.h = new int[this.size * this.size];
        this.tags = new byte[this.size * this.size];
    }

    public int radius() {
        return this.r;
    }

    public int waterLevel() {
        return this.water;
    }

    public boolean inside(int x, int z) {
        return Math.abs(x) <= this.r && Math.abs(z) <= this.r;
    }

    private int i(int x, int z) {
        return (x + this.r) * this.size + z + this.r;
    }

    private int edge(int v) {
        return Math.max(-this.r, Math.min(this.r, v));
    }

    public int at(int x, int z) {
        return this.h[this.i(this.edge(x), this.edge(z))];
    }

    public void set(int x, int z, int y) {
        if (this.inside(x, z)) {
            this.h[this.i(x, z)] = y;
        }

    }

    public boolean is(int x, int z, byte tag) {
        return this.inside(x, z) && (this.tags[this.i(x, z)] & tag) != 0;
    }

    public void mark(int x, int z, byte tag) {
        if (this.inside(x, z)) {
            byte[] tags = this.tags;
            int i = this.i(x, z);
            tags[i] |= tag;
        }

    }

    private boolean fixed(int x, int z) {
        return this.is(x, z, (byte)14);
    }

    public void hills(Noise noise, double scale, int octaves, double base, double amplitude, int min, int max) {
        for(int x = -this.r; x <= this.r; ++x) {
            for(int z = -this.r; z <= this.r; ++z) {
                int y = (int)Math.round(base + amplitude * noise.fractal((double)x, (double)z, scale, octaves));
                this.h[this.i(x, z)] = Math.max(min, Math.min(max, y));
            }
        }

    }

    public void flatten(int x, int z, int radius, int y, int blend) {
        for(int i = x - radius - blend; i <= x + radius + blend; ++i) {
            for(int j = z - radius - blend; j <= z + radius + blend; ++j) {
                if (this.inside(i, j) && !this.is(i, j, (byte)2)) {
                    this.blendTo(i, j, Math.hypot((double)(i - x), (double)(j - z)) - radius, y, blend);
                }
            }
        }

    }

    public void flattenRect(int x1, int z1, int x2, int z2, int y, int blend) {
        int n = Math.min(x1, x2);
        int x12 = Math.max(x1, x2);
        int z12 = Math.min(z1, z2);
        int z13 = Math.max(z1, z2);

        for(int x = n - blend; x <= x12 + blend; ++x) {
            for(int z = z12 - blend; z <= z13 + blend; ++z) {
                if (this.inside(x, z) && !this.is(x, z, (byte)2)) {
                    this.blendTo(x, z, (double)Math.max(Math.max(n - x, x - x12), Math.max(z12 - z, z - z13)), y, blend);
                }
            }
        }

    }

    private void blendTo(int x, int z, double outside, int y, int blend) {
        if (outside <= 0.5) {
            this.set(x, z, y);
            this.mark(x, z, (byte)4);
        } else if (!(outside > blend) && !this.is(x, z, (byte)4)) {
            double t = outside / (blend + 1);
            this.set(x, z, (int)Math.round(y + (this.at(x, z) - y) * t));
        }
    }

    private void flood(int x, int z, int y) {
        this.set(x, z, y);
        this.tags[this.i(x, z)] = (byte)((this.tags[this.i(x, z)] | 2) & -9);
    }

    public void channel(int[][] points, int half, int depth) {
        for (double[] a : samples(points)) {
            int cx = (int)Math.round(a[0]);
            int cz = (int)Math.round(a[1]);

            for(int x = cx - half - 3; x <= cx + half + 3; ++x) {
                for(int z = cz - half - 3; z <= cz + half + 3; ++z) {
                    if (this.inside(x, z)) {
                        double distance = Math.hypot(x - a[0], z - a[1]);
                        if (distance <= half + 0.5) {
                            this.flood(x, z, this.water - depth);
                        } else if (distance <= half + 2.5 && !this.is(x, z, (byte)2) && !this.is(x, z, (byte)4)) {
                            this.set(x, z, this.water);
                            this.mark(x, z, (byte)8);
                        }
                    }
                }
            }
        }

    }

    public void lake(int x, int z, int rx, int rz, int depth) {
        for(int i = x - rx - 3; i <= x + rx + 3; ++i) {
            for(int j = z - rz - 3; j <= z + rz + 3; ++j) {
                if (this.inside(i, j)) {
                    double pow = Math.pow((double)(i - x) / (double)rx, 2.0) + Math.pow((double)(j - z) / (double)rz, 2.0);
                    if (pow <= 1.0) {
                        this.flood(i, j, this.water - 1 - (int)Math.round((depth - 1) * (1.0 - pow)));
                    } else {
                        double d = Math.pow((double)(i - x) / (double)(rx + 2), 2.0) + Math.pow((double)(j - z) / (double)(rz + 2), 2.0);
                        if (d <= 1.0 && !this.is(i, j, (byte)2) && !this.is(i, j, (byte)4)) {
                            this.set(i, j, this.water);
                            this.mark(i, j, (byte)8);
                        }
                    }
                }
            }
        }

    }

    public void road(int[][] points, int half) {
        List<double[]> samples = samples(points);
        double[] a = new double[samples.size()];

        int x;
        int z;
        for(int i = 0; i < samples.size(); ++i) {
            x = (int)Math.round((samples.get(i))[0]);
            z = (int)Math.round((samples.get(i))[1]);
            a[i] = !this.is(x, z, (byte)2) && !this.is(x, z, (byte)8) ? (double)this.at(x, z) : (double)this.water;
        }

        double[] a2 = new double[a.length];

        int n;
        int n2;
        for(x = 0; x < a.length; ++x) {
            double d = 0.0;
            n = 0;

            for(n2 = Math.max(0, x - 6); n2 <= Math.min(a.length - 1, x + 6); ++n2) {
                d += a[n2];
                ++n;
            }

            a2[x] = d / n;
        }

        double[] a3 = new double[this.size * this.size];
        Arrays.fill(a3, Double.MAX_VALUE);

        for(z = 0; z < samples.size(); ++z) {
            double[] a4 = samples.get(z);
            n = (int)Math.round(a4[0]);
            n2 = (int)Math.round(a4[1]);

            for(int j = n - half - 1; j <= n + half + 1; ++j) {
                for(int k = n2 - half - 1; k <= n2 + half + 1; ++k) {
                    if (this.inside(j, k)) {
                        double distance = Math.hypot(j - a4[0], k - a4[1]);
                        if (!(distance > half + 0.5) && !(distance >= a3[this.i(j, k)])) {
                            a3[this.i(j, k)] = distance;
                            this.mark(j, k, (byte)1);
                            if (!this.fixed(j, k)) {
                                this.set(j, k, (int)Math.round(a2[z]));
                            }
                        }
                    }
                }
            }
        }

    }

    static List<double[]> samples(int[][] points) {
        ArrayList<double[]> out = new ArrayList<>();

        for(int i = 0; i + 1 < points.length; ++i) {
            double d = (double)points[i][0];
            double d2 = (double)points[i][1];
            double d3 = (double)points[i + 1][0];
            double d4 = (double)points[i + 1][1];
            int n = Math.max(1, (int)Math.ceil(Math.hypot(d3 - d, d4 - d2)));

            for(int j = 0; j < n; ++j) {
                out.add(new double[]{d + (d3 - d) * j / n, d2 + (d4 - d2) * j / n});
            }
        }

        int[] c = points[points.length - 1];
        out.add(new double[]{(double)c[0], (double)c[1]});
        return out;
    }

    public void clampSlope() {
        this.relax(true);
        this.relax(false);
    }

    private void relax(boolean all) {
        boolean ok = true;

        for(int i = 0; ok && i < 1000; ++i) {
            ok = false;
            boolean ok2 = i % 2 == 0;

            for(int j = 0; j < this.size; ++j) {
                for(int k = 0; k < this.size; ++k) {
                    int x = (ok2 ? j : this.size - 1 - j) - this.r;
                    int z = (ok2 ? k : this.size - 1 - k) - this.r;
                    if (!this.fixed(x, z)) {
                        int n = this.h[this.i(x, z)];
                        int n2 = n;
                        for (int[] c : DIRS) {
                            int x2 = x + c[0];
                            int z2 = z + c[1];
                            if (this.inside(x2, z2) && !this.is(x2, z2, (byte)2)) {
                                int n3 = this.h[this.i(x2, z2)];
                                n2 = all ? Math.min(n2, n3 + 1) : Math.max(n2, n3 - 1);
                            }
                        }

                        if (n2 != n) {
                            this.h[this.i(x, z)] = n2;
                            ok = true;
                        }
                    }
                }
            }
        }

    }

}
