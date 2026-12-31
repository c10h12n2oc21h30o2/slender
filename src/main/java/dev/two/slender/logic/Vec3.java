package dev.two.slender.logic;

public record Vec3(double x, double y, double z) {
    public static final Vec3 ZERO = new Vec3(0.0, 0.0, 0.0);

    public Vec3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vec3 add(Vec3 o) {
        return new Vec3(this.x + o.x, this.y + o.y, this.z + o.z);
    }

    public Vec3 sub(Vec3 o) {
        return new Vec3(this.x - o.x, this.y - o.y, this.z - o.z);
    }

    public Vec3 mul(double k) {
        return new Vec3(this.x * k, this.y * k, this.z * k);
    }

    public double dot(Vec3 o) {
        return this.x * o.x + this.y * o.y + this.z * o.z;
    }

    public double length() {
        return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
    }

    public double distance(Vec3 o) {
        return this.sub(o).length();
    }

    public Vec3 horizontal() {
        return new Vec3(this.x, 0.0, this.z);
    }

    public Vec3 normalize() {
        double length = this.length();
        return length < 1.0E-9 ? ZERO : new Vec3(this.x / length, this.y / length, this.z / length);
    }

    public Vec3 rotateYaw(double degrees) {
        double d = Math.toRadians(degrees);
        double d2 = Math.cos(d);
        double d3 = Math.sin(d);
        return new Vec3(this.x * d2 - this.z * d3, this.y, this.z * d2 + this.x * d3);
    }

    public static Vec3 fromYawPitch(float yaw, float pitch) {
        double d = Math.toRadians((double)yaw);
        double pitch2 = Math.toRadians((double)pitch);
        double z = Math.cos(pitch2);
        return new Vec3(-z * Math.sin(d), -Math.sin(pitch2), z * Math.cos(d));
    }

    public static float yawOf(Vec3 v) {
        return (float)Math.toDegrees(Math.atan2(-v.x, v.z));
    }

    public double x() {
        return this.x;
    }

    public double y() {
        return this.y;
    }

    public double z() {
        return this.z;
    }
}
