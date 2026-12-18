package io.github.rowena151.endoverhaul.pinstone;

/**
 * Pure Pinstone maths (docs/19, "Pinstone"): no Minecraft types, so it unit tests and ports cheaply.
 */
public final class PinstoneMath {
    private PinstoneMath() {}

    /**
     * The chance that one vein try sets, by where it is. {@code fraction} is the distance from the nearest domain's
     * centre as a share of its radius (0 at the centre, 1 at the edge), fixed at world creation by the lattice.
     * Thickest under the dragon's own island ({@code centre}), falling evenly to {@code edge} at the domain's edge;
     * {@code wastes} outside any domain; none at all in the deep Wastes.
     */
    public static double chance(double fraction, boolean deepWastes, double centre, double edge, double wastes) {
        if (deepWastes || !(fraction >= 0)) return 0.0;
        if (fraction > 1.0) return clamp(wastes);
        return clamp(centre + (edge - centre) * fraction);
    }

    /**
     * Squared distance from point (x, y, z) to the unit block at (bx, by, bz): 0 inside it. A block is within a field
     * of radius r of the point when this is at most r * r.
     */
    public static double distSqrToBlock(double x, double y, double z, int bx, int by, int bz) {
        double dx = Math.max(Math.max(bx - x, 0.0), x - (bx + 1));
        double dy = Math.max(Math.max(by - y, 0.0), y - (by + 1));
        double dz = Math.max(Math.max(bz - z, 0.0), z - (bz + 1));
        return dx * dx + dy * dy + dz * dz;
    }

    /** Blocks in a vein: {@code min} to {@code max} inclusive by a uniform roll in [0, 1). */
    public static int veinSize(int min, int max, double roll) {
        int lo = Math.max(1, min), hi = Math.max(lo, max);
        return lo + (int) Math.floor(Math.max(0.0, Math.min(0.999999, roll)) * (hi - lo + 1));
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
