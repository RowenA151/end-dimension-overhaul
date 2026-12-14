package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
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
 * Places a structure at a lattice point: the cluster center ({@code satellite = -1}) or the cluster's satellite with
 * that index, multiplied by {@code scale} (1 in the Overworld, 8 for the End). Extends random spread so vanilla's
 * nearest-structure search (Eyes of Ender, /locate) works: each spread region is exactly one lattice cell (scaled)
 * and its one potential chunk is the lattice point.
 */
public final class ClusterStructurePlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<ClusterStructurePlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .and(inst.group(
                    Codec.intRange(-1, 15).optionalFieldOf("satellite", -1).forGetter(ClusterStructurePlacement::satellite),
                    Codec.intRange(1, 64).optionalFieldOf("scale", 1).forGetter(ClusterStructurePlacement::scale)))
            .apply(inst, ClusterStructurePlacement::new));

    private final int satellite;
    private final int scale;

    public ClusterStructurePlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt,
            Optional<ExclusionZone> exclusionZone, int satellite, int scale) {
        super(locateOffset, method, frequency, salt, exclusionZone, EndOverhaulConfig.lattice().spacingChunks() * scale,
                EndOverhaulConfig.lattice().spacingChunks() * scale - 1, RandomSpreadType.LINEAR);
        this.satellite = satellite;
        this.scale = scale;
    }

    public int satellite() {
        return satellite;
    }

    public int scale() {
        return scale;
    }

    private Cluster clusterFor(long seed, int chunkX, int chunkZ) {
        int s = spacing();
        return EndLattice.forSeed(seed).cluster(Math.floorDiv(chunkX, s), Math.floorDiv(chunkZ, s));
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        return pointOf(clusterFor(seed, chunkX, chunkZ));
    }

    /** This placement's lattice point in a cluster, as a chunk (the center when the cluster has no such satellite). */
    private ChunkPos pointOf(Cluster c) {
        if (satellite < 0 || satellite >= c.satellites().size())
            return new ChunkPos((c.centerX() * scale) >> 4, (c.centerZ() * scale) >> 4);
        var sat = c.satellites().get(satellite);
        return new ChunkPos((sat.x() * scale) >> 4, (sat.z() * scale) >> 4);
    }

    /** Asks the lattice, which also finds satellites that lie outside their own cluster's cell. */
    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return EndLattice.forSeed(state.getLevelSeed()).isPointChunk(satellite, scale, x, z);
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.CLUSTER_PLACEMENT.get();
    }
}
