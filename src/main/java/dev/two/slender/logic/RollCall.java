package dev.two.slender.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** «Ha dicho mi nombre, y han contestado por mí»: a quién nombran al pasar lista, y cuándo. Puro. */
public final class RollCall {
    /** ANSWER: alguien contesta por él. LAST: el que ya no está en ninguna clase. */
    public enum Kind { NAME, ANSWER, LAST }

    /** @param at cuándo, desde que empieza (ticks) */
    public record Line(Kind kind, String name, long at) {
    }

    private static final int OTHERS = 3;
    private static final int GAP = 30;
    private static final int REPLY = 22;
    private static final int SILENCE = 46;

    private RollCall() {
    }

    /** @param all los que juegan, también él */
    public static List<Line> lines(String own, List<String> all, Random rnd) {
        List<String> others = new ArrayList<>(all.stream().filter(n -> !n.equals(own)).distinct().toList());
        Collections.shuffle(others, rnd);
        List<Line> out = new ArrayList<>();
        long at = 0;
        for (String n : others.subList(0, Math.min(OTHERS, others.size()))) {
            out.add(new Line(Kind.NAME, n, at));
            at += GAP;
        }
        out.add(new Line(Kind.NAME, own, at));
        out.add(new Line(Kind.ANSWER, "", at + REPLY));
        out.add(new Line(Kind.LAST, "", at + REPLY + SILENCE));
        return out;
    }
}
