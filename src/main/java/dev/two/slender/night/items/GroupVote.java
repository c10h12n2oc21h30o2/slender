package dev.two.slender.night.items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Voto de grupo en la sala: 2 opciones, un voto por jugador, gana la más votada (empate al azar). */
public final class GroupVote {
    private final List<GroupBonus> options;
    private final Map<UUID, Integer> votes = new HashMap<>();

    public GroupVote(List<GroupBonus> options) {
        this.options = List.copyOf(options);
    }

    public static List<GroupBonus> options(Random r) {
        List<GroupBonus> all = new ArrayList<>(List.of(GroupBonus.values()));
        GroupBonus a = all.remove(r.nextInt(all.size()));
        GroupBonus b = all.remove(r.nextInt(all.size()));
        return List.of(a, b);
    }

    public List<GroupBonus> options() {
        return this.options;
    }

    public boolean vote(UUID who, int option) {
        if (option < 0 || option >= this.options.size() || this.votes.containsKey(who)) {
            return false;
        }
        this.votes.put(who, option);
        return true;
    }

    public boolean voted(UUID who) {
        return this.votes.containsKey(who);
    }

    public GroupBonus winner(Random r) {
        int[] n = new int[this.options.size()];
        this.votes.values().forEach(v -> n[v]++);
        int max = 0;
        for (int x : n) {
            max = Math.max(max, x);
        }
        List<GroupBonus> best = new ArrayList<>();
        for (int i = 0; i < n.length; i++) {
            if (n[i] == max) {
                best.add(this.options.get(i));
            }
        }
        return best.get(r.nextInt(best.size()));
    }
}
