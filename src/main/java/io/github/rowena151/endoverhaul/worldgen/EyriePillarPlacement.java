package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Places {@code eyrie_pillar} in each chunk that holds the foot of one of its cluster's crystal pillars
 * ({@link EyriePillars}). The pillars scatter up to {@code pillarRingMax} from the perch, past the reach of one
 * structure start, so each pillar starts in its own chunk. Lattice maths only: thread safe.
 */
public final class EyriePillarPlacement extends StructurePlacement {
    public static final MapCodec<EyriePillarPlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .apply(inst, EyriePillarPlacement::new));

    public EyriePillarPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        return !inChunk(state.getLevelSeed(), x, z).isEmpty();
    }

    /** The indices of the pillars whose foot lies in chunk (x, z), of the cluster nearest it. */
    public static List<Integer> inChunk(long seed, int x, int z) {
        if (EndOverhaulConfig.pillarCount() <= 0) return List.of();
        ClusterLattice l = EndLattice.forSeed(seed);
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(((x << 4) + 8) / (double) e, ((z << 4) + 8) / (double) e);
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        // Cheap first: no pillar reaches past the ring's far edge.
        double reach = EndOverhaulConfig.pillarRingMax() + 24;
        double dx = (x << 4) + 8 - perch[0], dz = (z << 4) + 8 - perch[1];
        if (dx * dx + dz * dz > reach * reach) return List.of();
        List<DragonArena.Pillar> ps = EyriePillars.of(seed, c);
        List<Integer> out = new ArrayList<>(1);
        for (int i = 0; i < ps.size(); i++)
            if ((perch[0] + ps.get(i).dx()) >> 4 == x && (perch[1] + ps.get(i).dz()) >> 4 == z) out.add(i);
        return out;
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.EYRIE_PILLAR_PLACEMENT.get();
    }
}
