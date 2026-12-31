package dev.two.slender.logic;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;

public final class JoinRules {
    private JoinRules() {
    }

    public static Result check(String a, String b, boolean inGame, int players, int max) {
        if (!inGame) {
            return JoinRules.Result.RUNNING;
        } else if (players >= max) {
            return JoinRules.Result.FULL;
        } else {
            return a != null && b != null && !a.equals(b) ? JoinRules.Result.OK_MODE_FORCED : JoinRules.Result.OK;
        }
    }

    public static String resolveMode(String asked, String usual) {
        if (asked != null) {
            return asked;
        } else {
            return usual == null ? "coop" : usual;
        }
    }

    public static String normalizeMode(String mode) {
        if (mode == null) {
            return null;
        } else {
            String lowerCase = Normalizer.normalize(mode, Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
            if (lowerCase.startsWith("coop")) {
                return "coop";
            } else {
                return !lowerCase.startsWith("asim") && !lowerCase.startsWith("asym") ? null : "asim";
            }
        }
    }

    public static enum Result {
        OK,
        OK_MODE_FORCED,
        RUNNING,
        FULL;
    }
}
