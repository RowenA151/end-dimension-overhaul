package io.github.rowena151.endoverhaul.skylife;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A flyer's own patch of open air: a middle and how far out and up it reaches. No land is needed: it is a place in the
 * sky, not a block. Immutable, plain maths.
 */
public record SkyHome(double x, double y, double z, double radius, double height) {
    public static SkyHome at(Vec3 c, double radius, double height) {
        return new SkyHome(c.x, c.y, c.z, Math.max(1, radius), Math.max(1, height));
    }

    public Vec3 center() {
        return new Vec3(x, y, z);
    }

    /** How far out {@code p} is, as a share: 0 in the middle, 1 on the edge, more outside (sideways or up and down). */
    public double out(Vec3 p) {
        double dx = p.x - x, dz = p.z - z;
        return Math.max(Math.sqrt(dx * dx + dz * dz) / radius, Math.abs(p.y - y) / height);
    }

    public boolean holds(Vec3 p) {
        return out(p) <= 1;
    }

    /** {@code p} brought back inside the patch (itself if it is inside). */
    public Vec3 clamp(Vec3 p) {
        double dx = p.x - x, dz = p.z - z, d = Math.sqrt(dx * dx + dz * dz), k = d > radius ? radius / d : 1;
        return new Vec3(x + dx * k, Mth.clamp(p.y, y - height, y + height), z + dz * k);
    }

    /**
     * Where a leader circling the patch heads at time {@code t} (seconds): a slow, uneven loop that breathes in and out
     * and up and down, {@code period} seconds a lap, never leaving the patch. {@code phase} sets one flyer apart from another.
     */
    public Vec3 loop(double t, double period, double phase) {
        double a = t / Math.max(1, period) * Math.PI * 2 + phase;
        double r = radius * (0.62 + 0.28 * Math.sin(a * 0.37 + phase * 2.3));
        return new Vec3(x + Math.cos(a) * r, y + height * 0.8 * Math.sin(a * 0.53 + phase), z + Math.sin(a) * r);
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putDouble("X", x);
        t.putDouble("Y", y);
        t.putDouble("Z", z);
        t.putDouble("Radius", radius);
        t.putDouble("Height", height);
        return t;
    }

    public static SkyHome load(CompoundTag t) {
        return new SkyHome(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"), Math.max(1, t.getDouble("Radius")), Math.max(1, t.getDouble("Height")));
    }
}
