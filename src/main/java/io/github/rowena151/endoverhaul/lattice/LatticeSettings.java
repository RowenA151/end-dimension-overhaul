package io.github.rowena151.endoverhaul.lattice;

/**
 * Every number the cluster lattice depends on. All distances are Overworld blocks; the End sees them
 * multiplied by {@link #endScale}. Pure data, no Minecraft types, so it can be unit tested and ported.
 *
 * @param clusterSpacing     size of one lattice cell (one cluster per cell); rounded down to a multiple of 16
 * @param jitter             how far a cluster center may move from its cell center, as a fraction of the spacing
 * @param spawnMinDistance   the spawn cluster's center is at least this far from (0, 0)
 * @param spawnMaxDistance   and at most this far
 * @param minSatellites      fewest satellites per cluster
 * @param maxSatellites      most satellites per cluster
 * @param satelliteMinDistance closest a satellite sits to its cluster center
 * @param satelliteMaxDistance farthest a satellite sits from its cluster center
 * @param domainMargin       domain radius = farthest satellite + this margin
 * @param endScale           End blocks per Overworld block
 * @param satellitePeak      the satellite count clusters are weighted toward (the middle of the peak band)
 * @param satellitePeakWidth counts within this many of the peak weigh fully
 * @param satelliteFalloff   each count further out weighs this times the one inside it (0..1)
 * @param wildChance         share of clusters that hold wild dragon nests besides the Eyrie
 * @param wildMax            most wild nests in one cluster (a cluster with any has 1..wildMax)
 * @param wildRadius         a wild dragon's domain radius
 */
public record LatticeSettings(
        int clusterSpacing,
        double jitter,
        int spawnMinDistance,
        int spawnMaxDistance,
        int minSatellites,
        int maxSatellites,
        int satelliteMinDistance,
        int satelliteMaxDistance,
        int domainMargin,
        int endScale,
        int satellitePeak,
        int satellitePeakWidth,
        double satelliteFalloff,
        double wildChance,
        int wildMax,
        int wildRadius) {

    /** Defaults from docs/02-scale-and-geometry.md, with the default 4,000-block spacing (docs/18). */
    public static final LatticeSettings DEFAULT = new LatticeSettings(4000, 0.2, 600, 1200, 3, 7, 250, 750, 250, 8, 4, 1, 0.15, 0.5, 2, 150);

    /** The lattice alone, with satellite counts spread evenly and no wild nests (tests and older callers). */
    public LatticeSettings(int clusterSpacing, double jitter, int spawnMinDistance, int spawnMaxDistance, int minSatellites,
            int maxSatellites, int satelliteMinDistance, int satelliteMaxDistance, int domainMargin, int endScale) {
        this(clusterSpacing, jitter, spawnMinDistance, spawnMaxDistance, minSatellites, maxSatellites, satelliteMinDistance,
                satelliteMaxDistance, domainMargin, endScale, (minSatellites + maxSatellites) / 2, maxSatellites, 1.0, 0.0, 0, 0);
    }

    public LatticeSettings {
        clusterSpacing = Math.max(16, clusterSpacing - Math.floorMod(clusterSpacing, 16));
        if (jitter < 0 || jitter > 0.4) throw new IllegalArgumentException("jitter must be in [0, 0.4]");
        if (spawnMinDistance < 0 || spawnMaxDistance < spawnMinDistance)
            throw new IllegalArgumentException("spawn distances out of order");
        if (minSatellites < 0 || maxSatellites < minSatellites) throw new IllegalArgumentException("satellite counts out of order");
        if (satelliteMinDistance < 0 || satelliteMaxDistance < satelliteMinDistance)
            throw new IllegalArgumentException("satellite distances out of order");
        if (satelliteFalloff < 0 || satelliteFalloff > 1) throw new IllegalArgumentException("satelliteFalloff must be in [0, 1]");
        if (satellitePeakWidth < 0) throw new IllegalArgumentException("satellitePeakWidth must be at least 0");
        if (wildChance < 0 || wildChance > 1) throw new IllegalArgumentException("wildChance must be in [0, 1]");
        if (wildMax < 0 || wildRadius < 0) throw new IllegalArgumentException("wild nest numbers must be at least 0");
        if (endScale < 1) throw new IllegalArgumentException("endScale must be at least 1");
        if (satelliteMaxDistance + domainMargin > clusterSpacing * (0.5 - jitter))
            throw new IllegalArgumentException("domains would overlap: spacing too small for the satellite distance and margin");
        if (spawnMaxDistance > clusterSpacing * (0.5 + jitter))
            throw new IllegalArgumentException("spawn cluster cannot sit that far from the origin");
    }

    /**
     * How much a cluster with {@code n} satellites weighs in the seeded count: 1 within {@code satellitePeakWidth} of
     * {@code satellitePeak}, times {@code satelliteFalloff} for each count further out; 0 outside min..max.
     */
    public double satelliteWeight(int n) {
        if (n < minSatellites || n > maxSatellites) return 0;
        int out = Math.max(0, Math.abs(n - satellitePeak) - satellitePeakWidth);
        return Math.pow(satelliteFalloff, out);
    }

    /** Spacing in chunks, as structure placement needs it. */
    public int spacingChunks() {
        return clusterSpacing >> 4;
    }
}
