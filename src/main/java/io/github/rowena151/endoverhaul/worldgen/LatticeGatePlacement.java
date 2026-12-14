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
 * Places a structure at each Lattice Gate ({@code lattice.LatticeGates}). A random spread whose regions are exactly
 * the gate regions, so /locate and a Drifting Ender Eye's search work; a region with no gate places nothing.
 */
public final class LatticeGatePlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<LatticeGatePlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .apply(inst, LatticeGatePlacement::new));

    public LatticeGatePlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone, EndOverhaulConfig.latticeRegion() / 16,
                EndOverhaulConfig.latticeRegion() / 16 - 1, RandomSpreadType.LINEAR);
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        int s = spacing();
        int ri = Math.floorDiv(chunkX, s), rj = Math.floorDiv(chunkZ, s);
        return EndLattice.gates(seed).gate(ri, rj).map(g -> new ChunkPos(g.x() >> 4, g.z() >> 4)).orElse(new ChunkPos(ri * s, rj * s));
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return EndLattice.gates(state.getLevelSeed()).gateInChunk(x, z).isPresent();
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.LATTICE_GATE_PLACEMENT.get();
    }
}
