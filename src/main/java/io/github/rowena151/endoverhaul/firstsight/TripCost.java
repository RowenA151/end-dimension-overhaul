package io.github.rowena151.endoverhaul.firstsight;

/**
 * What a First-sight trip costs, pure (Rowen, 2026-12-21): {@code levels = min(max, base + ceil(perKm * D + offWellPerKm * W))},
 * D the trip's length in End km, W the km from the target to the nearest standing First well; +{@code cross} from the
 * Overworld (inside the cap), then +{@code mount} for a ridden mount and +{@code leash} per leashed creature (at most
 * {@code leashMax}) on top. Each friend pays {@code share} of the base trip (no extras), rounded up. Priced in levels,
 * like the anvil.
 */
public final class TripCost {
    private TripCost() {}

    public record Params(int base, double perKm, double offWellPerKm, int max, int cross, int mount, int leash, int leashMax, double share) {
        public static final Params DEFAULT = new Params(2, 1.0, 2.0, 30, 5, 2, 1, 2, 0.5);
    }

    /** The base trip: {@code distance} and {@code offWell} in End blocks; {@code fromOverworld} adds the crossing. */
    public static int base(Params p, double distance, double offWell, boolean fromOverworld) {
        double km = Math.max(0, p.perKm() * distance / 1000.0 + p.offWellPerKm() * Math.max(0, offWell) / 1000.0);
        long raw = p.base() + (long) Math.ceil(km - 1e-9) + (fromOverworld ? p.cross() : 0);
        return (int) Math.max(p.base(), Math.min(p.max(), raw));
    }

    /** The leader's price: the base trip plus the mount and leashed creatures brought. */
    public static int leader(Params p, int base, boolean mount, int leashed) {
        return base + (mount ? p.mount() : 0) + p.leash() * Math.max(0, Math.min(p.leashMax(), leashed));
    }

    /** A friend's price: {@code share} of the base trip, rounded up. */
    public static int companion(Params p, int base) {
        return (int) Math.ceil(base * p.share() - 1e-9);
    }

    /** Levels drained by tick {@code t} of a charge {@code chargeTicks} long costing {@code cost}: evenly, all of it by the end. */
    public static int drainedBy(int cost, int t, int chargeTicks) {
        if (cost <= 0 || t <= 0) return 0;
        if (t >= chargeTicks) return cost;
        return (int) Math.min(cost, Math.ceil(cost * (double) t / Math.max(1, chargeTicks) - 1e-9));
    }

    /**
     * Where a trip to End (tx, tz) lands when the target lies inside a living domain centred on (cx, cz) with radius
     * {@code r} (End blocks): at its storm wall, {@code margin} outside, on the side facing (fromX, fromZ). Pure.
     */
    public static double[] stormWall(double tx, double tz, double cx, double cz, double r, double fromX, double fromZ, double margin) {
        double dx = fromX - cx, dz = fromZ - cz, len = Math.hypot(dx, dz);
        if (len < 1e-6) {
            dx = tx - cx;
            dz = tz - cz;
            len = Math.hypot(dx, dz);
        }
        if (len < 1e-6) {
            dx = 1;
            dz = 0;
            len = 1;
        }
        double out = r + margin;
        return new double[] {cx + dx / len * out, cz + dz / len * out};
    }

    /** Where traveller {@code index} (0: the leader) lands round the leader's spot: a ring {@code spacing} apart. */
    public static double[] ring(int index, int count, double spacing) {
        if (index <= 0 || count <= 1) return new double[] {0, 0};
        // The friends stand on a circle round the leader, each spacing from the leader and at least spacing from each other.
        int friends = count - 1;
        double r = Math.max(spacing, spacing / (2 * Math.sin(Math.PI / Math.max(2, friends))));
        double a = 2 * Math.PI * (index - 1) / friends;
        return new double[] {Math.cos(a) * r, Math.sin(a) * r};
    }
}
