package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.chorus.ElderPith;
import io.github.rowena151.endoverhaul.fen.Rookery;
import io.github.rowena151.endoverhaul.patchbiome.ElderDuskcap;
import io.github.rowena151.endoverhaul.patchbiome.InvertedShelfFeature;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.shelf.CathedralSites;
import io.github.rowena151.endoverhaul.structure.KeeperSurvey;
import io.github.rowena151.endoverhaul.under.SunkRing;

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
        CausewayWaymarkFeature.clearCaches();
        TallTerrainDensity.clearCaches();
        RoughCalm.clearCaches();
        BigSpireDensity.clearCaches();
        CaveBiomeDensity.clearCaches();
        KeeperDungeonSites.clearCaches();
        WildDungeonSites.clearCache();
        WaypostSites.clearCache();
        EyriePillars.clearCaches();
        KelpBells.clearCaches();
        DeepLayerDensity.clear();
        Rookery.clearCaches();
        DragonfallSource.clearCaches();
        HangingWatersSource.clearCaches();
        CathedralSites.clearCaches();
        ElderPith.clearCaches();
        ElderDuskcap.clearCaches();
        InvertedShelfFeature.clearCaches();
        KeeperSurvey.clearCaches();
        RiftExtraGates.clearCaches();
        io.github.rowena151.endoverhaul.structure.DungeonIslandPlan.clearCaches();
        SunkRing.clearCaches();
        io.github.rowena151.endoverhaul.under.DrownedReliquary.clearCaches();
    }
}
