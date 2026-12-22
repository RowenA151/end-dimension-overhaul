package io.github.rowena151.endoverhaul.terrain;

/**
 * The Ribbons' curled edges (Dec 22): along stretches of a strip the edge that faces the wind has curled up, and the walk
 * sweeps up into it like the wall of a half pipe. Pure maths, a function of the seed and the column only, so chunks agree.
 */
public final class RibbonCurl {
    private final Simplex along;
    private final double max, scale, cover;

    /**
     * @param max   tallest a curl stands, blocks
     * @param scale rough length of a stretch of curl, blocks
     * @param cover share of the windward edge that curls
     */
    public RibbonCurl(long seed, double max, double scale, double cover) {
        along = new Simplex(seed ^ 0x748F82EE78A5636FL);
        this.max = max;
        this.scale = Math.max(1, scale);
        this.cover = cover;
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /**
     * How high the curl stands at (x, z), 0 for none: it swells and sinks along the edge, only where the edge faces the
     * wind ({@code facing}: the wind's share straight in over the edge, -1..1), and lower on a narrow strip.
     */
    public double height(int x, int z, double facing, double halfWidth) {
        if (max <= 0 || cover <= 0 || facing <= 0.15) return 0;
        double line = 0.7 - 1.4 * Math.min(1, cover); // simplex rarely leaves -0.7..0.7
        double h = max * smooth((along.noise(x / scale, z / scale) - line) / 0.5) * smooth((facing - 0.15) / 0.45);
        h = Math.min(h, halfWidth * 0.55); // gentle on a narrow strip, so half its walk stays level
        return h < 1 ? 0 : h;
    }

    /** Blocks in from the edge's broad line where a curl stands highest; outside it the edge has crumbled. */
    static final double CREST = 2;

    /** Blocks in from the edge a curl of height {@code h} reaches. */
    public static double reach(double h) {
        return h <= 0 ? 0 : CREST + 2.5 + h * 0.8;
    }

    /** How high the rock stands over the walk {@code in} blocks from the edge, for a curl of height {@code h}. */
    public static double rise(double h, double in) {
        double far = reach(h) - CREST, b = Math.max(0, in - CREST);
        if (h <= 0 || b >= far) return 0;
        double t = 1 - b / far;
        return h * t * t;
    }
}
