package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.BreathZone;
import io.github.rowena151.endoverhaul.dragon.BurnPattern;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.EyrieLayout;
import io.github.rowena151.endoverhaul.dragon.RagwingNest;
import io.github.rowena151.endoverhaul.dragon.WildNest;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.ArrayList;
import java.util.List;

/**
 * The Eyrie's layout on the lattice for world gen (T13): whether an End block is in a nest's breath zone (the perch's or a wild dragon's) (no trees,
 * chorus, grove flora, coral or moss, in any biome) and how much denser the Enhanced Grove grows there. Lattice maths on the seed only: thread safe, no
 * ServerLevel.
 */
public final class EyrieGen {
    private EyrieGen() {}

    private static Cluster cluster(ClusterLattice l, double x, double z) {
        int e = l.settings().endScale();
        return l.nearestCluster(x / e, z / e);
    }

    /** The perch of the cluster nearest End block (x, z). */
    public static int[] perch(long seed, double x, double z) {
        ClusterLattice l = EndLattice.forSeed(seed);
        return DragonArena.perch(cluster(l, x, z), l.settings().endScale(), EndOverhaulConfig.perchOffset());
    }

    /**
     * The nests whose breath zones can reach End block (x, z), as End {@code {x, z}}: the perch of the nearest cluster
     * first, then every wild nest (V1-A) of the 3x3 clusters round it. Seeded lattice maths only.
     */
    public static List<int[]> nests(long seed, double x, double z) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        List<int[]> out = new ArrayList<>(4);
        out.add(DragonArena.perch(cluster(l, x, z), e, EndOverhaulConfig.perchOffset()));
        for (Domain w : l.domainsAround(x / e, z / e)) if (w.isWild()) out.add(new int[] {w.centerX() * e, w.centerZ() * e});
        return out;
    }

    /**
     * How deep End block (x, z) lies in the breath zone round any nest (the cluster's perch or a wild nest): 1 inside,
     * falling to 0 across the zone's loose fringe, 0 outside (see {@link BreathZone}).
     */
    public static double breathDepth(long seed, double x, double z) {
        int max = EndOverhaulConfig.breathZoneMaxRadius();
        if (max <= 0) return 0;
        return BreathZone.depth(seed, nests(seed, x, z), x, z, EndOverhaulConfig.breathZoneMinRadius(),
                EndOverhaulConfig.breathZoneAverageRadius(), max, EndOverhaulConfig.breathZoneEdge());
    }

    /**
     * The breath's mark on End column (x, z) (weak spots 2026-12-18): the burn of the nest among {@code nests} whose
     * zone it lies deepest in (the first is an Eyrie's perch, the rest Ragwings' nests, whose burn is smaller), with lone stray blocks smoothed away (see {@link BurnPattern}). Pure maths: thread safe.
     */
    public static BurnPattern.Mark burn(long seed, List<int[]> nests, int x, int z) {
        int max = EndOverhaulConfig.breathZoneMaxRadius();
        if (max <= 0 || nests.isEmpty()) return BurnPattern.Mark.NONE;
        int min = EndOverhaulConfig.breathZoneMinRadius(), avg = EndOverhaulConfig.breathZoneAverageRadius(), edge = EndOverhaulConfig.breathZoneEdge();
        BurnPattern.Params p = EndOverhaulConfig.burnParams();
        return BurnPattern.smoothed((bx, bz) -> {
            double best = 0;
            int[] at = null;
            boolean wild = false;
            BreathZone.Shape shape = null;
            double reach = max + edge;
            for (int i = 0; i < nests.size(); i++) {
                int[] n = nests.get(i);
                double dx = bx + 0.5 - n[0], dz = bz + 0.5 - n[1];
                if (dx * dx + dz * dz > reach * reach) continue;
                BreathZone.Shape s = BreathZone.shape(seed, n[0], n[1]);
                double t = BreathZone.depth(s, bx + 0.5, bz + 0.5, n[0], n[1], min, avg, max, edge);
                if (t > best) {
                    best = t;
                    at = n;
                    shape = s;
                    wild = i > 0;
                }
            }
            if (at == null) return BurnPattern.Mark.NONE;
            double dx = bx + 0.5 - at[0], dz = bz + 0.5 - at[1];
            double u = Math.sqrt(dx * dx + dz * dz) / Math.max(1, BreathZone.radius(shape, Math.atan2(dz, dx), min, avg, max));
            if (wild) return BurnPattern.small(shape.key() ^ 0xB0A7L, dx, dz, u, best, WildNest.way(seed, at[0], at[1]), EndOverhaulConfig.wildNestBurn(), p);
            return BurnPattern.mark(shape.key() ^ 0xB0A7L, dx, dz, u, best, p);
        }, x, z);
    }

    /** Whether a Ragwing's claws tore the ground at End column (x, z) as it came down to its nest, one of {@code nests}. Pure maths: thread safe. */
    public static boolean furrow(long seed, List<int[]> nests, int x, int z) {
        int landings = EndOverhaulConfig.wildNestLandings(), radius = EndOverhaulConfig.wildNestRadius();
        for (int i = 1; i < nests.size() && landings > 0; i++) {
            int[] n = nests.get(i);
            double dx = x + 0.5 - n[0], dz = z + 0.5 - n[1], reach = radius + 40;
            if (dx * dx + dz * dz <= reach * reach && RagwingNest.furrow(WildNest.way(seed, n[0], n[1]), radius, landings, dx, dz)) return true;
        }
        return false;
    }

    /**
     * Whether End block (x, z) lies in a nest's breath zone (the Eyrie's or a wild dragon's), where nothing lives (in the
     * fringe, by a per-block draw against its depth, so life thins in across the edge).
     */
    public static boolean inNest(long seed, double x, double z) {
        int max = EndOverhaulConfig.breathZoneMaxRadius(), nest = EndOverhaulConfig.nestClearRadius();
        if (max <= 0 && nest <= 0) return false;
        int[] p = perch(seed, x, z);
        if (EyrieLayout.inNest(x, z, p[0], p[1], nest)) return true; // the Roost's own ground, whatever the zone
        if (max <= 0) return false;
        return BreathZone.lifeless(seed, nests(seed, x, z), x, z, EndOverhaulConfig.breathZoneMinRadius(),
                EndOverhaulConfig.breathZoneAverageRadius(), max, EndOverhaulConfig.breathZoneEdge());
    }

    /**
     * Whether End block (x, z) lies where a Ragwing's nest is laid once its dragon comes ({@code dragon/WildNest}), or
     * within {@code margin} blocks of its rim: nothing of the land's own may stand there. Lattice maths only: thread safe.
     */
    public static boolean onWildNest(long seed, double x, double z, int margin) {
        return onWildNest(seed, x, z, x, z, margin);
    }

    /** The same for a piece that covers End (x0, z0) to (x1, z1). */
    public static boolean onWildNest(long seed, double x0, double z0, double x1, double z1, int margin) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        double reach = EndOverhaulConfig.wildNestRadius() + io.github.rowena151.endoverhaul.dragon.RagwingNest.SPREAD + margin;
        for (Domain w : l.domainsAround((x0 + x1) / 2 / e, (z0 + z1) / 2 / e)) {
            if (!w.isWild()) continue;
            double nx = w.centerX() * (double) e, nz = w.centerZ() * (double) e;
            if (Math.hypot(Math.max(0, Math.max(x0 - nx, nx - x1)), Math.max(0, Math.max(z0 - nz, nz - z1))) <= reach) return true;
        }
        return false;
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

    /** Neither in the nest, under the Spire nor on a fallen dragon's ground (the surface's plants find it from above): where trees, chorus and grove flora may grow. */
    public static boolean clear(long seed, double x, double z) {
        return !inNest(seed, x, z) && !inSpire(seed, x, z) && !onDragonfall(seed, x, z);
    }

    private static boolean onDragonfall(long seed, double x, double z) {
        return DragonfallSource.in(EndLattice.forSeed(seed), (int) Math.floor(x), (int) Math.floor(z));
    }

    /** Where wild chorus may root: no part of its sprawl in the breath zone's fringe, and outside the Spire's chorus margin. */
    public static boolean clearForChorus(long seed, double x, double z) {
        return clearForChorus(seed, x, z, 8);
    }

    /** {@link #clearForChorus(long, double, double)} for a plant that reaches {@code reach} blocks from its root. */
    public static boolean clearForChorus(long seed, double x, double z, int reach) {
        if (inSpire(seed, x, z, EndOverhaulConfig.spireChorusMargin()) || onDragonfall(seed, x, z)) return false;
        // None of the plant may reach into the breath zone, not even its loose fringe.
        double diag = reach * 0.75;
        return breathDepth(seed, x, z) <= 0 && breathDepth(seed, x + reach, z) <= 0 && breathDepth(seed, x - reach, z) <= 0
                && breathDepth(seed, x, z + reach) <= 0 && breathDepth(seed, x, z - reach) <= 0 && breathDepth(seed, x + diag, z + diag) <= 0
                && breathDepth(seed, x + diag, z - diag) <= 0 && breathDepth(seed, x - diag, z + diag) <= 0 && breathDepth(seed, x - diag, z - diag) <= 0;
    }

    /**
     * The Enhanced Grove's decoration factor at End block (x, z), for pith trees, Breathbloom and Domain Coral:
     * enhancedGroveFactor on the Grove pockets nearest the Eyrie (within enhancedGroveRadius past its vanilla Wastes
     * clearing, eyrieWastesRadius), 1 in the clearing itself (the island stays vanilla) and beyond.
     */
    public static double decorationFactor(long seed, double x, double z) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        Cluster c = cluster(l, x, z);
        return EyrieLayout.decorationFactor(x, z, c.centerX() * e, c.centerZ() * e, EndOverhaulConfig.biomeRules().eyrieClear(),
                EndOverhaulConfig.enhancedGroveRadius(), EndOverhaulConfig.enhancedGroveFactor());
    }

    /**
     * {@code factor} anywhere in the Enhanced Grove's area (the Eyrie's island and the pockets nearest it: within
     * eyrieWastesRadius + enhancedGroveRadius of the centre), else 1. For its spawns, sound and weather.
     */
    public static double groveFactor(long seed, double x, double z, double factor) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        Cluster c = cluster(l, x, z);
        return EyrieLayout.groveFactor(x, z, c.centerX() * e, c.centerZ() * e,
                Math.max(0, EndOverhaulConfig.biomeRules().eyrieClear()) + EndOverhaulConfig.enhancedGroveRadius(), factor);
    }
}
