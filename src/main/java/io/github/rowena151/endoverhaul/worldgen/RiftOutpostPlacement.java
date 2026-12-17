package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Places the far ends of the satellites' extra Rift Gates ({@link RiftExtras}): a chunk is a placement chunk when a
 * planned far half (of a shrine or crypt) lies in it. A random spread of one region per lattice cell (End scale), so
 * /locate finds one per cluster: the first far end its satellites plan.
 */
public final class RiftOutpostPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<RiftOutpostPlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .apply(inst, RiftOutpostPlacement::new));

    public RiftOutpostPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone, cellChunks(), cellChunks() - 1, RandomSpreadType.LINEAR);
    }

    private static int cellChunks() {
        return EndOverhaulConfig.lattice().spacingChunks() * EndOverhaulConfig.lattice().endScale();
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        ClusterLattice l = EndLattice.forSeed(seed);
        int s = spacing();
        Cluster c = l.cluster(Math.floorDiv(chunkX, s), Math.floorDiv(chunkZ, s));
        for (Satellite sat : c.satellites())
            for (RiftExtras.Extra x : RiftExtraGates.plan(l, sat))
                if (x.kind() != RiftExtras.Kind.TARGET) return new ChunkPos(x.farX() >> 4, x.farZ() >> 4);
        return new ChunkPos(Math.floorDiv(chunkX, s) * s, Math.floorDiv(chunkZ, s) * s);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return !RiftExtraGates.farIn(EndLattice.forSeed(state.getLevelSeed()), x, z).isEmpty();
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.RIFT_OUTPOST_PLACEMENT.get();
    }
}
