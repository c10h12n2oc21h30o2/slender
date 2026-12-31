package dev.two.slender.map;

public record MapLight(BlockPos pos, String pattern) {
    public static final String BLINK = "blink";
    public static final String FLICKER = "flicker";

    public MapLight(BlockPos pos, String pattern) {
        if (!"blink".equals(pattern) && !"flicker".equals(pattern)) {
            throw new IllegalArgumentException("Patrón de luz inválido: " + pattern);
        } else {
            this.pos = pos;
            this.pattern = pattern;
        }
    }

    public boolean litAt(long tick, double phase) {
        return "blink".equals(this.pattern) ? tick / 20L % 2L == 0L : phase >= 0.3;
    }

    public MapLight offset(int x, int y, int z) {
        return new MapLight(this.pos.offset(x, y, z), this.pattern);
    }

    public String serialize() {
        String serialize = this.pos.serialize();
        return serialize + "|" + this.pattern;
    }

    public static MapLight parse(String text) {
        String[] split = text.split("\\|");
        if (split.length != 2) {
            throw new IllegalArgumentException("Luz inválida: " + text);
        } else {
            return new MapLight(BlockPos.parse(split[0]), split[1]);
        }
    }

    public BlockPos pos() {
        return this.pos;
    }

    public String pattern() {
        return this.pattern;
    }
}
