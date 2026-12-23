package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where a Keeper dungeon whose placement chunk is (cx, cz) may stand, from the seed alone: the sites its start tries,
 * in the order it tries them (rings of chunks out from the placement chunk), each with an island under its whole
 * footprint and clear of every First well. The start ({@code structure/KeeperDungeonStructure}) takes the first of these
 * whose noise columns are thick enough; the vertical terrain keeps the ground of the first few as it was. Thread safe.
 */
public final class KeeperDungeonSites {
    private KeeperDungeonSites() {}

    /** Search radius round the placement chunk for ground, in chunks (pieces must stay within reach of the start chunk). */
    public static final int SEARCH = 4;
    /** Footprint sample points (piece-local x, z): shaft, corridor, hall corners and middle, reward room. */
    public static final int[][] SAMPLES = {{11, 2}, {11, 10}, {1, 5}, {1, 11}, {1, 15}, {21, 15}, {11, 23}, {1, 31}, {21, 31}, {6, 39}, {16, 39}};
    /** The piece's box round its origin, piece-local: x 0..22, z -2..40. */
    public static final int MIN_X = 0, MAX_X = 22, MIN_Z = -2, MAX_Z = 40;

    /** One site a start would try: the piece's origin column and the ring of chunks it lies on. */
    public record Site(int x, int z, int ring) {
        /** Distance from (px, pz) to the dungeon's footprint (0 inside it). */
        public double distance(double px, double pz) {
            double dx = Math.max(0, Math.max(x + MIN_X - px, px - (x + MAX_X))), dz = Math.max(0, Math.max(z + MIN_Z - pz, pz - (z + MAX_Z)));
            return Math.sqrt(dx * dx + dz * dz);
        }
    }

    /**
     * The sites a start in chunk (cx, cz) would try, in its order, that have island under every footprint sample and
     * keep clear of the wells; empty where no dungeon can start there (too near a domain).
     */
    public static List<Site> candidates(ClusterLattice l, int cx, int cz) {
        int x0 = cx << 4, z0 = cz << 4;
        List<Site> out = new ArrayList<>();
        if (!farFromDomains(l, x0 + 11, z0 + 20)) return out;
        for (int r = 0; r <= SEARCH; r++)
            for (int dx = -r; dx <= r; dx++)
                sites:
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    int sx = x0 + dx * 16, sz = z0 + dz * 16 - 12; // the hall over the chunk's middle
                    if (nearWell(l.seed(), sx, sz)) continue;
                    for (int[] p : SAMPLES) if (ClusterIslandsDensity.height(l, sx + p[0], sz + p[1]) <= 0) continue sites;
                    out.add(new Site(sx, sz, r));
                }
        return out;
    }

    /**
     * The sites the dungeon of placement chunk (cx, cz) most likely takes: every candidate on the first ring that has
     * one and on the next (the start takes the first whose noise columns are thick enough, nearly always on that ring).
     */
    public static List<Site> planned(ClusterLattice l, int cx, int cz) {
        if (PLANNED.size() > 4096) PLANNED.clear();
        return PLANNED.computeIfAbsent(new Key(l.seed(), cx, cz), k -> List.copyOf(firstRings(candidates(l, cx, cz))));
    }

    private record Key(long seed, int cx, int cz) {}

    private static final ConcurrentHashMap<Key, List<Site>> PLANNED = new ConcurrentHashMap<>();

    /** Forgets what is cached ({@link WorldGenCaches}). */
    static void clearCaches() {
        PLANNED.clear();
    }

    private static List<Site> firstRings(List<Site> all) {
        if (all.isEmpty()) return all;
        int last = all.get(0).ring() + 1;
        int n = 0;
        while (n < all.size() && all.get(n).ring() <= last) n++;
        return all.subList(0, n);
    }

    /**
     * Whether a dungeon with its origin at (sx, sz) would come within {@code keeper.dungeonWellClearance} of a First
     * well's Heart (its footprint: the piece's box, x 0..22, z -2..40). From the seed alone; thread safe.
     */
    public static boolean nearWell(long seed, int sx, int sz) {
        int c = EndOverhaulConfig.keeperDungeonWellClearance();
        if (c <= 0) return false;
        double mx = sx + 11, mz = sz + 19;
        for (var w : EndLattice.wells(seed).near(mx, mz, c + 32)) {
            double dx = Math.max(0, Math.max(sx + MIN_X - w.x(), w.x() - (sx + MAX_X))), dz = Math.max(0, Math.max(sz + MIN_Z - w.z(), w.z() - (sz + MAX_Z)));
            if (dx * dx + dz * dz < (double) c * c) return true;
        }
        return false;
    }

    /** Whether End block (x, z) lies at least {@code keeper.dungeonDomainDistance} past the nearest domain's edge. */
    public static boolean farFromDomains(ClusterLattice l, double x, double z) {
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(x / e, z / e);
        return (c.distance(x / e, z / e) - c.domainRadius()) * e >= EndOverhaulConfig.keeperDungeonDomainDistance();
    }
}
