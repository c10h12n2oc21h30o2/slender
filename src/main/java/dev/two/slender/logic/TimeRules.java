package dev.two.slender.logic;

import java.util.Map;
import java.util.NavigableMap;

/** Cuantos menos jugadores, más tiempo: un factor según los supervivientes («a partir de N jugadores»). Puro. */
public final class TimeRules {
    private TimeRules() {
    }

    public static int scaled(int seconds, int players, NavigableMap<Integer, Double> byPlayers) {
        Map.Entry<Integer, Double> e = byPlayers.floorEntry(Math.max(1, players));
        return e == null ? seconds : (int) Math.round(seconds * e.getValue());
    }
}
