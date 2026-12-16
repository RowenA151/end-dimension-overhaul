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
        // The same rule the biomes use: domains differ in size, so the nearest edge, not the nearest centre.
        Cluster c = io.github.rowena151.endoverhaul.lattice.EndZones.domainCluster(l, x / e, z / e);
        if (!c.inDomain(x / e, z / e)) return null;
        return DomainRegistry.get(level.getServer()).touch(c.cell(), level.getGameTime()).state() == DomainState.ACTIVE ? c : null;
    }

    /**
     * Read-only form of {@link #activeAt} for questions asked often (a creature choosing where to walk): records
     * nothing. A domain never yet recorded counts as active, as every domain starts.
     */
    public static boolean isActive(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return false;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Cluster c = io.github.rowena151.endoverhaul.lattice.EndZones.domainCluster(l, x / e, z / e);
        if (!c.inDomain(x / e, z / e)) return false;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c.cell());
        return entry == null || entry.state() == DomainState.ACTIVE;
    }

    /**
     * The cluster whose living domain covers End block (x, z), or null. Read-only, like {@link #isActive}: a domain
     * never yet recorded counts as living.
     */
    public static Cluster livingAt(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return null;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Cluster c = io.github.rowena151.endoverhaul.lattice.EndZones.domainCluster(l, x / e, z / e);
        if (!c.inDomain(x / e, z / e)) return null;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c.cell());
        return entry == null || entry.state() == DomainState.ACTIVE ? c : null;
    }

    /**
     * The living domain whose breath layer can be seen from End block (x, z) outside it: the domain with the nearest
     * edge, if that edge is within {@code domains.layerViewDistance} blocks. Read-only, like {@link #isActive}.
     */
    public static Cluster layerNear(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return null;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Cluster c = io.github.rowena151.endoverhaul.lattice.EndZones.domainCluster(l, x / e, z / e);
        if ((c.distance(x / e, z / e) - c.domainRadius()) * e > EndOverhaulConfig.layerViewDistance()) return null;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c.cell());
        return entry == null || entry.state() == DomainState.ACTIVE ? c : null;
    }

    /** {x, z, radius} of a domain's breath layer, in End blocks. */
    public static int[] layerOf(ServerLevel level, Cluster c) {
        int e = EndLattice.get(level.getServer()).settings().endScale();
        return new int[] {c.centerX() * e, c.centerZ() * e, c.domainRadius() * e};
    }

    /** Height of the breath cloud layer now, following the moon. */
    public static double cloudHeight(Level level) {
        return BreathTide.height(level.getDayTime(), EndOverhaulConfig.cloudMean(), EndOverhaulConfig.tideAmplitude());
    }
}
