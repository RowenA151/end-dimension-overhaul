package io.github.rowena151.endoverhaul.terrain;

import java.util.Arrays;
import java.util.SplittableRandom;

/**
 * Where Abyss Moss grows on the deep layer's shoals (theme: "new soils, moss and crust only as small patches"): a
 * two-octave noise cut at the level that leaves {@code cover} of the ground mossed, thicker within {@code sprayReach} of
 * a spout's hole (the moss grows where the spray falls). Pure and immutable once built: one per world seed and cover.
 */
public final class MossPatches {
    private final Simplex noise;
    private final double scale, cut, sprayCut;

    public MossPatches(long seed, double cover, double scale) {
        this(seed, cover, scale, 0.75);
    }

    /** As above, with {@code sprayCover} the share mossed where a spout's spray falls thickest. */
    public MossPatches(long seed, double cover, double scale, double sprayCover) {
        this.noise = new Simplex(seed ^ 0x7A3D51C08E9F2B64L);
        this.scale = Math.max(1, scale);
        // the noise's own spread, sampled once, gives the cut for the share asked
        SplittableRandom r = new SplittableRandom(seed ^ 0x13579BDF2468ACE0L);
        double[] v = new double[4096];
        for (int i = 0; i < v.length; i++) v[i] = value(r.nextDouble() * 4096 - 2048, r.nextDouble() * 4096 - 2048);
        Arrays.sort(v);
        this.cut = quantile(v, 1 - clamp(cover));
        this.sprayCut = quantile(v, 1 - clamp(Math.max(cover, sprayCover)));
    }

    private static double clamp(double c) {
        return Math.max(0, Math.min(1, c));
    }

    private static double quantile(double[] sorted, double q) {
        if (q <= 0) return Double.NEGATIVE_INFINITY;
        if (q >= 1) return Double.POSITIVE_INFINITY;
        return sorted[(int) Math.min(sorted.length - 1, Math.floor(q * sorted.length))];
    }

    private double value(double x, double z) {
        return 0.82 * noise.noise(x / scale, z / scale) + 0.18 * noise.noise(x / (scale * 0.5) + 91.7, z / (scale * 0.5) - 47.3);
    }

    /** Whether block column (x, z) is mossed; {@code spray} 0 (none) to 1 (at a spout's hole) thickens it. */
    public boolean mossed(int x, int z, double spray) {
        double v = value(x + 0.5, z + 0.5);
        double c = spray <= 0 ? cut : cut + (sprayCut - cut) * Math.min(1, spray);
        return v > c;
    }
}
