package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Overworld satellite entrance: a small, half-buried stronghold of the builders, in the classic stone-brick style, with
 * a pillager survey camp pitched round its stair. Its portal room's 2×2 Threshold frame sits with its opening on the
 * exact lattice satellite point, so the frame lands you in the middle of the satellite island at 8×. (It replaced the
 * Threshold Ruin; the Keeper now guards a dungeon in the End, {@link KeeperDungeonStructure}.)
 */
public class ThresholdStrongholdStructure extends Structure {
    public static final MapCodec<ThresholdStrongholdStructure> CODEC = simpleCodec(ThresholdStrongholdStructure::new);
    public static final ResourceKey<Structure> KEY = ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
            io.github.rowena151.endoverhaul.EndOverhaul.id("threshold_stronghold"));

    public ThresholdStrongholdStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int cx = ctx.chunkPos().getMiddleBlockX(), cz = ctx.chunkPos().getMiddleBlockZ();
        Satellite s = EndLattice.forSeed(ctx.seed()).nearestSatellite(cx, cz);
        if ((s.x() >> 4) != ctx.chunkPos().x || (s.z() >> 4) != ctx.chunkPos().z) return Optional.empty();
        int surface = ctx.chunkGenerator().getFirstOccupiedHeight(s.x(), s.z(), Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        // The stair comes up 42 blocks from the frame, so ground there can differ: bury the stronghold under the lower
        // of the two and give the stair a shaft up to the higher entrance ground.
        int entrance = ctx.chunkGenerator().getFirstOccupiedHeight(s.x(), s.z() - ThresholdStrongholdPiece.FRAME_Z,
                Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int floor = Math.max(ctx.heightAccessor().getMinBuildHeight() + 8, Math.min(surface, entrance) - ThresholdStrongholdPiece.DEPTH);
        int shaft = Math.max(0, entrance - (floor + ThresholdStrongholdPiece.DEPTH + 1));
        BlockPos origin = new BlockPos(s.x() - ThresholdStrongholdPiece.FRAME_X, floor, s.z() - ThresholdStrongholdPiece.FRAME_Z);
        int ground = Math.max(entrance, floor + ThresholdStrongholdPiece.DEPTH + 1);
        long seed = ctx.seed();
        int[] grounds = StrongholdCampPiece.surveyGround(origin, ctx);
        return Optional.of(new GenerationStub(new BlockPos(s.x(), floor, s.z()), b -> {
            b.addPiece(new ThresholdStrongholdPiece(origin, seed, shaft));
            b.addPiece(new StrongholdCampPiece(origin, seed, ground, grounds));
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.THRESHOLD_STRONGHOLD.get();
    }
}
