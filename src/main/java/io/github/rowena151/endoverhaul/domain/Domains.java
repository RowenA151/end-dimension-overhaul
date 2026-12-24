package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * The questions every domain system asks, for a cluster's own domain and for a wild dragon's alike: which domain covers
 * this End position (one rule for all, {@link ClusterLattice#domainAt}: the domain whose edge is farthest outside the
 * point), is its dragon alive, where is its cloud, and how much life do the living dragons give this spot.
 */
public final class Domains {
    private Domains() {}

    /** The domain (main or wild) covering End block (x, z), alive or not, or null (the Wastes, not the End). Read-only. */
    public static Domain at(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return null;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Domain d = nearestEdge(l, x / e, z / e);
        return d != null && d.contains(x / e, z / e) ? d : null;
    }

    /**
     * Every domain that can reach Overworld (x, z): the lattice's (main and wild) and the young dragons' small domains
     * near it (docs/20), which the registry keeps. Young domains are runtime state, so they join here, in the server's
     * questions, never in the lattice that world gen reads.
     */
    public static List<Domain> around(ClusterLattice l, double x, double z) {
        List<Domain> out = l.domainsAround(x, z);
        List<Domain> young = DomainRegistry.youngDomains();
        if (young.isEmpty()) return out;
        double reach = l.settings().clusterSpacing();
        for (Domain y : young) if (y.pastEdge(x, z) < reach) out.add(y);
        return out;
    }

    /** The domain (lattice or young) whose edge is nearest Overworld (x, z): the one rule of {@link ClusterLattice#domainAt}, young domains included. */
    public static Domain nearestEdge(ClusterLattice l, double x, double z) {
        Domain best = null;
        double bestD = Double.MAX_VALUE;
        for (Domain d : around(l, x, z)) {
            double past = d.pastEdge(x, z);
            if (past < bestD) {
                bestD = past;
                best = d;
            }
        }
        return best;
    }

    /** The domain whose active dragon covers End block (x, z), or null (the Wastes, a slain domain, not the End). Records the domain. */
    public static Domain activeAt(ServerLevel level, double x, double z) {
        Domain d = at(level, x, z);
        if (d == null) return null;
        return DomainRegistry.get(level.getServer()).touch(d, level.getGameTime()).state() == DomainState.ACTIVE ? d : null;
    }

    /**
     * Read-only form of {@link #activeAt} for questions asked often (a creature choosing where to walk): records
     * nothing. A domain never yet recorded counts as active, as every domain starts.
     */
    public static boolean isActive(ServerLevel level, double x, double z) {
        return livingAt(level, x, z) != null;
    }

    /**
     * The domain whose living dragon covers End block (x, z), or null. Read-only, like {@link #isActive}: a domain
     * never yet recorded counts as living.
     */
    public static Domain livingAt(ServerLevel level, double x, double z) {
        Domain d = at(level, x, z);
        return d != null && living(level, d) ? d : null;
    }

    /** Whether a domain's dragon lives (read-only; a domain never recorded counts as living). */
    public static boolean living(ServerLevel level, Domain d) {
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(d);
        return entry == null || entry.state() == DomainState.ACTIVE;
    }

    /**
     * The domain covering End block (x, z) if its dragon died within the last {@code hollow.afterKillDays}, or null: where a
     * kill still shows its cost, at any height (docs/13). Read-only.
     */
    @javax.annotation.Nullable
    public static Domain latelySlainAt(ServerLevel level, double x, double z) {
        Domain d = at(level, x, z);
        DomainRegistry.Entry entry = d == null ? null : DomainRegistry.get(level.getServer()).peek(d);
        return entry != null && entry.state() == DomainState.SLAIN && level.getGameTime() - entry.stateSince() < EndOverhaulConfig.hollowAfterKillDays() * 24000 ? d : null;
    }

    /** The cluster's own domain covering End block (x, z) if its dragon lives, or null (wild domains are not asked). */
    public static Cluster livingClusterAt(ServerLevel level, double x, double z) {
        Domain d = livingAt(level, x, z);
        return d == null || d.isWild() ? null : EndLattice.get(level.getServer()).cluster(d.cell());
    }

    /**
     * The living domain whose breath layer can be seen from End block (x, z) outside it: the domain with the nearest
     * edge, if that edge is within {@code domains.layerViewDistance} blocks. Read-only, like {@link #isActive}.
     */
    public static Domain layerNear(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return null;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Domain d = nearestEdge(l, x / e, z / e);
        if (d == null || d.pastEdge(x / e, z / e) * e > EndOverhaulConfig.layerViewDistance()) return null;
        return living(level, d) ? d : null;
    }

    /**
     * The domain whose storm can be seen from End block (x, z), as {@link #layerNear}, inside it or out, but also one
     * whose dragon is dead while the storm it left still breaks up ({@link StormBreak}). Read-only.
     */
    public static Domain stormSeen(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return null;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Domain d = nearestEdge(l, x / e, z / e);
        if (d == null || d.pastEdge(x / e, z / e) * e > EndOverhaulConfig.layerViewDistance()) return null;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(d);
        if (entry == null || entry.state() == DomainState.ACTIVE) return d;
        return entry.state() == DomainState.SLAIN
                && StormBreak.shows(level.getGameTime() - entry.stateSince(), io.github.rowena151.endoverhaul.config.DomainSkyConfig.params()) ? d : null;
    }

    /** What a domain's storm is doing: whole, breaking after its dragon's death, or gathering round one that lately rose. */
    public static StormBreak.Phase stormPhase(DomainRegistry.Entry entry, long now) {
        if (entry == null) return StormBreak.Phase.WHOLE;
        if (entry.state() != DomainState.ACTIVE) return StormBreak.Phase.BREAKING;
        // A domain first seen alive has had its storm since the world began.
        return entry.stateSince() != entry.firstSeen() && now - entry.stateSince() < io.github.rowena151.endoverhaul.config.DomainSkyConfig.params().gatherTicks()
                ? StormBreak.Phase.GATHERING : StormBreak.Phase.WHOLE;
    }

    /** {x, z, radius} of a domain's breath layer, in End blocks. */
    public static int[] layerOf(ServerLevel level, Domain d) {
        int e = EndLattice.get(level.getServer()).settings().endScale();
        return new int[] {d.centerX() * e, d.centerZ() * e, d.radius() * e};
    }

    /** {x, z, radius} of a cluster's own domain's breath layer, in End blocks. */
    public static int[] layerOf(ServerLevel level, Cluster c) {
        return layerOf(level, c.main());
    }

    /**
     * End x, z of the spot a domain's dragon perches on: the cluster's perch south of its Eyrie, or a wild dragon's nest.
     */
    public static int[] perch(ServerLevel level, Domain d) {
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        if (d.isWild()) return new int[] {d.centerX() * e, d.centerZ() * e};
        return io.github.rowena151.endoverhaul.dragon.DragonArena.perch(l.cluster(d.cell()), e, EndOverhaulConfig.perchOffset());
    }

    /**
     * How much of its dragon's life a domain gives now: 1 while the dragon lives (or the domain was never recorded),
     * fading to 0 over {@code life.fadeDays} after a kill, 0 once abandoned; but never less than the life a Dragon Egg
     * on a Heart has seeded back into it ({@link DomainSeeding}).
     */
    public static double strength(DomainRegistry.Entry entry, long now) {
        if (entry == null || entry.state() == DomainState.ACTIVE) return 1;
        if (entry.state() == DomainState.ABANDONED) return DomainLife.seeded(0, entry.seed());
        return DomainLife.seeded(DomainLife.fade(now - entry.stateSince(), EndOverhaulConfig.lifeFadeTicks()), entry.seed());
    }

    /**
     * The domains that can give life near End block (x, z), as the life sum takes them: centre and radius in End
     * blocks, and their dragons' strength now. Empty outside the End. Read-only.
     */
    public static List<DomainLife.Source> sources(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return List.of();
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        DomainRegistry reg = DomainRegistry.get(level.getServer());
        long now = level.getGameTime();
        List<DomainLife.Source> out = new ArrayList<>();
        for (Domain d : around(l, x / e, z / e)) {
            double s = strength(reg.peek(d), now);
            if (s > 0) out.add(new DomainLife.Source(d.centerX() * (double) e, d.centerZ() * (double) e, d.radius() * (double) e, s));
        }
        return out;
    }

    /**
     * The life value at End block (x, z), 0..1: the sum over every living (or lately slain) dragon's domain, capped at 1
     * (plan of record, 2026-12-17), or a life source's ({@link LifeSpots}: a Wyrm Clutch) where that is more. 0 outside the End.
     */
    public static double life(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END) return 0;
        double life = DomainLife.life(x, z, sources(level, x, z), EndOverhaulConfig.lifeShape());
        return life >= 1 ? life : Math.max(life, LifeSpots.life(level, x, z)); // Wyrm Clutches and other life sources
    }

    /** Height of the breath cloud layer now, following the moon. */
    public static double cloudHeight(Level level) {
        return BreathTide.height(level.getDayTime(), EndOverhaulConfig.cloudMean(), EndOverhaulConfig.tideAmplitude());
    }
}
