package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Places a First well at each site of {@code lattice.FirstWellSites}. A random spread whose regions are exactly the
 * well regions, so /locate, /endoverhaul locate and the exclusion zones of other sets work; a region with no site
 * places nothing.
 */
public final class FirstWellPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<FirstWellPlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .apply(inst, FirstWellPlacement::new));

    public FirstWellPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone, Math.max(4, EndOverhaulConfig.wellRegion() / 16),
                Math.max(0, Math.min(EndOverhaulConfig.wellMargin(), Math.max(4, EndOverhaulConfig.wellRegion() / 16) - 1)), RandomSpreadType.LINEAR);
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        var wells = EndLattice.wells(seed);
        int s = wells.regionChunks();
        int ri = Math.floorDiv(chunkX, s), rj = Math.floorDiv(chunkZ, s);
        return wells.site(ri, rj).map(w -> new ChunkPos(w.chunkX(), w.chunkZ())).orElse(new ChunkPos(ri * s, rj * s));
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return EndLattice.wells(state.getLevelSeed()).siteInChunk(x, z).isPresent();
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.FIRST_WELL_PLACEMENT.get();
    }
}
