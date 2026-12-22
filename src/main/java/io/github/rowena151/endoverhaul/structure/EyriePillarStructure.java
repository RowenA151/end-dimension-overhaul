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
        List<EyriePillarPlacement.Hit> here = EyriePillarPlacement.inChunk(ctx.seed(), ctx.chunkPos().x, ctx.chunkPos().z);
        if (here.isEmpty()) return Optional.empty();
        int e = EndLattice.forSeed(ctx.seed()).settings().endScale();
        long seed = ctx.seed();
        record Planned(BlockPos at, int index, DragonArena.Pillar pillar, int base, int liftGround, io.github.rowena151.endoverhaul.dragon.CrystalTowers.Kind kind) {}
        List<Planned> planned = new java.util.ArrayList<>();
        for (EyriePillarPlacement.Hit hit : here) {
            int[] perch = DragonArena.perch(hit.cluster(), e, EndOverhaulConfig.perchOffset());
            int floor = EyrieArenaStructure.floorY(ctx, perch);
            if (floor == Integer.MIN_VALUE) continue; // no perch (void): no arena, no pillars
            List<DragonArena.Pillar> all = EyriePillars.of(seed, hit.cluster());
            DragonArena.Pillar p = all.get(hit.index());
            int[] heights = all.stream().mapToInt(DragonArena.Pillar::height).toArray();
            var kind = io.github.rowena151.endoverhaul.dragon.CrystalTowers.kinds(seed, hit.cluster().cell().key(), heights,
                    io.github.rowena151.endoverhaul.config.CrystalTowerConfig.keystones(),
                    io.github.rowena151.endoverhaul.config.CrystalTowerConfig.ruinedShare()).get(hit.index());
            int x = perch[0] + p.dx(), z = perch[1] + p.dz();
            int g = EyrieArenaStructure.height(ctx, x, z);
            // The shaft is sunk four blocks into the ground at its foot (over void it would hang: sites are on land), and
            // keeps at least a dozen blocks of shaft under its top however high the ground stands.
            int base = g < 10 ? EyriePillarPiece.UNGROUNDED : Math.max(EyriePillarPiece.UNGROUNDED + 1, Math.min(p.height() - 12, g - floor - 4));
            // the ground under the tower's gravity crystal, out in front of its climbing face (none over the void)
            int[] f = io.github.rowena151.endoverhaul.dragon.CrystalTowers.faceTowardPerch(p.dx(), p.dz());
            int out = p.radius() + io.github.rowena151.endoverhaul.dragon.CrystalTowers.LIFT_OUT;
            int lg = EyrieArenaStructure.height(ctx, x + f[0] * out, z + f[1] * out);
            planned.add(new Planned(new BlockPos(x, floor, z), hit.index(), p, base, lg < 10 ? EyriePillarPiece.NO_LIFT : lg - floor, kind));
        }
        if (planned.isEmpty()) return Optional.empty();
        return Optional.of(new GenerationStub(planned.get(0).at(), b -> {
            for (Planned q : planned) b.addPiece(new EyriePillarPiece(q.at(), seed, q.index(), q.pillar(), q.base(), q.liftGround(), q.kind()));
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModDragon.EYRIE_PILLAR.get();
    }
}
