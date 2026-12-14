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

    private final long seed;
    private final LatticeSettings settings;
    private final ConcurrentHashMap<Long, Cluster> cache = new ConcurrentHashMap<>();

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
        return cache.computeIfAbsent(new CellPos(i, j).key(), k -> build(new CellPos(i, j)));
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

    /** The domain containing Overworld (x, z), if any. Domains never overlap. */
    public Optional<Cluster> domainAt(double x, double z) {
        Cluster c = nearestCluster(x, z);
        return c.inDomain(x, z) ? Optional.of(c) : Optional.empty();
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

        int span = settings.maxSatellites() - settings.minSatellites() + 1;
        int count = settings.minSatellites() + (int) Math.min(span - 1, Math.floor(unit(cell, SALT_COUNT, 0) * span));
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
        return new Cluster(cell, centerX, centerZ, sats, farthest + settings.domainMargin());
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
