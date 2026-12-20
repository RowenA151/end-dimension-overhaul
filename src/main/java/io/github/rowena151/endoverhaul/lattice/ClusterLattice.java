package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The seeded lattice of clusters: the single source of truth for where strongholds, satellites, Eyries and
 * domains are, in both the Overworld and the End. Deterministic from (seed, settings), thread safe, and free of
 * Minecraft types so world generation (including C2ME's parallel workers) can call it from any thread.
 *
 * <p>Layout: the Overworld is cut into square cells of {@code clusterSpacing}; each cell holds exactly one
 * cluster whose center is the cell center moved by up to {@code jitter * spacing}. Cell (0, 0) is special: its
 * center is placed {@code spawnMinDistance..spawnMaxDistance} from the world origin so a cluster is always
 * within reach of spawn.
 */
public final class ClusterLattice {
    private static final long SALT_CENTER = 0x5DEECE66DL;
    private static final long SALT_COUNT = 0x2545F4914F6CDD1DL;
    private static final long SALT_SAT = 0x9E3779B97F4A7C15L;
    private static final long SALT_WILD = 0x632BE59BD9B4E019L;
    /** Tries per wild nest at finding a clear spot before the cluster does without it. */
    private static final int WILD_TRIES = 24;
    /** A wild domain keeps this many of its radii clear of any other domain's edge (its life is 0 past 105%). */
    private static final double WILD_CLEAR = 1.05;

    private final long seed;
    private final LatticeSettings settings;
    private final ConcurrentHashMap<Long, Cluster> cache = new ConcurrentHashMap<>();
    /** Clusters without their wild nests: what placing a neighbour's nests needs to know (no recursion into the cache). */
    private final ConcurrentHashMap<Long, Cluster> bases = new ConcurrentHashMap<>();

    public ClusterLattice(long seed, LatticeSettings settings) {
        this.seed = seed;
        this.settings = settings;
    }

    public long seed() {
        return seed;
    }

    public LatticeSettings settings() {
        return settings;
    }

    /** The cell containing Overworld block (x, z). */
    public CellPos cellAt(double x, double z) {
        int s = settings.clusterSpacing();
        return new CellPos((int) Math.floor(x / s), (int) Math.floor(z / s));
    }

    public Cluster cluster(int i, int j) {
        return cache.computeIfAbsent(CacheKeys.of(i, j), k -> build(new CellPos(i, j)));
    }

    public Cluster cluster(CellPos cell) {
        return cluster(cell.i(), cell.j());
    }

    /** The cluster whose center is nearest to Overworld (x, z). Cells are large enough that a 3×3 search is exact. */
    public Cluster nearestCluster(double x, double z) {
        CellPos c = cellAt(x, z);
        Cluster best = null;
        double bestD = Double.MAX_VALUE;
        for (int di = -1; di <= 1; di++) {
            for (int dj = -1; dj <= 1; dj++) {
                Cluster cl = cluster(c.i() + di, c.j() + dj);
                double d = cl.distance(x, z);
                if (d < bestD) {
                    bestD = d;
                    best = cl;
                }
            }
        }
        return best;
    }

    /**
     * The domain covering Overworld (x, z), main or wild, if any: of the domains round it, the one whose edge is
     * farthest outside the point (least distance minus radius). The one inside-a-domain rule every system shares.
     */
    public Optional<Domain> domainAt(double x, double z) {
        Domain d = nearestEdgeDomain(x, z);
        return d.contains(x, z) ? Optional.of(d) : Optional.empty();
    }

    /** As {@link #domainAt}, main domains only: the cluster whose own domain covers (x, z). */
    public Optional<Cluster> clusterDomainAt(double x, double z) {
        Cluster c = EndZones.domainCluster(this, x, z);
        return c.inDomain(x, z) ? Optional.of(c) : Optional.empty();
    }

    /** The domain (main or wild) whose edge is nearest Overworld (x, z) (least distance minus radius, over the 3x3 cells). */
    public Domain nearestEdgeDomain(double x, double z) {
        Domain best = null;
        double bestD = Double.MAX_VALUE;
        for (Domain d : domainsAround(x, z)) {
            double past = d.pastEdge(x, z);
            if (past < bestD) {
                bestD = past;
                best = d;
            }
        }
        return best;
    }

    /**
     * Overworld blocks past the nearest domain's edge (main or wild) of the 3x3 clusters round Overworld (x, z)
     * (negative inside one). Allocates nothing: world gen asks it per column.
     */
    public double pastAnyEdge(double x, double z) {
        int s = settings.clusterSpacing();
        int ci = (int) Math.floor(x / s), cj = (int) Math.floor(z / s);
        double best = Double.MAX_VALUE;
        for (int di = -1; di <= 1; di++)
            for (int dj = -1; dj <= 1; dj++) {
                Cluster cl = cluster(ci + di, cj + dj);
                best = Math.min(best, cl.distance(x, z) - cl.domainRadius());
                List<Domain> wild = cl.wild();
                for (int k = 0, n = wild.size(); k < n; k++) best = Math.min(best, wild.get(k).pastEdge(x, z));
            }
        return best;
    }

    /** Every domain (main and wild) of the 3x3 clusters round Overworld (x, z): every one that can reach it. */
    public List<Domain> domainsAround(double x, double z) {
        CellPos c = cellAt(x, z);
        List<Domain> out = new ArrayList<>(12);
        for (int di = -1; di <= 1; di++)
            for (int dj = -1; dj <= 1; dj++) out.addAll(cluster(c.i() + di, c.j() + dj).domains());
        return out;
    }

    /** The domain with this key among the 3x3 clusters round Overworld (x, z), or null. */
    public Domain domainByKey(long key, double x, double z) {
        for (Domain d : domainsAround(x, z)) if (d.key() == key) return d;
        return null;
    }

    /** The satellite nearest to Overworld (x, z), across neighbouring clusters. */
    public Satellite nearestSatellite(double x, double z) {
        CellPos c = cellAt(x, z);
        Satellite best = null;
        long bestD = Long.MAX_VALUE;
        for (int di = -1; di <= 1; di++) {
            for (int dj = -1; dj <= 1; dj++) {
                for (Satellite s : cluster(c.i() + di, c.j() + dj).satellites()) {
                    long d = s.distanceSq(x, z);
                    if (d < bestD) {
                        bestD = d;
                        best = s;
                    }
                }
            }
        }
        return best;
    }

    /**
     * Whether chunk (chunkX, chunkZ), in a dimension at {@code scale} lattice blocks per Overworld block, holds a
     * lattice point: a cluster center ({@code satellite < 0}) or that cluster's satellite number {@code satellite}.
     * Satellites can lie outside their own cell (the spawn cluster's reach across the axes), so the 3×3 cells around
     * the chunk are asked.
     */
    public boolean isPointChunk(int satellite, int scale, int chunkX, int chunkZ) {
        long cellChunks = (long) settings.clusterSpacing() * scale >> 4;
        int ci = (int) Math.floorDiv(chunkX, cellChunks), cj = (int) Math.floorDiv(chunkZ, cellChunks);
        for (int di = -1; di <= 1; di++) {
            for (int dj = -1; dj <= 1; dj++) {
                Cluster c = cluster(ci + di, cj + dj);
                int x, z;
                if (satellite < 0) {
                    x = c.centerX();
                    z = c.centerZ();
                } else if (satellite < c.satellites().size()) {
                    x = c.satellites().get(satellite).x();
                    z = c.satellites().get(satellite).z();
                } else continue;
                if (Math.floorDiv((long) x * scale, 16) == chunkX && Math.floorDiv((long) z * scale, 16) == chunkZ) return true;
            }
        }
        return false;
    }

    /** Every cluster whose cell lies within {@code radiusCells} cells of the cell containing (x, z), nearest first. */
    public List<Cluster> clustersAround(double x, double z, int radiusCells) {
        CellPos c = cellAt(x, z);
        List<Cluster> out = new ArrayList<>();
        for (int di = -radiusCells; di <= radiusCells; di++)
            for (int dj = -radiusCells; dj <= radiusCells; dj++)
                out.add(cluster(c.i() + di, c.j() + dj));
        out.sort(Comparator.comparingDouble(cl -> cl.distance(x, z)));
        return out;
    }

    private Cluster build(CellPos cell) {
        Cluster base = base(cell);
        return new Cluster(cell, base.centerX(), base.centerZ(), base.satellites(), base.domainRadius(), base.baseAngle(), wildNests(base));
    }

    private Cluster base(CellPos cell) {
        return bases.computeIfAbsent(CacheKeys.of(cell.i(), cell.j()), k -> buildBase(cell));
    }

    /** How many satellites a cluster has, weighted by {@link LatticeSettings#satelliteWeight}. */
    int satelliteCount(double u) {
        double total = 0;
        for (int n = settings.minSatellites(); n <= settings.maxSatellites(); n++) total += settings.satelliteWeight(n);
        if (total <= 0) return settings.minSatellites();
        double pick = u * total;
        for (int n = settings.minSatellites(); n <= settings.maxSatellites(); n++) {
            pick -= settings.satelliteWeight(n);
            if (pick < 0) return n;
        }
        return settings.maxSatellites();
    }

    /**
     * The cluster's wild nests: with chance {@code wildChance}, 1..wildMax of them, each out past the main domain's edge
     * by its own reach, clear of every neighbour's domain, nearer its own cluster's centre than any other (so the
     * island field, which asks the nearest cluster, raises its island) and clear of the line halfway to every
     * neighbour by its reach, so two clusters' wild dragons never share ground. A nest that finds no such spot is left out.
     */
    private List<Domain> wildNests(Cluster c) {
        int r = settings.wildRadius();
        if (r <= 0 || settings.wildMax() <= 0 || unit(c.cell(), SALT_WILD, 0) >= settings.wildChance()) return List.of();
        int want = 1 + (int) Math.min(settings.wildMax() - 1, Math.floor(unit(c.cell(), SALT_WILD, 1) * settings.wildMax()));
        List<Cluster> near = new ArrayList<>(8);
        for (int di = -1; di <= 1; di++)
            for (int dj = -1; dj <= 1; dj++)
                if (di != 0 || dj != 0) near.add(base(new CellPos(c.cell().i() + di, c.cell().j() + dj)));
        double clear = r * WILD_CLEAR;
        List<Domain> out = new ArrayList<>(want);
        int n = 2;
        for (int k = 0; k < want; k++) {
            for (int t = 0; t < WILD_TRIES; t++, n += 2) {
                double a = unit(c.cell(), SALT_WILD, n) * Math.PI * 2;
                double d = c.domainRadius() + clear + unit(c.cell(), SALT_WILD, n + 1) * r;
                double x = c.centerX() + Math.cos(a) * d, z = c.centerZ() + Math.sin(a) * d;
                if (!clearOf(x, z, c, near, out, clear)) continue;
                out.add(new Domain(c.cell(), out.size() + 1, (int) Math.floor(x), (int) Math.floor(z), r));
                break;
            }
        }
        return out;
    }

    private static boolean clearOf(double x, double z, Cluster own, List<Cluster> near, List<Domain> placed, double clear) {
        double dOwn = own.distance(x, z);
        for (Cluster o : near) {
            double dO = o.distance(x, z);
            if (dO - o.domainRadius() < clear) return false;
            // distance to the perpendicular bisector between the two centres, on own's side
            double gap = Math.hypot(o.centerX() - own.centerX(), o.centerZ() - own.centerZ());
            if (gap <= 0 || (dO * dO - dOwn * dOwn) / (2 * gap) < clear) return false;
        }
        for (Domain p : placed) if (p.distance(x, z) < 2 * clear) return false;
        return true;
    }

    private Cluster buildBase(CellPos cell) {
        int s = settings.clusterSpacing();
        double cx, cz;
        if (cell.i() == 0 && cell.j() == 0) {
            double[] sp = spawnCenter();
            cx = sp[0];
            cz = sp[1];
        } else {
            double j = settings.jitter() * s;
            cx = (cell.i() + 0.5) * s;
            cz = (cell.j() + 0.5) * s;
            // The spawn cluster sits near the origin, off its grid point, so a neighbour's jitter could bring the two
            // domains together. Retry the jitter a few times, then fall back to the grid point (always clear).
            boolean nearSpawn = Math.abs(cell.i()) <= 1 && Math.abs(cell.j()) <= 1;
            double[] sp = nearSpawn ? spawnCenter() : null;
            double gap = 2.0 * (settings.satelliteMaxDistance() + settings.domainMargin());
            for (int attempt = 0; attempt < 8; attempt++) {
                double x = cx + (unit(cell, SALT_CENTER, attempt * 2) * 2 - 1) * j;
                double z = cz + (unit(cell, SALT_CENTER, attempt * 2 + 1) * 2 - 1) * j;
                if (!nearSpawn || Math.hypot(x - sp[0], z - sp[1]) > gap) {
                    cx = x;
                    cz = z;
                    break;
                }
            }
        }
        int centerX = (int) Math.floor(cx), centerZ = (int) Math.floor(cz);

        int count = satelliteCount(unit(cell, SALT_COUNT, 0));
        List<Satellite> sats = new ArrayList<>(count);
        double baseAngle = unit(cell, SALT_SAT, 999) * Math.PI * 2;
        int farthest = 0;
        for (int k = 0; k < count; k++) {
            // Star/hex pattern: evenly spaced spokes with up to a third of a spoke of angular noise.
            double spoke = Math.PI * 2 / count;
            double a = baseAngle + k * spoke + (unit(cell, SALT_SAT, k * 2) - 0.5) * spoke / 3;
            double r = settings.satelliteMinDistance()
                    + (settings.satelliteMaxDistance() - settings.satelliteMinDistance()) * unit(cell, SALT_SAT, k * 2 + 1);
            int sx = centerX + (int) Math.round(Math.cos(a) * r);
            int sz = centerZ + (int) Math.round(Math.sin(a) * r);
            sats.add(new Satellite(cell, k, sx, sz));
            farthest = Math.max(farthest, (int) Math.ceil(Math.hypot(sx - centerX, sz - centerZ)));
        }
        return new Cluster(cell, centerX, centerZ, sats, farthest + settings.domainMargin(), baseAngle, List.of());
    }

    /** The spawn cluster's center: at spawn distance from the origin, kept inside the cell's first quadrant. */
    private double[] spawnCenter() {
        CellPos cell = new CellPos(0, 0);
        double angle = Math.toRadians(30 + 30 * unit(cell, SALT_CENTER, 0));
        double r = settings.spawnMinDistance() + (settings.spawnMaxDistance() - settings.spawnMinDistance()) * unit(cell, SALT_CENTER, 1);
        return new double[] {Math.cos(angle) * r, Math.sin(angle) * r};
    }

    /** A uniform double in [0, 1) from (seed, cell, salt, n). */
    private double unit(CellPos cell, long salt, int n) {
        long h = seed ^ salt;
        h = mix(h + cell.i() * 0x9E3779B97F4A7C15L);
        h = mix(h + cell.j() * 0xC2B2AE3D27D4EB4FL);
        h = mix(h + n * 0x165667B19E3779F9L);
        return (h >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
