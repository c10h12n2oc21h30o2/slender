package dev.two.slender.map;

import java.util.ArrayList;
import java.util.List;

public final class MapValidator {
    private MapValidator() {
    }

    public static List<Problem> problems(ArenaMap players, int n) {
        ArrayList<MapValidator.Problem> out = new ArrayList<>();
        if (players.spawns().isEmpty()) {
            out.add(new Problem("check-no-spawns", "0", "1"));
        }

        if (players.pageSpots().size() < n) {
            out.add(new Problem("check-few-pages", String.valueOf(players.pageSpots().size()), String.valueOf(n)));
        }

        if (!players.hasExit()) {
            out.add(new Problem("check-no-exit", "", ""));
        }

        long count = players.spawns().stream().filter((loc) -> {
            return !players.inBounds(loc.x(), loc.z()) || loc.y() < players.fallY();
        }).count();
        if (count > 0L) {
            out.add(new Problem("check-spawn-outside", String.valueOf(count), ""));
        }

        long count2 = players.pageSpots().stream().filter((pageSpot) -> {
            return !players.inBounds(pageSpot.pos().x() + 0.5, pageSpot.pos().z() + 0.5) || pageSpot.pos().y() < players.fallY();
        }).count();
        if (count2 > 0L) {
            out.add(new Problem("check-page-outside", String.valueOf(count2), ""));
        }

        if (players.hasExit() && !touchesBounds(players)) {
            out.add(new Problem("check-exit-outside", "", ""));
        }

        return out;
    }

    private static boolean touchesBounds(ArenaMap map) {
        return map.exitMax().x() >= map.min().x() - 1 && map.exitMin().x() <= map.max().x() + 1 && map.exitMax().z() >= map.min().z() - 1 && map.exitMin().z() <= map.max().z() + 1;
    }

    public static boolean playable(ArenaMap map, int players) {
        return problems(map, players).isEmpty();
    }

    public static record Problem(String key, String count, String need) {
        public Problem(String key, String count, String need) {
            this.key = key;
            this.count = count;
            this.need = need;
        }

        public String key() {
            return this.key;
        }

        public String count() {
            return this.count;
        }

        public String need() {
            return this.need;
        }
    }
}
