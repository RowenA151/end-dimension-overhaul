package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.List;

/**
 * Where an old nest's young dragons settle (docs/20, "Young dragons"): on an island at the rim of their parent's
 * domain, on the side away from the other dragons, each young dragon's small domain clear of every other dragon's
 * domain (its parent's excepted: it pushes the parent's life outward). Spots that fit nowhere are left out, so a nest
 * may get fewer young than it wanted, or none. Pure: any one unit, deterministic from the seed.
 */
public final class YoungSites {
    private YoungSites() {}

    /** A dragon's domain as the placing needs it: centre and radius. */
    public record Circle(double x, double z, double radius) {}

    /** Whether there is ground (an island) for a young dragon at (x, z). Asked last: it is the dear test. */
    @FunctionalInterface
    public interface Ground {
        boolean at(double x, double z);
    }

    /**
     * The rules: young domains of {@code radius}, settled {@code rimMin..rimMax} of the parent's radius from its centre,
     * kept {@code clearance} times the summed radii from every other domain's centre (1: just not overlapping), tried
     * at {@code tries} bearings round the parent, the side away from the other dragons first, and at {@code samples}
     * distances across the rim on each bearing (the first at a seeded distance, the rest spread evenly from it).
     */
    public record Rules(double radius, double rimMin, double rimMax, double clearance, int tries, int samples) {
        public Rules(double radius, double rimMin, double rimMax, double clearance, int tries) {
            this(radius, rimMin, rimMax, clearance, tries, 1);
        }
    }

    /**
     * Up to {@code count} young dragons' domain centres {x, z} for parent domain {@code parent}, clear of {@code others}
     * (every other dragon's domain near it, other young ones included, the parent left out) and of each other.
     */
    public static List<double[]> pick(Circle parent, List<Circle> others, int count, Rules rules, long seed, Ground ground) {
        List<double[]> out = new ArrayList<>();
        if (count <= 0 || rules.radius() <= 0 || parent.radius() <= 0) return out;
        double away = awayBearing(parent, others, seed);
        int tries = Math.max(1, rules.tries());
        double step = Math.PI * 2 / tries;
        List<Circle> placed = new ArrayList<>(others);
        for (int t = 0; t < tries && out.size() < count; t++) {
            // away first, then alternately either side of it, ever further round
            int k = (t + 1) / 2;
            double a = away + (t % 2 == 1 ? k : -k) * step;
            double lo = Math.min(rules.rimMin(), rules.rimMax()), hi = Math.max(rules.rimMin(), rules.rimMax());
            int samples = Math.max(1, rules.samples());
            double first = unit(seed, t);
            for (int s = 0; s < samples; s++) {
                double f = (first + s / (double) samples) % 1.0;
                double d = parent.radius() * (lo + (hi - lo) * f);
                double x = parent.x() + Math.cos(a) * d, z = parent.z() + Math.sin(a) * d;
                if (!clear(x, z, rules.radius(), placed, rules.clearance())) continue;
                if (!ground.at(x, z)) continue;
                out.add(new double[] {x, z});
                placed.add(new Circle(x, z, rules.radius()));
                break;
            }
        }
        return out;
    }

    /**
     * The bearing (radians, 0 = +x, growing toward +z) from the parent's centre that points away from the other
     * dragons: the sum of unit vectors from each of them toward the parent, the nearer edges weighing more. A parent
     * with no neighbours gets a bearing from the seed.
     */
    public static double awayBearing(Circle parent, List<Circle> others, long seed) {
        double vx = 0, vz = 0;
        for (Circle o : others) {
            double dx = parent.x() - o.x(), dz = parent.z() - o.z();
            double d = Math.hypot(dx, dz);
            if (d < 1.0e-6) continue;
            double gap = Math.max(1, d - o.radius() - parent.radius());
            vx += dx / d / gap;
            vz += dz / d / gap;
        }
        if (Math.hypot(vx, vz) < 1.0e-12) return unit(seed, -1) * Math.PI * 2;
        return Math.atan2(vz, vx);
    }

    /** Whether a domain of {@code radius} at (x, z) keeps {@code clearance} times the summed radii from each of {@code others}. */
    public static boolean clear(double x, double z, double radius, List<Circle> others, double clearance) {
        for (Circle o : others)
            if (Math.hypot(x - o.x(), z - o.z()) < (radius + o.radius()) * Math.max(0, clearance)) return false;
        return true;
    }

    /** How many young an old nest wants: 1..max, from the seed (none when max is 0). */
    public static int count(long seed, int max) {
        if (max <= 0) return 0;
        return 1 + (int) Math.min(max - 1, Math.floor(unit(seed, 99) * max));
    }

    /** A uniform double in [0, 1) from (seed, n). */
    static double unit(long seed, int n) {
        long h = seed + n * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
