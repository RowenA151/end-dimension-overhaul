package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.EyrieLayout;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;

/**
 * The Eyrie's layout on the lattice for world gen (T13): whether an End block is in a perch's nest (no trees, chorus or
 * grove flora) and how much denser the Enhanced Grove grows there. Lattice maths on the seed only: thread safe, no
 * ServerLevel.
 */
public final class EyrieGen {
    private EyrieGen() {}

    private static Cluster cluster(ClusterLattice l, double x, double z) {
        int e = l.settings().endScale();
        return l.nearestCluster(x / e, z / e);
    }

    /** Whether End block (x, z) lies in the nest round its cluster's perch. */
    public static boolean inNest(long seed, double x, double z) {
        int r = EndOverhaulConfig.nestClearRadius();
        if (r <= 0) return false;
        ClusterLattice l = EndLattice.forSeed(seed);
        int[] p = DragonArena.perch(cluster(l, x, z), l.settings().endScale(), EndOverhaulConfig.perchOffset());
        return EyrieLayout.inNest(x, z, p[0], p[1], r);
    }

    /** The Spire's footprint (its rock, tower and forecourt) round End block (x, z), kept clear of trees too. */
    public static boolean inSpire(long seed, double x, double z) {
        return inSpire(seed, x, z, 0);
    }

    /** {@link #inSpire(long, double, double)} with the footprint grown by {@code margin} blocks on every side. */
    public static boolean inSpire(long seed, double x, double z, int margin) {
        if (!EndOverhaulConfig.spire()) return false;
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        Cluster c = cluster(l, x, z);
        int[] s = EyrieLayout.spire(c.centerX() * e, c.centerZ() * e, EndOverhaulConfig.spireOffset());
        double dx = x - s[0], dz = z - s[1];
        return Math.abs(dx) <= 14 + margin && dz >= -24 - margin && dz <= 18 + margin;
    }

    /** Neither in the nest nor under the Spire: where trees, chorus and grove flora may grow. */
    public static boolean clear(long seed, double x, double z) {
        return !inNest(seed, x, z) && !inSpire(seed, x, z);
    }

    /** Where wild chorus may root: clear, and also outside the Spire's chorus margin (a plant sprawls round its root). */
    public static boolean clearForChorus(long seed, double x, double z) {
        return !inNest(seed, x, z) && !inSpire(seed, x, z, EndOverhaulConfig.spireChorusMargin());
    }

    /** The Enhanced Grove's density factor at End block (x, z): enhancedGroveFactor on the Eyrie's island, else 1. */
    public static double groveFactor(long seed, double x, double z) {
        return groveFactor(seed, x, z, EndOverhaulConfig.enhancedGroveFactor());
    }

    public static double groveFactor(long seed, double x, double z, double factor) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        Cluster c = cluster(l, x, z);
        return EyrieLayout.groveFactor(x, z, c.centerX() * e, c.centerZ() * e, EndOverhaulConfig.enhancedGroveRadius(), factor);
    }
}
