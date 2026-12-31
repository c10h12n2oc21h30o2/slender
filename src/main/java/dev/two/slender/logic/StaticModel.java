package dev.two.slender.logic;

public final class StaticModel {
    private final double lookRate;
    private final double proximityRate;
    private final double proximityRadius;
    private final double decayRate;
    private double value;

    public StaticModel(double lookRate, double proximityRate, double proximityRadius, double decayRate) {
        this.lookRate = lookRate;
        this.proximityRate = proximityRate;
        this.proximityRadius = proximityRadius;
        this.decayRate = decayRate;
    }

    public static double distanceFactor(double distance) {
        return Math.max(0.4, Math.min(1.8, 1.8 - distance / 40.0));
    }

    public void update(double seconds, boolean looking, double distance) {
        this.update(seconds, looking, distance, 1.0);
    }

    /** rate multiplica solo la subida (pasivas y objetos de LA NOCHE ENTERA); la bajada no cambia. */
    public void update(double seconds, boolean looking, double distance, double rate) {
        double d = 0.0;
        if (looking) {
            d += this.lookRate * distanceFactor(distance);
        }

        if (distance < this.proximityRadius) {
            d += this.proximityRate * (1.0 - distance / this.proximityRadius);
        }

        this.value = clamp(d > 0.0 ? this.value + d * rate * seconds : this.value - this.decayRate * seconds);
    }

    /** Quita una fracción de la estática (Chocolate, Lumos). */
    public void relieve(double fraction) {
        this.value = clamp(this.value * (1.0 - Math.max(0.0, Math.min(1.0, fraction))));
    }

    public void bump(double amount) {
        this.value = clamp(this.value + amount);
    }

    public void reset() {
        this.value = 0.0;
    }

    public double value() {
        return this.value;
    }

    public boolean lethal() {
        return this.value >= 100.0;
    }

    public int level() {
        if (this.value >= 100.0) {
            return 4;
        } else if (this.value >= 70.0) {
            return 3;
        } else if (this.value >= 45.0) {
            return 2;
        } else {
            return this.value >= 20.0 ? 1 : 0;
        }
    }

    /** Volumen del siseo de tele sin señal (0 a 1): con una pizca de estática todavía no suena (1.17). */
    public double hiss() {
        return this.value < 8 ? 0 : 0.08 + 0.92 * this.value / 100;
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }
}
