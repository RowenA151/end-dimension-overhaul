package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.EyrieLayout;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** The Eyrie Spire on each Eyrie (T13), placed from the Eyrie's own chunk like the arena. */
public class EyrieSpireStructure extends Structure {
    public static final MapCodec<EyrieSpireStructure> CODEC = simpleCodec(EyrieSpireStructure::new);

    public EyrieSpireStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!EndOverhaulConfig.spire()) return Optional.empty();
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(ctx.chunkPos().getMiddleBlockX() / (double) e, ctx.chunkPos().getMiddleBlockZ() / (double) e);
        if ((c.centerX() * e >> 4) != ctx.chunkPos().x || (c.centerZ() * e >> 4) != ctx.chunkPos().z) return Optional.empty();
        int[] s = EyrieLayout.spire(c.centerX() * e, c.centerZ() * e, EndOverhaulConfig.spireOffset());
        int ground = ctx.chunkGenerator().getFirstOccupiedHeight(s[0], s[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (ground < 10) return Optional.empty();
        BlockPos origin = new BlockPos(s[0], ground, s[1]);
        int[] halves = new int[c.satellites().size() * 2];
        int i = 0;
        for (Satellite sat : c.satellites()) {
            int[] h = RiftLattice.eyrieHalf(c, sat, e);
            halves[i++] = h[0] - s[0];
            halves[i++] = h[1] - s[1];
        }
        long seed = ctx.seed();
        return Optional.of(new GenerationStub(origin, b -> b.addPiece(new EyrieSpirePiece(origin, seed, halves))));
    }

    @Override
    public StructureType<?> type() {
        return ModDragon.EYRIE_SPIRE.get();
    }
}
