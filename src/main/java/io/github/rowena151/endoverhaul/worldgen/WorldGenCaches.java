package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.fen.Rookery;

/**
 * What world gen has worked out from the seed and keeps between chunks. The caches are keyed by seed or by its lattice,
 * which outlives a world, but the answers also rest on the world's structure sets ({@link StructureSpots}) and on which
 * biomes its End has, so all of them are dropped when a server starts and when it has stopped.
 */
public final class WorldGenCaches {
    private WorldGenCaches() {}

    /** Forgets everything. Call with the coming world's structure spots and biome flags already set. */
    public static void clear() {
        FirstSites.clearCaches();
        CausewayStones.clearCaches();
        TallTerrainDensity.clearCaches();
        BigSpireDensity.clearCaches();
        CaveBiomeDensity.clearCaches();
        KeeperDungeonSites.clearCaches();
        WildDungeonSites.clearCache();
        WaypostSites.clearCache();
        EyriePillars.clearCaches();
        KelpBells.clearCaches();
        DeepLayerDensity.clear();
        Rookery.clearCaches();
    }
}
