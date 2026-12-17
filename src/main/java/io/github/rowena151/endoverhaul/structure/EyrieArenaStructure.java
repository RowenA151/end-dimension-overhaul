package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The dragon's nest on each Eyrie: a rough hill with a hollow in its top where the dragon lies. Placed from the Eyrie's
 * own chunk. Its crystal pillars are {@link EyriePillarStructure}s of their own.
 */
public class EyrieArenaStructure extends Structure {
    public static final MapCodec<EyrieArenaStructure> CODEC = simpleCodec(EyrieArenaStructure::new);

    public EyrieArenaStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(ctx.chunkPos().getMiddleBlockX() / (double) e, ctx.chunkPos().getMiddleBlockZ() / (double) e);
        if ((c.centerX() * e >> 4) != ctx.chunkPos().x || (c.centerZ() * e >> 4) != ctx.chunkPos().z) return Optional.empty();
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        int ground = height(ctx, perch[0], perch[1]);
        if (ground < 10) return Optional.empty();
        // The nest stands up high on its hill (Rowen: "the dragons roost should maybe be up high on some sort of generated hill").
        int rise = EndOverhaulConfig.perchRise();
        BlockPos origin = new BlockPos(perch[0], ground + rise - 1, perch[1]);
        long seed = ctx.seed();
        return Optional.of(new GenerationStub(origin, b -> b.addPiece(new EyrieArenaPiece(origin, seed, c.cell(), rise))));
    }

    /**
     * The perch floor's y for the perch at {@code perch}: the block under the bedrock socket at the bottom of the nest's
     * hollow ({@link io.github.rowena151.endoverhaul.dragon.EyrieRewards#floor}); {@code Integer.MIN_VALUE} over the void.
     */
    static int floorY(GenerationContext ctx, int[] perch) {
        int ground = height(ctx, perch[0], perch[1]);
        if (ground < 10) return Integer.MIN_VALUE;
        return ground + EndOverhaulConfig.perchRise() - 1 - EyrieArenaPiece.HOLLOW - 1;
    }

    static int height(GenerationContext ctx, int x, int z) {
        return ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModDragon.EYRIE_ARENA.get();
    }
}
