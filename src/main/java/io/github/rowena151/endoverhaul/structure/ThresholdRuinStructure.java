package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Overworld satellite: a buried, trial-chamber-style ruin with an End aesthetic. Its 2×2 frame's opening sits on the
 * exact lattice satellite point, so the frame lands you in the middle of the satellite island at 8×.
 */
public class ThresholdRuinStructure extends Structure {
    public static final MapCodec<ThresholdRuinStructure> CODEC = simpleCodec(ThresholdRuinStructure::new);

    public ThresholdRuinStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int cx = ctx.chunkPos().getMiddleBlockX(), cz = ctx.chunkPos().getMiddleBlockZ();
        Satellite s = EndLattice.forSeed(ctx.seed()).nearestSatellite(cx, cz);
        if ((s.x() >> 4) != ctx.chunkPos().x || (s.z() >> 4) != ctx.chunkPos().z) return Optional.empty();
        int surface = ctx.chunkGenerator().getFirstOccupiedHeight(s.x(), s.z(), Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        // The stair comes up 42 blocks from the frame, so ground there can differ: bury the ruin under the lower
        // of the two and give the stair a shaft up to the higher entrance ground.
        int entrance = ctx.chunkGenerator().getFirstOccupiedHeight(s.x(), s.z() - ThresholdRuinPiece.FRAME_Z,
                Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int floor = Math.max(ctx.heightAccessor().getMinBuildHeight() + 8, Math.min(surface, entrance) - ThresholdRuinPiece.DEPTH);
        int shaft = Math.max(0, entrance - (floor + ThresholdRuinPiece.DEPTH + 1));
        BlockPos origin = new BlockPos(s.x() - ThresholdRuinPiece.FRAME_X, floor, s.z() - ThresholdRuinPiece.FRAME_Z);
        long seed = ctx.seed();
        // A wing off each side of the hall, of different kinds (ThresholdRuinWingPiece), chosen per ruin.
        int west = ctx.random().nextInt(ThresholdRuinWingPiece.VARIANTS);
        int east = (west + 1 + ctx.random().nextInt(ThresholdRuinWingPiece.VARIANTS - 1)) % ThresholdRuinWingPiece.VARIANTS;
        return Optional.of(new GenerationStub(new BlockPos(s.x(), floor, s.z()), b -> {
            b.addPiece(new ThresholdRuinPiece(origin, seed, shaft));
            b.addPiece(new ThresholdRuinWingPiece(origin, seed, false, west));
            b.addPiece(new ThresholdRuinWingPiece(origin, seed, true, east));
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.THRESHOLD_RUIN.get();
    }
}
