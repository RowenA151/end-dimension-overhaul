package io.github.rowena151.endoverhaul.terrain;

import java.util.SplittableRandom;

/**
 * What became of an islet over the Obsidian Wastes (Dec 22): a lump of rock ({@link Rubble}) burst in two, its halves drifted
 * apart and one of them sunk a little, the broken faces glass; and a trail of glass splinters flung off an islet along the
 * way that part of the land leans, big ones near and small ones far. Pure: the same roll gives the same stone.
 */
public final class SplitStone {
    /** What a spot of a split stone is. */
    public enum Part { AIR, ROCK, GLASS, HEART }

    /** Radius round the middle of a broken face that may hold something, over the stone's own. */
    private static final double HEART = 0.55;

    /** How much wider the break stands for each block up, a share of its gap: it gapes upward and all but closes underneath. */
    private static final double OPEN = 0.13;

    private final Rubble.Lump lump = new Rubble.Lump();
    private final double nx, nz, gap, drop, lean, p1, p2, radius;
    private final int middle;
    private final double[] span = new double[3];

    /** @param gap blocks between the halves' faces at the middle's height */
    public SplitStone(long roll, Rubble.Shape shape, double gap) {
        SplittableRandom r = new SplittableRandom(roll);
        Rubble.make(r.nextLong(), 0, 0, 0, 0, 0, shape, lump);
        double a = r.nextDouble() * Math.PI * 2;
        nx = Math.cos(a);
        nz = Math.sin(a);
        this.gap = gap;
        drop = (r.nextBoolean() ? 1 : -1) * (1 + r.nextDouble() * 1.5);
        lean = (r.nextDouble() - 0.5) * 0.5;
        p1 = r.nextDouble() * Math.PI * 2;
        p2 = r.nextDouble() * Math.PI * 2;
        radius = lump.r[0];
        middle = (int) Math.round((lump.up[0] - lump.down[0]) * 0.35);
    }

    /** Farthest its rock lies from its middle column, blocks. */
    public double reach() {
        return lump.extent + gap / 2 + 1;
    }

    public int top() {
        return (int) Math.ceil(lump.r[0] * 1.6 + Math.abs(drop) + lump.extent * (Math.abs(lump.tx) + Math.abs(lump.tz))) + 3;
    }

    public int bottom() {
        double deep = 0;
        for (int k = 0; k < lump.n; k++) deep = Math.max(deep, lump.down[k] - lump.h[k]);
        return -(int) Math.ceil(deep + Math.abs(drop) + lump.extent * (Math.abs(lump.tx) + Math.abs(lump.tz))) - 3;
    }

    /** The spot (x, y, z) from its middle. */
    public Part at(int x, int y, int z) {
        double along = -x * nz + z * nx;
        // the break: a plane that leans and wanders, so the faces are jagged and still fit each other
        double wander = 0.9 * Math.sin(along * 0.9 + p1) + 0.7 * Math.sin(y * 1.1 + p2) + lean * y;
        double off = x * nx + z * nz - wander, face = Math.abs(off) - Math.max(0.6, gap / 2 * (1 + OPEN * y));
        if (face < 0) return Part.AIR;
        int side = off > 0 ? 1 : -1;
        int sx = (int) Math.round(x - side * nx * gap / 2), sz = (int) Math.round(z - side * nz * gap / 2);
        double sy = y - side * drop / 2;
        boolean in = false;
        for (int k = 0; k < lump.n && !in; k++) in = Rubble.span(lump, k, sx, sz, span) && sy <= span[0] && sy >= span[1];
        if (!in) return Part.AIR;
        if (face >= 1.6) return Part.ROCK;
        return Math.hypot(along, sy - middle) < radius * HEART ? Part.HEART : Part.GLASS;
    }

    /** One splinter of a trail: its middle from the islet's, its height and half width at the middle, and its lean per block up. */
    public record Splinter(double x, double y, double z, int height, double half, double leanX, double leanZ) {
        /** Whether it fills the spot (dx, dy, dz) from the islet's middle. */
        public boolean fills(int dx, int dy, int dz) {
            double k = dy - y, share = Math.abs(k) / (height / 2.0);
            if (share > 1) return false;
            // cut flat over its middle, so it can be stood on; a long point below
            if (k > 0 && k > height * 0.2) return false;
            double w = Math.max(0.55, half * (1 - share)), ox = dx - x - leanX * k, oz = dz - z - leanZ * k;
            return ox * ox + oz * oz <= w * w;
        }
    }

    /**
     * A trail of up to {@code most} splinters from {@code start} blocks out to {@code end}, along {@code flow} (an angle),
     * each a jump from the last.
     */
    public static java.util.List<Splinter> trail(long roll, double flow, double start, double end, int most) {
        SplittableRandom r = new SplittableRandom(roll);
        java.util.List<Splinter> out = new java.util.ArrayList<>();
        double at = start, y = -1, ux = Math.cos(flow), uz = Math.sin(flow);
        for (int n = 0; n < most; n++) {
            double half = Math.max(1.1, 1.9 - 0.25 * n + 0.3 * r.nextDouble());
            at += half;
            if (at + half > end) break;
            double off = (r.nextDouble() - 0.5) * 2.4;
            out.add(new Splinter(ux * at - uz * off, Math.round(y), uz * at + ux * off, (int) Math.round(half * 4) + r.nextInt(3), half, ux * 0.3, uz * 0.3));
            at += half + 1.2 + r.nextDouble();
            y += r.nextDouble() * 1.8 - 0.7;
        }
        return out;
    }
}
