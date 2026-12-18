package io.github.rowena151.endoverhaul.lattice;

/**
 * How alive a spot of a living domain is, as a function of its horizontal distance from the domain's centre. Pure
 * maths (no Minecraft types): Breathblooms read their power from it and the Grove's world gen its lushness.
 */
public final class DomainLife {
    private DomainLife() {}

    /**
     * A Breathbloom's power {@code dist} from the centre of a domain of {@code radius} (same unit): 15 at the centre,
     * falling evenly to 1 at the edge, 0 outside (or for a domain with no radius).
     */
    public static int bloomPower(double dist, double radius) {
        if (radius <= 0 || dist < 0 || dist > radius) return 0;
        return Math.max(1, Math.min(15, 1 + (int) Math.floor(14 * (1 - dist / radius) + 1.0e-9)));
    }

    /**
     * Power with the Breath Tide's lift: {@code tide} is the tide's height as a fraction (0 at new moon, 1 at full
     * moon) and adds up to {@code maxBonus}, capped at 15. A bloom with no power (outside a domain) gets none.
     */
    public static int withTide(int power, double tide, int maxBonus) {
        if (power <= 0) return 0;
        double t = Math.max(0, Math.min(1, tide));
        return Math.min(15, power + (int) Math.round(Math.max(0, maxBonus) * t));
    }

    /**
     * Lushness of the Grove {@code dist} from the centre of a domain of {@code radius}: 1 at the centre, falling
     * evenly to {@code edge} at the domain's edge, 0 outside. World gen scales its counts and chances by it.
     */
    public static double lushness(double dist, double radius, double edge) {
        if (radius <= 0 || dist < 0 || dist > radius) return 0;
        double e = Math.max(0, Math.min(1, edge));
        return 1 - (1 - e) * (dist / radius);
    }

    /**
     * The shape of one dragon's life over its domain (plan of record, 2026-12-17): full out to {@code full} of the
     * radius, then halving every {@code halfStep} of the radius, and nothing at all past {@code cutoff}. Fractions of
     * the radius; all config.
     */
    public record Shape(double full, double halfStep, double cutoff) {
        public static final Shape DEFAULT = new Shape(0.70, 0.05, 1.05);

        /** Life {@code dist} from the centre of a domain of {@code radius} (same unit), 0..1. */
        public double at(double dist, double radius) {
            if (radius <= 0 || dist < 0) return 0;
            double f = dist / radius;
            if (f <= full) return 1;
            if (f > cutoff) return 0;
            if (halfStep <= 0) return 0;
            return Math.pow(0.5, (f - full) / halfStep);
        }
    }

    /**
     * How much of a dragon's life is still in its domain {@code sinceKill} ticks after it died: 1 at the kill, falling
     * evenly to 0 over {@code fadeTicks} (at once when that is 0 or less). A negative {@code sinceKill} counts as the kill.
     */
    public static double fade(long sinceKill, long fadeTicks) {
        if (fadeTicks <= 0) return 0;
        double t = Math.max(0, sinceKill) / (double) fadeTicks;
        return Math.max(0, 1 - t);
    }

    /**
     * A slain domain's strength with an egg's seeding in it: whichever is more of the fading life left by the kill
     * ({@code fade}) and the life the egg has brought back ({@code seed}), 0..1.
     */
    public static double seeded(double fade, double seed) {
        return Math.max(0, Math.min(1, Math.max(fade, seed)));
    }

    /**
     * A Dragon Egg's seeding after {@code ticks} more ticks on a Heart: it climbs from what the domain has now (the
     * kept {@code seed}, or the fade left by the kill if that is more, so life never dips when seeding starts) by
     * {@code ticks / seedTicks}, up to 1 (a living domain's level).
     */
    public static double seedAdvance(double seed, double current, long ticks, long seedTicks) {
        double from = Math.max(0, Math.min(1, Math.max(seed, current)));
        if (ticks <= 0) return from;
        if (seedTicks <= 0) return 1;
        return Math.min(1, from + ticks / (double) seedTicks);
    }

    /**
     * Whether a new wild dragon may return to a slain wild domain {@code sinceKill} ticks after its kill: only when
     * returns are on, {@code returnTicks} have passed, and no player stands within the nest's wake distance
     * ({@code watched}), so no one sees it simply appear.
     */
    public static boolean wildReturnDue(boolean on, long sinceKill, long returnTicks, boolean watched) {
        return on && !watched && sinceKill >= Math.max(0, returnTicks);
    }

    /** One domain as the life sum needs it: centre, radius (any one unit) and its dragon's strength now (1 alive, fading after a kill). */
    public record Source(double x, double z, double radius, double strength) {}

    /** Life at (x, z): the sum over every domain of its shape times its strength, capped at 1. */
    public static double life(double x, double z, Iterable<Source> sources, Shape shape) {
        double sum = 0;
        for (Source s : sources) {
            if (s.strength() <= 0) continue;
            sum += s.strength() * shape.at(Math.hypot(x - s.x(), z - s.z()), s.radius());
            if (sum >= 1) return 1;
        }
        return Math.max(0, Math.min(1, sum));
    }

    /**
     * The share of a creature's natural spawns kept at a spot of life {@code life} (0..1): {@code quiet} where nothing
     * lives, all of them at full life, a straight line between (Enderman Overhaul's End variants lean to living domains).
     */
    public static double spawnShare(double life, double quiet) {
        double l = Math.max(0, Math.min(1, life)), q = Math.max(0, Math.min(1, quiet));
        return q + (1 - q) * l;
    }
}
