package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** An Ender Relay shrine on End land, in domains and on Wastes islands alike, clear of the Eyries. */
public class EnderRelayStructure extends Structure {
    public static final MapCodec<EnderRelayStructure> CODEC = simpleCodec(EnderRelayStructure::new);

    public EnderRelayStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster((double) x / e, (double) z / e);
        if (c.distance((double) x / e, (double) z / e) * e < EndOverhaulConfig.relayEyrieClearance()) return Optional.empty();
        if (!EndLattice.gates(ctx.seed()).near(x, z, 96).isEmpty()) return Optional.empty(); // keep clear of Lattice Gates
        if (FirstVillageStructure.villageMayStartNear(ctx, ctx.chunkPos(), 2)) return Optional.empty(); // and off a village's role sites
        int floor = ctx.heightAccessor().getMinBuildHeight() + 2;
        int y = height(ctx, x, z);
        if (y <= floor) return Optional.empty(); // the void
        for (int[] d : new int[][] {{-3, -3}, {-3, 3}, {3, -3}, {3, 3}, {-4, 0}, {4, 0}, {0, -4}, {0, 4}}) { // whole ground under the shrine, roughly level
            int h = height(ctx, x + d[0], z + d[1]);
            if (h <= floor || Math.abs(h - y) > 2) return Optional.empty();
        }
        BlockPos center = new BlockPos(x, y + 1, z); // the dais replaces the top block; the Relay stands on the surface
        long seed = ctx.seed();
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new EnderRelayPiece(center, seed))));
    }

    private static int height(GenerationContext ctx, int x, int z) {
        return FirstVillageStructure.ground(ctx, x, z); // dry ground only: the void-tear ocean counts as void
    }

    @Override
    public StructureType<?> type() {
        return ModRelay.RELAY_STRUCTURE.get();
    }
}
