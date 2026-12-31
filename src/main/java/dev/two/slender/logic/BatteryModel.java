package dev.two.slender.logic;

public final class BatteryModel {
    private final double drainPerSec;
    private double level = 100.0;

    public BatteryModel(double drainPerSec) {
        this.drainPerSec = drainPerSec;
    }

    public void drain(double amount) {
        this.level = Math.max(0.0, this.level - this.drainPerSec * amount);
    }

    public void charge(double amount) {
        this.level = Math.min(100.0, this.level + amount);
    }

    public void set(double level) {
        this.level = Math.max(0.0, Math.min(100.0, level));
    }

    public double level() {
        return this.level;
    }

    public boolean empty() {
        return this.level <= 0.0;
    }

    public boolean low() {
        return this.level < 20.0;
    }

    /** Con la pila baja, un parpadeo suelto de vez en cuando (`roll` al azar en [0, 1), 10 pasos por segundo). */
    public boolean lowFlicker(double roll) {
        return this.low() && roll < 0.012;
    }
}
