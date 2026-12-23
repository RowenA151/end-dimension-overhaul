package io.github.rowena151.endoverhaul.terrain;

import java.util.SplittableRandom;

/**
 * The ground round a First well (Dec 23): the well's beat has run out through it for so long that the End Stone has
 * taken its shape, low rings one outside the other like those from a stone dropped in water. They are ragged, worn
 * away in arcs, lower the farther out, and open where the old roads and the First's walks come in. Heights come in half
 * blocks. Pure maths (no Minecraft types) from the well's own seed: every chunk a ring crosses draws its own part of it.
 */
public final class WellRipples {
    /** The rings: the first one's inner foot, the blocks from crest to crest, how many, and the first one's height, blocks. */
    public record Settings(double from, double wave, int rings, double height) {
        /** Where the last ring ends, raggedness included. */
        public double reach() {
            return from + wave * rings + RAGGED;
        }
    }

    /** The most a ring strays in or out of its circle. */
    public static final double RAGGED = 2;
    /** Half the width of a way through the rings, and the blocks over which they rise again beside it. */
    private static final double WAY = 1.6, SHOULDER = 2;

    private final Settings s;
    private final double[] ways;
    private final double a, b;
    private final double[] worn;

    /** {@code ways}: the directions (radians, from the Heart) the ground is kept open in. */
    public WellRipples(Settings s, long seed, double... ways) {
        this.s = s;
        this.ways = ways.clone();
        SplittableRandom r = new SplittableRandom(seed);
        a = r.nextDouble() * Math.PI * 2;
        b = r.nextDouble() * Math.PI * 2;
        worn = new double[2 * s.rings];
        for (int i = 0; i < worn.length; i++) worn[i] = r.nextDouble() * Math.PI * 2;
    }

    /** How far out column (dx, dz) from the Heart lies, in rings: 0 at the first one's inner foot, 0.5 on its crest, 1 where the next begins. Negative inside them all. */
    public double ring(double dx, double dz) {
        return (Math.hypot(dx, dz) + stray(Math.atan2(dz, dx)) - s.from) / s.wave;
    }

    /** The distance from the Heart at which {@link #ring} is {@code at} in direction {@code t} (radians). */
    public double distance(double at, double t) {
        return s.from + at * s.wave - stray(t);
    }

    private double stray(double t) {
        return 1.3 * Math.sin(3 * t + a) + 0.7 * Math.sin(7 * t + b);
    }

    /** How open column (dx, dz) is kept: 1 on a way through the rings, 0 well off them all. */
    public double way(double dx, double dz) {
        double open = 0;
        for (double w : ways) {
            double along = dx * Math.cos(w) + dz * Math.sin(w), side = Math.abs(-dx * Math.sin(w) + dz * Math.cos(w));
            if (along > 0) open = Math.max(open, Math.min(1, 1 - (side - WAY) / SHOULDER));
        }
        return Math.max(0, open);
    }

    /** The ring's height over the ground at (dx, dz) from the Heart, in half blocks. */
    public int halves(double dx, double dz) {
        double at = ring(dx, dz);
        int k = (int) Math.floor(at);
        if (at < 0 || k >= s.rings) return 0;
        double t = Math.atan2(dz, dx), whole = 0.62 + 0.5 * Math.sin(2 * t + worn[2 * k]) + 0.35 * Math.sin(5 * t + worn[2 * k + 1]);
        double crest = Math.pow(Math.sin(Math.PI * (at - k)), 1.6) * s.height * (1 - 0.55 * k / Math.max(1, s.rings - 1));
        return (int) Math.round(2 * crest * Math.max(0, Math.min(1, whole * 1.6)) * (1 - way(dx, dz)));
    }
}
