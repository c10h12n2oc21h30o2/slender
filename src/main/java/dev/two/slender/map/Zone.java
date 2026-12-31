package dev.two.slender.map;

public record Zone(BlockPos min, BlockPos max) {
    public Zone(BlockPos min, BlockPos max) {
        this.min = min;
        this.max = max;
    }

    public static Zone of(BlockPos pos, BlockPos pos2) {
        return new Zone(new BlockPos(Math.min(pos.x(), pos2.x()), Math.min(pos.y(), pos2.y()), Math.min(pos.z(), pos2.z())), new BlockPos(Math.max(pos.x(), pos2.x()), Math.max(pos.y(), pos2.y()), Math.max(pos.z(), pos2.z())));
    }

    public boolean contains(double x, double y, double z) {
        return x >= this.min.x() && x < (this.max.x() + 1) && y >= this.min.y() && y < (this.max.y() + 1) && z >= this.min.z() && z < (this.max.z() + 1);
    }

    public Zone tall(int height) {
        return new Zone(this.min, new BlockPos(this.max.x(), Math.max(this.max.y(), this.min.y() + height - 1), this.max.z()));
    }

    public String serialize() {
        String serialize = this.min.serialize();
        return serialize + ";" + this.max.serialize();
    }

    public static Zone parse(String text) {
        String[] split = text.split(";");
        if (split.length != 2) {
            throw new IllegalArgumentException("Zona inválida: " + text);
        } else {
            return of(BlockPos.parse(split[0]), BlockPos.parse(split[1]));
        }
    }

    public BlockPos min() {
        return this.min;
    }

    public BlockPos max() {
        return this.max;
    }
}
