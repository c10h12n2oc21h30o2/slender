package dev.two.slender.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;

public final class IsolationTracker {
    private final int minPlayersExclusive;
    private final double radius;
    private final double threshold;
    private final Map<UUID, Double> seconds = new HashMap<>();

    public IsolationTracker(int minPlayersExclusive, double radius, double threshold) {
        this.minPlayersExclusive = minPlayersExclusive;
        this.radius = radius;
        this.threshold = threshold;
    }

    public void update(Map<UUID, Vec3> places, double seconds) {
        this.seconds.keySet().retainAll(places.keySet());
        boolean ok = places.size() > this.minPlayersExclusive;
        for (Map.Entry entry : places.entrySet()) {
            double maxvalue = Double.MAX_VALUE;
            for (Map.Entry entry2 : places.entrySet()) {
                if (!((UUID)entry2.getKey()).equals(entry.getKey())) {
                    maxvalue = Math.min(maxvalue, ((Vec3)entry.getValue()).distance((Vec3)entry2.getValue()));
                }
            }

            double d = this.seconds.getOrDefault(entry.getKey(), 0.0);
            this.seconds.put((UUID)entry.getKey(), ok && maxvalue > this.radius ? d + seconds : Math.max(0.0, d - 2.0 * seconds));
        }

    }

    public double seconds(UUID id) {
        return this.seconds.getOrDefault(id, 0.0);
    }

    public boolean isIsolated(UUID id) {
        return this.seconds(id) >= this.threshold;
    }

    public Optional<UUID> priorityTarget() {
        return this.seconds.entrySet().stream().filter((entry) -> {
            return entry.getValue() >= this.threshold;
        }).max(Entry.comparingByValue()).map(Map.Entry::getKey);
    }
}
