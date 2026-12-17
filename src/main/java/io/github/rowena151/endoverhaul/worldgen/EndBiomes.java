package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndZones;

/**
 * The biome layer as world gen and everything else asks it (V1-D): {@link EndZones}'s pure rules with the config's
 * numbers and the First's sites. End block coordinates. Thread safe; never reads live domain state, so a biome and
 * the decoration world gen places by it are fixed by the seed.
 */
public final class EndBiomes {
    private EndBiomes() {}

    /** The biome zone of End block (x, z). */
    public static EndZones.Zone zone(ClusterLattice l, double x, double z) {
        return EndZones.zone(l, x, z, EndOverhaulConfig.biomeRules(), FirstSites.of(l));
    }

    /** Roughly how many End blocks into a Chorus Grove pocket (x, z) lies; 0 or less outside one. */
    public static double groveDepth(ClusterLattice l, double x, double z) {
        return EndZones.groveDepth(l, x, z, EndOverhaulConfig.biomeRules(), FirstSites.of(l));
    }

    /** The life the dragons round End (x, z) would give it alive (main and wild nests), 0..1: what world gen decorates for. */
    public static double potential(ClusterLattice l, double x, double z) {
        double e = l.settings().endScale();
        return EndZones.potential(l, x / e, z / e, EndOverhaulConfig.lifeShape());
    }

    /** The domain (main or wild) whose edge is nearest End (x, z): the one its world-gen decoration belongs to. */
    public static Domain domainNear(ClusterLattice l, double x, double z) {
        double e = l.settings().endScale();
        return l.nearestEdgeDomain(x / e, z / e);
    }

    /** Whether End (x, z) lies inside any dragon's domain, main or wild. */
    public static boolean inDomain(ClusterLattice l, double x, double z) {
        double e = l.settings().endScale();
        return l.domainAt(x / e, z / e).isPresent();
    }

    /** End (x, z)'s distance from its nearest domain's centre as a share of that domain's radius (1 at the edge). */
    public static double domainFraction(ClusterLattice l, double x, double z) {
        double e = l.settings().endScale();
        Domain d = l.nearestEdgeDomain(x / e, z / e);
        return d.radius() <= 0 ? Double.POSITIVE_INFINITY : d.distance(x / e, z / e) / d.radius();
    }
}
