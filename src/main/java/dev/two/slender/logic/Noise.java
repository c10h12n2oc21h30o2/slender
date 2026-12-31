package dev.two.slender.logic;

public final class Noise {
    private final long seed;

    public Noise(long seed) {
        this.seed = seed;
    }

    private double lattice(int x, int z) {
        long h = this.seed ^ (long)x * -7046029254386353131L ^ (long)z * -4417276706812531889L;
        h ^= h >>> 33;
        h *= -49064778989728563L;
        h ^= h >>> 33;
        h *= -4265267296055464877L;
        h ^= h >>> 33;
        return (h >>> 11) * 1.1102230246251565E-16 * 2.0 - 1.0;
    }

    private static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    public double value(double x, double z, double scale) {
        double u = x / scale;
        double t = z / scale;
        int n = (int)Math.floor(u);
        int z2 = (int)Math.floor(t);
        double smooth = smooth(u - n);
        double d = smooth(t - z2);
        double lattice = this.lattice(n, z2);
        double lattice2 = this.lattice(n + 1, z2);
        double lattice3 = this.lattice(n, z2 + 1);
        double lattice4 = this.lattice(n + 1, z2 + 1);
        double near = lattice + (lattice2 - lattice) * smooth;
        double far = lattice3 + (lattice4 - lattice3) * smooth;
        return near + (far - near) * d;
    }

    public double fractal(double x, double z, double scale, int octaves) {
        double sum = 0.0;
        double weight = 1.0;
        double total = 0.0;
        double d = scale;

        for(int i = 0; i < octaves; ++i) {
            sum += this.value(x + i * 1013.0, z - i * 719.0, d) * weight;
            total += weight;
            weight *= 0.5;
            d /= 2.0;
        }

        return sum / total;
    }
}
