package io.github.rowena151.endoverhaul.lattice;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * What the End's locators aim at (the Drifting Ender Eye, an End Rod on a Wayfinder stone): the nearest standing
 * Lattice Gate while gate travel is on ({@code latticeGates.travel}), otherwise (since 1.0.0, when the gates are ruins
 * and the First travel by their wells) the nearest First well. Pure: the sites are the seeded {@link LatticeGates} and
 * {@link FirstWellSites}, so no chunk is loaded or generated to answer; what stands is asked of the caller.
 */
public final class Locators {
    private Locators() {}

    public enum Kind { GATE, WELL }

    /** A locator's target: a gate or a well, at End (x, z). */
    public record Target(Kind kind, int x, int z) {
        public double distance(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return Math.sqrt(dx * dx + dz * dz);
        }

        public static Target of(LatticeGates.Gate g) {
            return new Target(Kind.GATE, g.x(), g.z());
        }

        public static Target of(FirstWellSites.Site s) {
            return new Target(Kind.WELL, s.x(), s.z());
        }
    }

    /**
     * The nearest target to (x, z) at least {@code ignoreWithin} away: a gate within {@code gateRange} that
     * {@code gateStands} while {@code gateTravel}, else a well within {@code wellRange} that {@code wellStands}.
     */
    public static Optional<Target> nearest(boolean gateTravel, double x, double z, double ignoreWithin,
            LatticeGates gates, double gateRange, Predicate<LatticeGates.Gate> gateStands,
            FirstWellSites wells, double wellRange, Predicate<FirstWellSites.Site> wellStands) {
        if (gateTravel) {
            for (LatticeGates.Gate g : gates.near(x, z, gateRange))
                if (g.distance(x, z) >= ignoreWithin && gateStands.test(g)) return Optional.of(Target.of(g));
            return Optional.empty();
        }
        for (FirstWellSites.Site s : wells.near(x, z, wellRange))
            if (s.distance(x, z) >= ignoreWithin && wellStands.test(s)) return Optional.of(Target.of(s));
        return Optional.empty();
    }
}
