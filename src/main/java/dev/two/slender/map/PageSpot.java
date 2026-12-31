package dev.two.slender.map;

public record PageSpot(BlockPos pos, String facing, String label) {
    public PageSpot(BlockPos pos, String facing, String label) {
        this.pos = pos;
        this.facing = facing;
        this.label = label;
    }

    public String serialize() {
        String serialize = this.pos.serialize();
        return serialize + "|" + this.facing + "|" + this.label;
    }

    public static PageSpot parse(String text) {
        String[] split = text.split("\\|", 3);
        if (split.length != 3) {
            throw new IllegalArgumentException("PageSpot inválido: " + text);
        } else {
            return new PageSpot(BlockPos.parse(split[0]), split[1], split[2]);
        }
    }

    public BlockPos pos() {
        return this.pos;
    }

    public String facing() {
        return this.facing;
    }

    public String label() {
        return this.label;
    }
}
