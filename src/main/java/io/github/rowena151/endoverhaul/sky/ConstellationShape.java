package io.github.rowena151.endoverhaul.sky;

/**
 * The figure of a constellation, pure: a few stars of mixed sizes scattered in a disc from a seed, and which star each
 * is joined to. The joins are the shortest tree over the stars, so the lines never cross and read as one figure. The
 * Overworld's network sky ({@link SkyMath}) and the Lattice's sky both draw their lines with it.
 */
public final class ConstellationShape {
    private ConstellationShape() {}

    /** One star of a figure: where in the unit disc, how big (0..1, the lead star is 1) and the star it joins (-1: none). */
    public record Point(double u, double v, float size, int link) {}

    /**
     * {@code count} stars for {@code seed}: the lead star sits at the middle (it is the thing itself, so aiming at
     * the light still aims at it), the rest are scattered round it, never crowding each other.
     */
    public static Point[] figure(long seed, int count) {
        int n = Math.max(1, count);
        double[] u = new double[n], v = new double[n];
        float[] size = new float[n];
        size[0] = 1.0F;
        // Fewer stars may sit closer; this spacing always leaves room for sixteen in the disc.
        double apart = Math.min(0.5, 1.5 / Math.sqrt(n));
        for (int i = 1, k = 0; i < n; i++) {
            double bu = 0, bv = 0, best = -1;
            // A few tries each, keeping the one furthest from its neighbours: an even scatter without a loop that may not end.
            for (int t = 0; t < 8; t++, k += 2) {
                double a = unit(seed, 100 + k) * Math.PI * 2, r = 0.3 + 0.7 * Math.sqrt(unit(seed, 101 + k));
                double cu = Math.cos(a) * r, cv = Math.sin(a) * r, near = Double.MAX_VALUE;
                for (int j = 0; j < i; j++) near = Math.min(near, Math.hypot(cu - u[j], cv - v[j]));
                if (near > best) {
                    best = near;
                    bu = cu;
                    bv = cv;
                }
                if (near >= apart) break;
            }
            u[i] = bu;
            v[i] = bv;
            size[i] = 0.28F + 0.42F * (float) unit(seed, 60 + i);
        }
        int[] link = tree(u, v, new double[n]);
        Point[] out = new Point[n];
        for (int i = 0; i < n; i++) out[i] = new Point(u[i], v[i], size[i], link[i]);
        return out;
    }

    /**
     * The shortest tree joining the points (Prim's, from the first): for each point the index of the one it is joined
     * to, -1 for the first. Straight-line distance, so it serves directions on the sky as well as points in a disc.
     */
    public static int[] tree(double[] x, double[] y, double[] z) {
        int n = x.length;
        int[] link = new int[n];
        if (n == 0) return link;
        double[] cost = new double[n];
        boolean[] in = new boolean[n];
        java.util.Arrays.fill(cost, Double.MAX_VALUE);
        java.util.Arrays.fill(link, -1);
        cost[0] = 0;
        for (int step = 0; step < n; step++) {
            int next = -1;
            for (int i = 0; i < n; i++) if (!in[i] && (next < 0 || cost[i] < cost[next])) next = i;
            in[next] = true;
            for (int i = 0; i < n; i++) {
                if (in[i]) continue;
                double dx = x[i] - x[next], dy = y[i] - y[next], dz = z[i] - z[next], d = dx * dx + dy * dy + dz * dz;
                if (d < cost[i]) {
                    cost[i] = d;
                    link[i] = next;
                }
            }
        }
        return link;
    }

    static double unit(long seed, int k) {
        long h = seed + k * 0x94D049BB133111EBL;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
