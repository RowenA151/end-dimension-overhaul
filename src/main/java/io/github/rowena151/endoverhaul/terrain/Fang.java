package io.github.rowena151.endoverhaul.terrain;

/**
 * A leaning spike of rock: thick at the foot, thin at the tip, its lean growing with height like a claw's. Whole from foot
 * to tip whatever its numbers, since every layer covers what the one under it stood on. Pure: no Minecraft types.
 *
 * @param x      its foot's middle (block columns are asked by their own middles)
 * @param height its layers, counted from 0
 * @param leanX  how far the tip has leaned over by the top, blocks
 */
public record Fang(double x, double z, int height, double foot, double tip, double leanX, double leanZ) {
    /** The thinnest a layer may be: less, and one between four columns would hold none of them. */
    private static final double LEAST = 0.72;

    /** Whether block column (bx, bz) is rock in layer {@code y} (0 at the foot). */
    public boolean in(int bx, int y, int bz) {
        return y >= 0 && y < height && (layer(bx, y, bz) || y > 0 && layer(bx, y - 1, bz) && thin(y));
    }

    /** Only a thin layer needs the one below repeated to hang together. */
    private boolean thin(int y) {
        return radius(y) < 1.3;
    }

    private double radius(int y) {
        double t = (double) y / Math.max(1, height);
        return Math.max(LEAST, foot + (tip - foot) * Math.sqrt(t));
    }

    private boolean layer(int bx, int y, int bz) {
        double t = (double) y / Math.max(1, height), dx = bx + 0.5 - x - leanX * t * t, dz = bz + 0.5 - z - leanZ * t * t, r = radius(y);
        return dx * dx + dz * dz < r * r;
    }
}
