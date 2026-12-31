package dev.two.slender.game;

public enum Mode {
    COOP("coop"),
    ASIM("asim");

    private final String id;

    private Mode(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public static Mode of(String text) {
        return "asim".equals(text) ? ASIM : COOP;
    }
}
