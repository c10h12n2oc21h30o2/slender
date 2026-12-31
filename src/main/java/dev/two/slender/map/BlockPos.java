package dev.two.slender.map;

public record BlockPos(int x, int y, int z) {
    public BlockPos(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public BlockPos offset(int x, int y, int z) {
        return new BlockPos(this.x + x, this.y + y, this.z + z);
    }

    public String serialize() {
        return this.x + "," + this.y + "," + this.z;
    }

    public static BlockPos parse(String text) {
        String[] split = text.split(",");
        if (split.length != 3) {
            throw new IllegalArgumentException("BlockPos inválido: " + text);
        } else {
            try {
                return new BlockPos(Integer.parseInt(split[0].trim()), Integer.parseInt(split[1].trim()), Integer.parseInt(split[2].trim()));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("BlockPos inválido: " + text, e);
            }
        }
    }

    public int x() {
        return this.x;
    }

    public int y() {
        return this.y;
    }

    public int z() {
        return this.z;
    }
}
