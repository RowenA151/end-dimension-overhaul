package io.github.rowena151.endoverhaul.worldgen;

/**
 * The shape of a big Wastes spire: a leaning, ridged cone rooted in its island, as a density (positive is rock).
 * Pure maths, no Minecraft types: {@link BigSpireDensity} decides where one stands and feeds this to the noise router,
 * so the spire is part of the island's shape rather than a decoration placed on it.
 *
 * @param x centre of the base, End block x
 * @param z centre of the base, End block z
 * @param baseY height the cone starts narrowing from; below it the spire runs straight down {@link #ROOT} blocks
 * @param radius radius at the base, blocks
 * @param height blocks from baseY to the tip
 * @param leanX how far the tip stands off the base along x, blocks
 * @param leanZ how far the tip stands off the base along z, blocks
 * @param phase turns the ridges, radians
 */
public record SpireShape(int x, int z, int baseY, double radius, double height, double leanX, double leanZ, double phase) {
    /** Blocks the spire runs down into its island below baseY. */
    public static final int ROOT = 14;
    /** The ridges push the surface out to at most this many radii. */
    public static final double BULGE = 1.3;

    /** Derives a spire at (x, z) from a hash: size inside the given ranges, a lean of up to a fifth of its height. */
    public static SpireShape of(long hash, int x, int z, int baseY, double minRadius, double maxRadius, double minHeight, double maxHeight) {
        double a = unit(hash), b = unit(hash * 0x9E3779B97F4A7C15L + 1), c = unit(hash * 0xC2B2AE3D27D4EB4FL + 2), d = unit(hash * 0x632BE59BD9B4E019L + 3);
        double height = minHeight + (maxHeight - minHeight) * a;
        double radius = minRadius + (maxRadius - minRadius) * (0.35 * b + 0.65 * a); // tall spires are broad ones
        double lean = 0.2 * height * c, dir = d * Math.PI * 2;
        return new SpireShape(x, z, baseY, radius, height, Math.cos(dir) * lean, Math.sin(dir) * lean, dir * 3);
    }

    /** Farthest the spire's rock reaches from (x, z), blocks. */
    public double reach() {
        return radius * BULGE + Math.hypot(leanX, leanZ);
    }

    /** Whether no rock of the spire stands in columns (x0, z0) to (x1, z1). */
    boolean clearOf(int x0, int z0, int x1, int z1) {
        double r = reach() + 1;
        return x0 > x + r || x1 < x - r || z0 > z + r || z1 < z - r;
    }

    /** Density at a block: positive inside the spire, -1 well outside, a short ramp between. */
    public double density(int bx, int by, int bz) {
        double dy = by - baseY;
        if (dy < -ROOT || dy > height) return -1;
        double t = Math.max(0, dy) / height;
        double px = bx - (x + leanX * t), pz = bz - (z + leanZ * t);
        double d2 = px * px + pz * pz, widest = radius * BULGE;
        if (d2 > widest * widest) return -1;
        double theta = Math.atan2(pz, px);
        double ridges = 1 + 0.2 * Math.sin(3 * theta + phase + 0.09 * dy) + 0.1 * Math.sin(7 * theta - 2 * phase - 0.21 * dy);
        double r = radius * Math.pow(1 - t, 1.3) * ridges;
        return Math.max(-1, Math.min(1, (r - Math.sqrt(d2)) / 4));
    }

    private static double unit(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }
}
