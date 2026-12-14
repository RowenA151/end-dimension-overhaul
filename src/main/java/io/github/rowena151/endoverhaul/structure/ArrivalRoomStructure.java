package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** End satellite island: the quiet arrival room, centered on 8 × the satellite point where its frame lands you. */
public class ArrivalRoomStructure extends Structure {
    public static final MapCodec<ArrivalRoomStructure> CODEC = simpleCodec(ArrivalRoomStructure::new);

    public ArrivalRoomStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        int e = l.settings().endScale();
        int cx = ctx.chunkPos().getMiddleBlockX(), cz = ctx.chunkPos().getMiddleBlockZ();
        Satellite s = l.nearestSatellite(cx / (double) e, cz / (double) e);
        int x = s.x() * e, z = s.z() * e;
        if ((x >> 4) != ctx.chunkPos().x || (z >> 4) != ctx.chunkPos().z) return Optional.empty();
        int y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (y < 10) return Optional.empty(); // no island under the point
        long seed = ctx.seed();
        BlockPos center = new BlockPos(x, y - 1, z);
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new ArrivalRoomPiece(center, seed))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.ARRIVAL_ROOM.get();
    }
}
