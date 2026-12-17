package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.worldgen.EyriePillarPlacement;
import io.github.rowena151.endoverhaul.worldgen.EyriePillars;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * One of a cluster's crystal pillars ({@link EyriePillars}), started from the chunk its foot stands in
 * ({@link EyriePillarPlacement}). Its top stands {@code height} over the perch's floor, as the fight and the resummon
 * expect, whatever the ground under it.
 */
public class EyriePillarStructure extends Structure {
    public static final MapCodec<EyriePillarStructure> CODEC = simpleCodec(EyriePillarStructure::new);

    public EyriePillarStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        List<Integer> here = EyriePillarPlacement.inChunk(ctx.seed(), ctx.chunkPos().x, ctx.chunkPos().z);
        if (here.isEmpty()) return Optional.empty();
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(ctx.chunkPos().getMiddleBlockX() / (double) e, ctx.chunkPos().getMiddleBlockZ() / (double) e);
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        int floor = EyrieArenaStructure.floorY(ctx, perch);
        if (floor == Integer.MIN_VALUE) return Optional.empty(); // no perch (void): no arena, no pillars
        List<DragonArena.Pillar> ps = EyriePillars.of(ctx.seed(), c);
        long seed = ctx.seed();
        int first = here.get(0);
        BlockPos at = new BlockPos(perch[0] + ps.get(first).dx(), floor, perch[1] + ps.get(first).dz());
        return Optional.of(new GenerationStub(at, b -> {
            for (int i : here) {
                DragonArena.Pillar p = ps.get(i);
                int x = perch[0] + p.dx(), z = perch[1] + p.dz();
                int g = EyrieArenaStructure.height(ctx, x, z);
                // The shaft is sunk four blocks into the ground at its foot; over void it hangs (it never should: sites are on land).
                int base = g < 10 ? EyriePillarPiece.UNGROUNDED : Math.max(EyriePillarPiece.UNGROUNDED + 1, g - floor - 4);
                b.addPiece(new EyriePillarPiece(new BlockPos(x, floor, z), seed, i, p, base));
            }
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModDragon.EYRIE_PILLAR.get();
    }
}
