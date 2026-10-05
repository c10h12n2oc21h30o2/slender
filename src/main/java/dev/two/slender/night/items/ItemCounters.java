package dev.two.slender.night.items;

import dev.two.slender.logic.Vec3;
import java.util.ArrayList;
import java.util.List;

/** Contras de Slender con temporizador (spec B §8.2): resistencia a Lumos y nubes de polvo que no se repiten. */
public final class ItemCounters {
    private final double lumosWard;
    private final double dustSeparation;
    private final double dustMemory;
    private double lumosUntil = Double.NEGATIVE_INFINITY;
    private final List<double[]> clouds = new ArrayList<>();

    public ItemCounters(double lumosWard, double dustSeparation, double dustMemory) {
        this.lumosWard = lumosWard;
        this.dustSeparation = dustSeparation;
        this.dustMemory = dustMemory;
    }

    public boolean lumosReady(double now) {
        return now >= this.lumosUntil;
    }

    public void lumosUsed(double now) {
        this.lumosUntil = now + this.lumosWard;
    }

    public boolean dustAllowed(Vec3 at, double now) {
        for (double[] c : this.clouds) {
            if (now - c[3] < this.dustMemory && at.distance(new Vec3(c[0], c[1], c[2])) < this.dustSeparation) {
                return false;
            }
        }
        return true;
    }

    public void dustUsed(Vec3 at, double now) {
        this.clouds.removeIf(c -> now - c[3] >= this.dustMemory);
        this.clouds.add(new double[]{at.x(), at.y(), at.z(), now});
    }

    public void clear() {
        this.lumosUntil = Double.NEGATIVE_INFINITY;
        this.clouds.clear();
    }
}
