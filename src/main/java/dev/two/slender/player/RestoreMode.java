package dev.two.slender.player;

import java.util.Arrays;

public enum RestoreMode {
    FULL,
    STATE_ONLY;

    public static RestoreMode after(Object[] objects, Object[] objects2) {
        return objects != null && !Arrays.equals(objects, objects2) ? STATE_ONLY : FULL;
    }
}
