package io.github.rowena151.endoverhaul.starfall;

import javax.annotation.Nullable;

/**
 * When it rains stars in the End (docs/11), from the world's seed and its age alone, so nothing is saved. Time is cut into
 * slots; a slot holds one Starfall or, far more often, none. Pure maths.
 */
public final class StarfallMath {
    private StarfallMath() {}

    /** The numbers of config {@code starfall}: ticks to a slot, the chance it holds a Starfall, and how long one lasts. */
    public record Params(long slot, double chance, int minTicks, int maxTicks) {}

    /** One Starfall, from {@code start} up to {@code until}. */
    public record Shower(long start, long until) {
        public boolean on(long now) {
            return now >= start && now < until;
        }

        /** 0 to 1: how much of it shows at {@code now}, coming and going over {@code fade} ticks. */
        public float strength(double now, int fade) {
            double in = (now - start) / Math.max(1, fade), out = (until - now) / Math.max(1, fade);
            return (float) Math.max(0, Math.min(1, Math.min(in, out)));
        }
    }

    /** A fixed roll from 0 to 1 for (a, b, salt). */
    public static double unit(long a, long b, long salt) {
        long h = a ^ b * 0x9E3779B97F4A7C15L ^ salt * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    /** The Starfall of slot {@code index}, wholly inside it; null for none. */
    @Nullable
    public static Shower inSlot(long seed, long index, Params p) {
        if (index < 0 || unit(seed, index, 1) >= p.chance()) return null;
        long length = Math.min(p.slot(), p.minTicks() + (long) (unit(seed, index, 2) * (Math.max(p.minTicks(), p.maxTicks()) - p.minTicks())));
        long start = index * p.slot() + (long) (unit(seed, index, 3) * (p.slot() - length));
        return new Shower(start, start + length);
    }

    /** The Starfall under way at {@code now}, or null. */
    @Nullable
    public static Shower at(long seed, long now, Params p) {
        Shower s = inSlot(seed, Math.floorDiv(now, p.slot()), p);
        return s != null && s.on(now) ? s : null;
    }

    /** How far a star slants at most: blocks sideways for each one down. */
    public static final double SLANT = 0.15;

    /**
     * A star's way past a player, from four numbers of 0 to 1: how far off it passes their height (x, z; {@code near} to
     * {@code far} blocks), and how far it lies to the side for each block above that (x, z).
     */
    public static double[] way(double a, double b, double c, double d, double near, double far) {
        double off = near + b * (far - near), turn = a * Math.PI * 2, lean = d * SLANT, side = c * Math.PI * 2;
        return new double[] {Math.cos(turn) * off, Math.sin(turn) * off, Math.cos(side) * lean, Math.sin(side) * lean};
    }
}
