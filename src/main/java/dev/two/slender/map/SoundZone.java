package dev.two.slender.map;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

public record SoundZone(BlockPos center, int radius, String sound, float volume, float pitch, double chance) {
    public SoundZone(BlockPos center, int radius, String sound, float volume, float pitch, double chance) {
        this.center = center;
        this.radius = radius;
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
        this.chance = chance;
    }

    public boolean contains(double x, double y) {
        double d = x - (this.center.x() + 0.5);
        double d2 = y - (this.center.z() + 0.5);
        return d * d + d2 * d2 <= (double)this.radius * (double)this.radius;
    }

    public SoundZone offset(int x, int y, int z) {
        return new SoundZone(this.center.offset(x, y, z), this.radius, this.sound, this.volume, this.pitch, this.chance);
    }

    public String serialize() {
        String serialize = this.center.serialize();
        return serialize + "|" + this.radius + "|" + this.sound + "|" + this.volume + "|" + this.pitch + "|" + this.chance;
    }

    public static SoundZone parse(String text) {
        String[] split = text.split("\\|");
        if (split.length != 6) {
            throw new IllegalArgumentException("Zona de sonido inválida: " + text);
        } else {
            return new SoundZone(BlockPos.parse(split[0]), Integer.parseInt(split[1]), split[2], Float.parseFloat(split[3]), Float.parseFloat(split[4]), Double.parseDouble(split[5]));
        }
    }

    public static List<SoundZone> due(List<SoundZone> seconds, double chance, double y, DoubleSupplier doubleSupplier) {
        ArrayList<SoundZone> out = new ArrayList<>();
        for (SoundZone soundZone : seconds) {
            if (soundZone.contains(chance, y) && doubleSupplier.getAsDouble() < soundZone.chance()) {
                out.add(soundZone);
            }
        }

        return out;
    }

    public BlockPos center() {
        return this.center;
    }

    public int radius() {
        return this.radius;
    }

    public String sound() {
        return this.sound;
    }

    public float volume() {
        return this.volume;
    }

    public float pitch() {
        return this.pitch;
    }

    public double chance() {
        return this.chance;
    }
}
