package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** The question every domain system asks: is this End position inside an active domain, and where is its cloud? */
public final class Domains {
    private Domains() {}

    /** The cluster whose active domain covers End block (x, z), or null (the Wastes, a slain domain, not the End). */
    public static Cluster activeAt(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return null;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(x / e, z / e);
        if (!c.inDomain(x / e, z / e)) return null;
        return DomainRegistry.get(level.getServer()).touch(c.cell(), level.getGameTime()).state() == DomainState.ACTIVE ? c : null;
    }

    /** Height of the breath cloud layer now, following the moon. */
    public static double cloudHeight(Level level) {
        return BreathTide.height(level.getDayTime(), EndOverhaulConfig.cloudMean(), EndOverhaulConfig.tideAmplitude());
    }
}
