package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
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
 * Places a structure at a lattice point: the cluster center ({@code satellite = -1}, the main stronghold) or the
 * cluster's satellite with that index. Extends random spread so vanilla's nearest-structure search (Eyes of Ender,
 * /locate) works: each spread region is exactly one lattice cell and its one potential chunk is the lattice point.
 */
public final class ClusterStructurePlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<ClusterStructurePlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .and(Codec.intRange(-1, 15).optionalFieldOf("satellite", -1).forGetter(ClusterStructurePlacement::satellite))
            .apply(inst, ClusterStructurePlacement::new));

    private final int satellite;

    public ClusterStructurePlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt,
            Optional<ExclusionZone> exclusionZone, int satellite) {
        super(locateOffset, method, frequency, salt, exclusionZone, EndOverhaulConfig.lattice().spacingChunks(),
                EndOverhaulConfig.lattice().spacingChunks() - 1, RandomSpreadType.LINEAR);
        this.satellite = satellite;
    }

    public int satellite() {
        return satellite;
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        ClusterLattice lattice = EndLattice.forSeed(seed);
        int s = spacing();
        Cluster c = lattice.cluster(Math.floorDiv(chunkX, s), Math.floorDiv(chunkZ, s));
        if (satellite < 0) return new ChunkPos(c.centerX() >> 4, c.centerZ() >> 4);
        if (satellite >= c.satellites().size()) {
            // No such satellite here: point at the cluster center; isPlacementChunk refuses it for this set.
            return new ChunkPos(c.centerX() >> 4, c.centerZ() >> 4);
        }
        var sat = c.satellites().get(satellite);
        return new ChunkPos(sat.x() >> 4, sat.z() >> 4);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        if (satellite >= 0) {
            int s = spacing();
            Cluster c = EndLattice.forSeed(state.getLevelSeed()).cluster(Math.floorDiv(x, s), Math.floorDiv(z, s));
            if (satellite >= c.satellites().size()) return false;
        }
        ChunkPos p = getPotentialStructureChunk(state.getLevelSeed(), x, z);
        return p.x == x && p.z == z;
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.CLUSTER_PLACEMENT.get();
    }
}
