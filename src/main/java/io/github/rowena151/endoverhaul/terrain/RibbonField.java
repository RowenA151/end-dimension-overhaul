package io.github.rowena151.endoverhaul.terrain;

/**
 * The curls of one chunk's worth of Ribbon, smoothed (Dec 22). A strip's edge line wobbles from block to block, so a curl
 * read column by column comes out as crags; here each column's rise is the mean over the strip's columns round it. Pure
 * maths over columns the caller gives, a set margin past the chunk, so neighbouring chunks agree.
 */
public final class RibbonField {
    /** Blocks past the chunk that must be given on every side. */
    public static final int MARGIN = 5;
    private static final int N = 16 + 2 * MARGIN, L = 2;

    /** How far to either side the way in from the edge is read. */
    private static final int STEP = 3;

    private final double[] mid = new double[N * N * L], body = new double[N * N * L], half = new double[N * N * L];
    private final int[] layers = new int[N * N];

    private static int at(int dx, int dz) {
        return (dx + MARGIN) * N + dz + MARGIN;
    }

    /** Gives the column (dx, dz) blocks from the chunk's corner, -MARGIN..15 + MARGIN: its strips are kept, its loose chunks left out. */
    public void set(int dx, int dz, Ribbons.Column c) {
        int i = at(dx, dz), n = 0;
        for (int k = 0; k < c.layers && n < L; k++) {
            if (c.loose[k]) continue;
            mid[i * L + n] = c.midTop[k];
            body[i * L + n] = c.body[k];
            half[i * L + n++] = c.bodyHalf[k];
        }
        layers[i] = n;
    }

    /** The strip at (dx, dz) whose crown lies level with {@code top}, as an index, or -1. */
    private int strip(int dx, int dz, double top) {
        int i = at(dx, dz);
        for (int k = 0; k < layers[i]; k++) if (Math.abs(mid[i * L + k] - top) < 4) return i * L + k;
        return -1;
    }

    /** Blocks the walk is lifted at (dx, dz), 0..15, on the strip whose crown's middle is {@code top}; (x0, z0) the chunk's corner. */
    public double rise(RibbonCurl curl, int x0, int z0, int dx, int dz, double top, double windX, double windZ) {
        double sum = 0;
        int n = 0;
        for (int a = -2; a <= 2; a++)
            for (int b = -2; b <= 2; b++) {
                int i = strip(dx + a, dz + b, top);
                if (i < 0) continue;
                sum += raw(curl, x0, z0, dx + a, dz + b, i, windX, windZ);
                n++;
            }
        return n == 0 ? 0 : sum / n * Math.min(1, n / 12.0); // a lone tooth of a crumbled edge never stands up as a post
    }

    private double raw(RibbonCurl curl, int x0, int z0, int dx, int dz, int i, double windX, double windZ) {
        double top = mid[i], gx = deep(dx + STEP, dz, top) - deep(dx - STEP, dz, top), gz = deep(dx, dz + STEP, top) - deep(dx, dz - STEP, top);
        double len = Math.hypot(gx, gz);
        if (!(len > 1e-6)) return 0;
        return RibbonCurl.rise(curl.height(x0 + dx, z0 + dz, (gx * windX + gz * windZ) / len, half[i]), body[i]);
    }

    private double deep(int dx, int dz, double top) {
        int i = strip(dx, dz, top);
        return i < 0 ? 0 : Math.max(0, body[i]);
    }
}
