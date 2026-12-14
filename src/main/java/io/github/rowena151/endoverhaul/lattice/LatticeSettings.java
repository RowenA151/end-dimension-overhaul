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
        int endScale) {

    /** Defaults from docs/02-scale-and-geometry.md, with the default 4,000-block spacing (docs/18). */
    public static final LatticeSettings DEFAULT = new LatticeSettings(4000, 0.2, 600, 1200, 4, 9, 250, 750, 250, 8);

    public LatticeSettings {
        clusterSpacing = Math.max(16, clusterSpacing - Math.floorMod(clusterSpacing, 16));
        if (jitter < 0 || jitter > 0.4) throw new IllegalArgumentException("jitter must be in [0, 0.4]");
        if (spawnMinDistance < 0 || spawnMaxDistance < spawnMinDistance)
            throw new IllegalArgumentException("spawn distances out of order");
        if (minSatellites < 0 || maxSatellites < minSatellites) throw new IllegalArgumentException("satellite counts out of order");
        if (satelliteMinDistance < 0 || satelliteMaxDistance < satelliteMinDistance)
            throw new IllegalArgumentException("satellite distances out of order");
        if (endScale < 1) throw new IllegalArgumentException("endScale must be at least 1");
        if (satelliteMaxDistance + domainMargin > clusterSpacing * (0.5 - jitter))
            throw new IllegalArgumentException("domains would overlap: spacing too small for the satellite distance and margin");
        if (spawnMaxDistance > clusterSpacing * (0.5 + jitter))
            throw new IllegalArgumentException("spawn cluster cannot sit that far from the origin");
    }

    /** Spacing in chunks, as structure placement needs it. */
    public int spacingChunks() {
        return clusterSpacing >> 4;
    }
}
