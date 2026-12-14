package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * End arrival room, centered on 8 × a lattice point where frames land you: a satellite island's (with the broken frame
 * and chained portal half) or, with {@code eyrie: true}, the Eyrie's, where the main stronghold's portal arrives.
 */
public class ArrivalRoomStructure extends Structure {
    public static final MapCodec<ArrivalRoomStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i), Codec.BOOL.optionalFieldOf("eyrie", false).forGetter(s -> s.eyrie)).apply(i, ArrivalRoomStructure::new));

    private final boolean eyrie;

    public ArrivalRoomStructure(StructureSettings settings, boolean eyrie) {
        super(settings);
        this.eyrie = eyrie;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        int e = l.settings().endScale();
        int cx = ctx.chunkPos().getMiddleBlockX(), cz = ctx.chunkPos().getMiddleBlockZ();
        int x, z;
        if (eyrie) {
            Cluster c = l.nearestCluster(cx / (double) e, cz / (double) e);
            x = c.centerX() * e;
            z = c.centerZ() * e;
        } else {
            Satellite s = l.nearestSatellite(cx / (double) e, cz / (double) e);
            x = s.x() * e;
            z = s.z() * e;
        }
        if ((x >> 4) != ctx.chunkPos().x || (z >> 4) != ctx.chunkPos().z) return Optional.empty();
        int y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (y < 10) return Optional.empty(); // no island under the point
        long seed = ctx.seed();
        BlockPos center = new BlockPos(x, y - 1, z);
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new ArrivalRoomPiece(center, seed, eyrie))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.ARRIVAL_ROOM.get();
    }
}
