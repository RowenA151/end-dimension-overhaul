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
 * Overworld satellite entrance: a small, half-buried stronghold of the builders, in the classic stone-brick style, held
 * by one of four {@link StrongholdKind}s. Its portal room's 2×2 Threshold frame sits with its opening on the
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
        // Some were never found: far below, sealed, no camp.
        StrongholdKind kind = kind(ctx.seed(), s.x(), s.z());
        boolean deep = kind == StrongholdKind.SEALED;
        int below = deep ? io.github.rowena151.endoverhaul.config.EndOverhaulConfig.strongholdDeepDepth() : ThresholdStrongholdPiece.DEPTH;
        int floor = Math.max(ctx.heightAccessor().getMinBuildHeight() + 8, Math.min(surface, entrance) - below);
        int shaft = deep ? 0 : Math.max(0, entrance - (floor + ThresholdStrongholdPiece.DEPTH + 1));
        BlockPos origin = new BlockPos(s.x() - ThresholdStrongholdPiece.FRAME_X, floor, s.z() - ThresholdStrongholdPiece.FRAME_Z);
        int ground = Math.max(entrance, floor + ThresholdStrongholdPiece.DEPTH + 1);
        long seed = ctx.seed();
        StrongholdCampPiece.Site camp = deep ? null : StrongholdCampPiece.site(origin, ground, StrongholdCampPiece.Camp.of(kind, ctx.seed(), origin), ctx);
        return Optional.of(new GenerationStub(new BlockPos(s.x(), floor, s.z()), b -> {
            b.addPiece(new ThresholdStrongholdPiece(origin, seed, shaft, kind));
            if (camp != null) b.addPiece(new StrongholdCampPiece(camp, seed));
        }));
    }

    /** Who holds the stronghold at satellite point (x, z) of world {@code seed}: from the seed and the config alone, no chunk needed. */
    public static StrongholdKind kind(long seed, int x, int z) {
        return io.github.rowena151.endoverhaul.config.StrongholdConfig.kind(roll(seed, x, z));
    }

    /** A stable roll in [0, 1) for the stronghold at satellite point (x, z) of world {@code seed}. */
    private static double roll(long seed, int x, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ 0x5DEECE66DL;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.THRESHOLD_STRONGHOLD.get();
    }
}
