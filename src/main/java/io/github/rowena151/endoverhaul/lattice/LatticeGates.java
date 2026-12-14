package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.List;

/**
 * Where Lattice Gates stand (docs/02, docs/07): at most one per square region of the End, in the Wastes where four
 * clusters meet, never within {@code clearance} End blocks of any domain's edge. Pure and seeded, so every system
 * (world gen, the Lattice's constellations, the sky) asks the same question and gets the same answer.
 */
public final class LatticeGates {
    /** A gate: its region and its position in End blocks. */
    public record Gate(int ri, int rj, int x, int z) {
        public double distance(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return Math.sqrt(dx * dx + dz * dz);
        }
    }

    /** Whether a gate's portal spans X (walked through along Z); fixed by its position. */
    public static boolean spansX(Gate g) {
        return Math.floorMod(g.x() * 31 + g.z(), 2) == 0;
    }

    /** Where a traveller arriving at the gate stands: three blocks out from the middle of the portal's face. {x, z, yaw}. */
    public static double[] exit(Gate g) {
        return spansX(g) ? new double[] {g.x() + 1.0, g.z() + 3.5, 0.0} : new double[] {g.x() + 3.5, g.z() + 1.0, -90.0};
    }

    private final ClusterLattice lattice;
    private final int region;
    private final int clearance;
    private final int jitter;
    private final int border;
    private final java.util.Map<Long, java.util.Optional<Gate>> cache = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * @param region    side of one gate region in End blocks
     * @param clearance End blocks a gate keeps from every domain's edge
     * @param jitter    End blocks a gate may wander from the meeting point of four clusters
     * @param border    gates stay within this many End blocks of (0, 0) on each axis (the world border)
     */
    public LatticeGates(ClusterLattice lattice, int region, int clearance, int jitter, int border) {
        this.lattice = lattice;
        this.region = Math.max(1024, region);
        this.clearance = Math.max(0, clearance);
        this.jitter = Math.max(0, jitter);
        this.border = border;
    }

    public int region() {
        return region;
    }

    /** The gate of region (ri, rj), if the region holds one. */
    public java.util.Optional<Gate> gate(int ri, int rj) {
        long key = ((long) ri << 32) ^ (rj & 0xffffffffL);
        return cache.computeIfAbsent(key, k -> java.util.Optional.ofNullable(build(ri, rj)));
    }

    /** Clearance from the nearest domain edge, in End blocks (negative inside a domain). */
    public double clearanceAt(double x, double z) {
        int e = lattice.settings().endScale();
        double best = Double.MAX_VALUE;
        for (Cluster c : lattice.clustersAround(x / e, z / e, 1)) best = Math.min(best, (c.distance(x / e, z / e) - c.domainRadius()) * e);
        return best;
    }

    private Gate build(int ri, int rj) {
        int e = lattice.settings().endScale(), s = lattice.settings().clusterSpacing();
        long x0 = (long) ri * region, z0 = (long) rj * region;
        // Meeting points of four clusters whose centroid falls in this region, each nudged by the seed.
        int i0 = (int) Math.floorDiv(x0 / e, s) - 1, j0 = (int) Math.floorDiv(z0 / e, s) - 1;
        int i1 = (int) Math.floorDiv((x0 + region) / e, s) + 1, j1 = (int) Math.floorDiv((z0 + region) / e, s) + 1;
        Gate best = null;
        double bestRoll = Double.MAX_VALUE;
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++) {
                Cluster a = lattice.cluster(i, j), b = lattice.cluster(i + 1, j), c = lattice.cluster(i, j + 1), d = lattice.cluster(i + 1, j + 1);
                double cx = (a.centerX() + b.centerX() + c.centerX() + d.centerX()) / 4.0 * e;
                double cz = (a.centerZ() + b.centerZ() + c.centerZ() + d.centerZ()) / 4.0 * e;
                double ang = roll(ri, rj, i * 31 + j, 1) * 2 * Math.PI, r = roll(ri, rj, i * 31 + j, 2) * jitter;
                int x = (int) Math.round(cx + Math.cos(ang) * r), z = (int) Math.round(cz + Math.sin(ang) * r);
                if (Math.floorDiv(x, region) != ri || Math.floorDiv(z, region) != rj) continue;
                if (Math.abs(x) > border || Math.abs(z) > border) continue;
                if (clearanceAt(x, z) < clearance) continue;
                double pick = roll(ri, rj, i * 31 + j, 3);
                if (pick < bestRoll) {
                    bestRoll = pick;
                    best = new Gate(ri, rj, x, z);
                }
            }
        return best;
    }

    /** Every gate within {@code radius} End blocks of (x, z), nearest first. */
    public List<Gate> near(double x, double z, double radius) {
        List<Gate> out = new ArrayList<>();
        int r0 = (int) Math.floor((x - radius) / region), r1 = (int) Math.floor((x + radius) / region);
        int s0 = (int) Math.floor((z - radius) / region), s1 = (int) Math.floor((z + radius) / region);
        for (int ri = r0; ri <= r1; ri++)
            for (int rj = s0; rj <= s1; rj++) gate(ri, rj).filter(g -> g.distance(x, z) <= radius).ifPresent(out::add);
        out.sort(java.util.Comparator.comparingDouble(g -> g.distance(x, z)));
        return out;
    }

    /** The gate whose region holds End chunk (cx, cz) and whose position lies in that chunk, if any. */
    public java.util.Optional<Gate> gateInChunk(int cx, int cz) {
        int ri = Math.floorDiv(cx * 16, region), rj = Math.floorDiv(cz * 16, region);
        return gate(ri, rj).filter(g -> (g.x() >> 4) == cx && (g.z() >> 4) == cz);
    }

    private double roll(int ri, int rj, int k, int salt) {
        long h = lattice.seed() * 0x9E3779B97F4A7C15L + ri * 0xC2B2AE3D27D4EB4FL + rj * 0x165667B19E3779F9L + k * 0xD6E8FEB86659FD93L + salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
