package io.github.rowena151.endoverhaul.terrain;

/**
 * Thin, wandering cracks in the ground (Dec 22, the Obsidian Wastes): the zero lines of a noise field, a set width in
 * blocks. Pure maths, a function of the seed and the column only, so chunks agree at their seams.
 */
public final class Cracks {
    private final Simplex broad, fine;
    private final double scale, width;

    public Cracks(long seed, double scale, double width) {
        broad = new Simplex(seed ^ 0x3C6EF372FE94F82BL);
        fine = new Simplex(seed ^ 0x9B05688C2B3E6C1FL);
        this.scale = Math.max(1, scale);
        this.width = width;
    }

    private double field(double x, double z) {
        return broad.noise(x / scale, z / scale) + 0.3 * fine.noise(x * 3 / scale, z * 3 / scale);
    }

    /** Whether column (x, z) lies in a crack: within half the width of a zero line, by the field's own slope there. */
    public boolean at(int x, int z) {
        double v = field(x, z);
        if (Math.abs(v) > 0.5) return false;
        double gx = field(x + 0.5, z) - field(x - 0.5, z), gz = field(x, z + 0.5) - field(x, z - 0.5);
        double slope = Math.max(Math.hypot(gx, gz), 0.6 / scale); // where the field lies flat a crack never spreads into a pit
        return Math.abs(v) < width * 0.5 * slope;
    }
}
