package io.github.rowena151.endoverhaul.bloom;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;

/**
 * How lush a dragon's domain (main or wild) would be at End block (x, z), for world gen: {@link DomainLife#lushness}
 * on the seeded nests. Never the live state (V1-D): world gen places the potential decoration everywhere a dragon
 * reaches, so a slain domain doesn't turn into a patchwork of chunks generated before and after the kill; runtime
 * systems (random ticks, spawners, the client's haze) show whether it is alive or quiet. Thread safe.
 */
public final class GroveLushness {
    private GroveLushness() {}

    public static double at(ClusterLattice l, double x, double z) {
        int e = l.settings().endScale();
        Domain d = EndBiomes.domainNear(l, x, z);
        return DomainLife.lushness(d.distance(x / e, z / e), d.radius(), EndOverhaulConfig.groveLushnessEdge());
    }
}
