package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where a cluster's crystal pillars stand ({@link DragonArena#pillars(long, io.github.rowena151.endoverhaul.lattice.CellPos,
 * int, int, int, double, DragonArena.Site)}), with the site test the world uses: on the island's land (the lattice's
 * island field, so no chunk is read), clear of the Eyrie landing and its chained halves, the Spire, big Wastes spires and
 * the other structures' sites. World gen (the pillar structure, its placement) and the fight at run
 * time (resummon, storm, tours) all ask here, so they agree. Lattice maths on the seed only: thread safe, no ServerLevel.
 */
public final class EyriePillars {
    private EyriePillars() {}

    /** Island height (vanilla units, 80 a plateau) a pillar's foot and its ring of fins need under them. */
    private static final float LAND = 40;
    /** Blocks kept between a pillar's shaft and the Eyrie landing's ring, the Spire, a gate or a structure's site. */
    private static final int CLEAR = 8;

    private record Key(long seed, long cell, int count, int min, int max, double gap, int offset) {}

    private static final ConcurrentHashMap<Key, List<DragonArena.Pillar>> CACHE = new ConcurrentHashMap<>();

    /** Forgets what is cached ({@link WorldGenCaches}). */
    static void clearCaches() {
        CACHE.clear();
    }

    /** The pillars of cluster {@code c}, as offsets from its perch. */
    public static List<DragonArena.Pillar> of(long seed, Cluster c) {
        int count = EndOverhaulConfig.pillarCount(), min = EndOverhaulConfig.pillarRing(), max = EndOverhaulConfig.pillarRingMax(),
                offset = EndOverhaulConfig.perchOffset();
        double gap = EndOverhaulConfig.pillarGapDegrees();
        Key key = new Key(seed, c.cell().key(), count, min, max, gap, offset);
        List<DragonArena.Pillar> hit = CACHE.get(key);
        if (hit != null) return hit;
        if (CACHE.size() > 4096) CACHE.clear();
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        int[] perch = DragonArena.perch(c, e, offset);
        int cx = c.centerX() * e, cz = c.centerZ() * e;
        List<DragonArena.Pillar> ps = List.copyOf(DragonArena.pillars(seed, c.cell(), count, min, max, gap,
                (dx, dz, radius) -> site(seed, l, c, cx, cz, perch[0] + dx, perch[1] + dz, radius)));
        CACHE.put(key, ps);
        return ps;
    }

    /**
     * The pillars the fight should look for at the perch whose floor is {@code floor}: an arena generated before
     * 2026-12-17 has a three-high bedrock post on the floor and the old even ring of pillars at {@code pillarRingRadius};
     * a newer one has the one-block socket and the scattered pillars of {@link #of}.
     */
    public static List<DragonArena.Pillar> forFight(net.minecraft.server.level.ServerLevel end, Cluster c, net.minecraft.core.BlockPos floor) {
        if (end.getBlockState(floor.above(2)).is(net.minecraft.world.level.block.Blocks.BEDROCK))
            return DragonArena.pillars(end.getSeed(), c.cell(), EndOverhaulConfig.pillarCount(), EndOverhaulConfig.pillarRing(), EndOverhaulConfig.pillarGapDegrees());
        return of(end.getSeed(), c);
    }

    /** Whether a pillar of {@code radius} may stand at End (x, z) in cluster {@code c}. */
    private static boolean site(long seed, ClusterLattice l, Cluster c, int cx, int cz, int x, int z, int radius) {
        int foot = radius + 3; // the fins and plinth round the shaft
        // Off the nest's own hill, wherever its rough flanks run.
        int[] perch = DragonArena.perch(c, l.settings().endScale(), EndOverhaulConfig.perchOffset());
        if (Math.hypot(x - perch[0], z - perch[1]) < io.github.rowena151.endoverhaul.structure.EyrieArenaPiece.foot(EndOverhaulConfig.perchRise()) + foot) return false;
        // Its own cluster's land: a pillar never stands across the Wastes on a neighbour's island.
        int e = l.settings().endScale();
        if (!l.nearestCluster(x / (double) e, z / (double) e).cell().equals(c.cell())) return false;
        if (ClusterIslandsDensity.height(l, x, z) < LAND) return false;
        for (int a = 0; a < 8; a++) {
            double t = a * Math.PI / 4;
            if (ClusterIslandsDensity.height(l, x + (int) Math.round(Math.cos(t) * foot), z + (int) Math.round(Math.sin(t) * foot)) < LAND) return false;
        }
        // The landing round the Eyrie centre: its ring of chained halves and their shrines.
        double fromCentre = Math.hypot(x - cx, z - cz);
        if (fromCentre < RiftLattice.EYRIE_RING + 12 + foot + CLEAR) return false;
        for (Satellite s : c.satellites()) {
            int[] h = RiftLattice.eyrieHalf(c, s, e);
            if (Math.hypot(x - h[0], z - h[1]) < foot + CLEAR + 6) return false;
        }
        if (EyrieGen.inSpire(seed, x, z, foot + CLEAR)) return false;
        if (EndOverhaulConfig.bigSpires()) {
            SpireShape s = BigSpireDensity.spireFor(l, x, z);
            if (s != null && Math.hypot(x - s.x(), z - s.z()) < s.reach() + foot + CLEAR) return false;
            SpireShape n = BigSpireDensity.nearest(l, x, z, 1);
            if (n != null && Math.hypot(x - n.x(), z - n.z()) < n.reach() + foot + CLEAR) return false;
        }
        return !BigSpireDensity.structureSiteNear(l, x, z, foot + CLEAR + 24);
    }
}
