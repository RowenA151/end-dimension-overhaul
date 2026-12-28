package io.github.rowena151.endoverhaul.dragon;

import java.util.function.DoublePredicate;

/**
 * Where a dragon can set down in the open (dragonAttacks.ground): pure maths over a height map. It takes flat ground under its
 * whole body, a few blocks off whom it comes down by: never a hole or a brink, a slope, or the top of a tower or a roof (too
 * small for it, or not at their height).
 */
public final class Footing {
    private Footing() {}

    /** The first free y over the ground at a column, or {@link #NONE} where there is nothing to stand on (void, a pool). */
    @FunctionalInterface
    public interface Ground {
        int NONE = Integer.MIN_VALUE;

        int top(int x, int z);
    }

    /** Whether a place at (x, z) is kept free, whatever the ground is like. */
    @FunctionalInterface
    public interface Kept {
        boolean at(double x, double z);
    }

    /** Bearings looked at round them, and the blocks between two rings. */
    private static final int BEARINGS = 16;
    private static final double RING = 3;

    /**
     * The height it would stand at in the middle of (x, z): the highest ground within {@code radius}; {@link Ground#NONE} if some of that is missing
     * or the ground under it rises and falls by more than {@code uneven}.
     */
    public static int stand(Ground g, double x, double z, double radius, int uneven) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, r = (int) Math.ceil(radius), cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                int y = g.top(cx + dx, cz + dz);
                if (y == Ground.NONE) return Ground.NONE;
                lo = Math.min(lo, y);
                hi = Math.max(hi, y);
                if (hi - lo > uneven) return Ground.NONE;
            }
        return hi;
    }

    /**
     * The place for it by someone at (px, pz), {x, y, z}, or null: between {@code near} and {@code far} off them, the nearest ring first and in it the
     * place the least out of its way from (fromX, fromZ), at a height {@code fits}, not {@code kept} free.
     */
    public static double[] by(Ground g, double px, double pz, double fromX, double fromZ, double near, double far, double radius, int uneven, DoublePredicate fits, Kept kept) {
        double from = Math.atan2(fromZ - pz, fromX - px);
        for (double out = near; out <= far; out += RING)
            for (int i = 0; i < BEARINGS; i++) {
                double a = from + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI * 2 / BEARINGS; // straight ahead of it, then ever further round to either side
                double x = Math.floor(px + Math.cos(a) * out) + 0.5, z = Math.floor(pz + Math.sin(a) * out) + 0.5;
                if (kept.at(x, z)) continue;
                int y = stand(g, x, z, radius, uneven);
                if (y != Ground.NONE && fits.test(y)) return new double[] {x, y, z};
            }
        return null;
    }

    /** What it strikes with on its feet. */
    public enum Blow { MAUL, SLAP, BUFFET }

    /**
     * What its blows reach, in blocks for a full-sized dragon from its middle: how far its {@code jaws}, {@code tail} and {@code wings}
     * go, how far to either side of its middle line jaws and tail strike, how far {@code behind} it its wings still do, and the degrees
     * off its nose within which it bites, and beyond which it uses its tail.
     */
    public record Reach(double jaws, double tail, double wings, double jawsWide, double tailWide, double behind, double biteAngle, double tailAngle) {
        /** What reaches someone {@code ahead} of it and {@code right}, or null: its jaws before it, its tail behind it, its wings beside it and under it. */
        public Blow blow(double ahead, double right) {
            double off = Math.hypot(ahead, right), angle = Math.toDegrees(Math.atan2(Math.abs(right), ahead));
            if (ahead > BODY && angle < biteAngle && off <= jaws) return Blow.MAUL;
            if (ahead < -BODY && angle > tailAngle && off <= tail) return Blow.SLAP;
            return off <= wings ? Blow.BUFFET : null;
        }

        /** Whether {@code b} strikes someone there: a narrow place each, so a step aside is enough. */
        public boolean struck(Blow b, double ahead, double right) {
            return switch (b) {
                case MAUL -> ahead > BODY - 0.5 && ahead <= jaws && Math.abs(right) <= jawsWide;
                case SLAP -> ahead < 0.5 - BODY && -ahead <= tail && Math.abs(right) <= tailWide;
                case BUFFET -> ahead > -behind && Math.hypot(ahead, right) <= wings;
            };
        }
    }

    /** Half its body's length: what is nearer its middle is under it, not before or behind it. */
    private static final double BODY = 3;
}
