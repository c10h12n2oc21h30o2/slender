package dev.two.slender.logic;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

public final class TargetSelector {
    private TargetSelector() {
    }

    public static double weight(Candidate c) {
        double d = 1.0 + 0.2 * c.pages() + (c.flashlightOn() ? 0.5 : 0.0);
        return c.isolated() ? d * 5.0 : d;
    }

    public static Optional<UUID> pick(List<Candidate> candidates, Random random) {
        if (candidates.isEmpty()) {
            return Optional.empty();
        } else {
            double left = random.nextDouble() * candidates.stream().mapToDouble(TargetSelector::weight).sum();
            for (Candidate c : candidates) {
                left -= weight(c);
                if (left < 0) {
                    return Optional.of(c.id());
                }
            }
            return Optional.of(candidates.getLast().id());
        }
    }

    public static boolean shouldRetarget(UUID current, boolean stillThere, double seconds, Optional<UUID> priority) {
        if (current != null && stillThere) {
            if (priority.isPresent() && !priority.get().equals(current)) {
                return true;
            } else {
                return seconds >= 20.0;
            }
        } else {
            return true;
        }
    }

    public static record Candidate(UUID id, int pages, boolean flashlightOn, boolean isolated) {
        public Candidate(UUID id, int pages, boolean flashlightOn, boolean isolated) {
            this.id = id;
            this.pages = pages;
            this.flashlightOn = flashlightOn;
            this.isolated = isolated;
        }

        public UUID id() {
            return this.id;
        }

        public int pages() {
            return this.pages;
        }

        public boolean flashlightOn() {
            return this.flashlightOn;
        }

        public boolean isolated() {
            return this.isolated;
        }
    }
}
