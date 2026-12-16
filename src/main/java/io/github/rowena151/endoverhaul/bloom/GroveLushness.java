package io.github.rowena151.endoverhaul.bloom;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.lattice.EndZones;

/** How lush a living domain is at End block (x, z), for world gen: {@link DomainLife#lushness} on the lattice. Thread safe. */
public final class GroveLushness {
    private GroveLushness() {}

    public static double at(ClusterLattice l, double x, double z) {
        int e = l.settings().endScale();
        Cluster c = EndZones.domainCluster(l, x / e, z / e);
        return DomainLife.lushness(c.distance(x / e, z / e), c.domainRadius(), EndOverhaulConfig.groveLushnessEdge());
    }
}
