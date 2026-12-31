package dev.two.slender.logic;

public final class StaminaModel {
    private final double drainPerSec;
    private final double regenPerSec;
    private final double recoverAt;
    private double value = 100.0;
    private boolean exhausted;

    public StaminaModel(double drainPerSec, double regenPerSec, double recoverAt) {
        this.drainPerSec = drainPerSec;
        this.regenPerSec = regenPerSec;
        this.recoverAt = recoverAt;
    }

    public void update(double seconds, boolean sprinting) {
        if (sprinting && !this.exhausted) {
            this.value -= this.drainPerSec * seconds;
            if (this.value <= 0.0) {
                this.value = 0.0;
                this.exhausted = true;
            }
        } else {
            this.value = Math.min(100.0, this.value + this.regenPerSec * seconds);
            if (this.exhausted && this.value >= this.recoverAt) {
                this.exhausted = false;
            }
        }

    }

    public boolean canSprint() {
        return !this.exhausted;
    }

    public double value() {
        return this.value;
    }

    public double fraction() {
        return this.value / 100.0;
    }
}
