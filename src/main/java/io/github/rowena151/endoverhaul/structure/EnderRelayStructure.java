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

/** An Ender Relay shrine on End land, in domains and on Wastes islands alike, clear of the Eyries and the satellites' arrival rooms. */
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
        if (io.github.rowena151.endoverhaul.worldgen.EyrieGen.onWildNest(ctx.seed(), x, z, 34)) return Optional.empty(); // a Ragwing nests there, and comes down hard before its nest
        // Off a satellite's arrival room, its arrival court and its waystones (the shrine would stamp over the Wayfinder stone).
        var sat = l.nearestSatellite((double) x / e, (double) z / e);
        if (Math.hypot(sat.x() * (double) e - x, sat.z() * (double) e - z) < EndOverhaulConfig.relaySatelliteClearance()) return Optional.empty();
        if (FirstWellStructure.wellMayStartNear(ctx, ctx.chunkPos(), 2)) return Optional.empty(); // and off a village's role sites
        int floor = ctx.heightAccessor().getMinBuildHeight() + 2;
        int y = height(ctx, x, z);
        if (y <= floor) return Optional.empty(); // the void
        for (int[] d : new int[][] {{-3, -3}, {-3, 3}, {3, -3}, {3, 3}, {-4, 0}, {4, 0}, {0, -4}, {0, 4}}) { // whole ground under the shrine, roughly level
            int h = height(ctx, x + d[0], z + d[1]);
            if (h <= floor || Math.abs(h - y) > 2) return Optional.empty();
        }
        for (int[] d : new int[][] {{-6, 0}, {6, 0}, {0, -6}, {0, 6}}) { // and land under the paving's edge
            int h = height(ctx, x + d[0], z + d[1]);
            if (h <= floor || Math.abs(h - y) > 4) return Optional.empty();
        }
        BlockPos center = new BlockPos(x, y + 1, z); // the dais replaces the top block; the Relay stands on the surface
        long seed = ctx.seed();
        EnderRelayPiece shrine = new EnderRelayPiece(center, seed).bedded((gx, gz) -> height(ctx, gx, gz) + 1, floor);
        if (io.github.rowena151.endoverhaul.city.CityGround.meets(ctx, shrine.getBoundingBox())) return Optional.empty(); // a city's towers reach here
        return Optional.of(new GenerationStub(center, b -> b.addPiece(shrine)));
    }

    private static int height(GenerationContext ctx, int x, int z) {
        return FirstWellStructure.ground(ctx, x, z); // dry ground only: the void-tear ocean counts as void
    }

    @Override
    public StructureType<?> type() {
        return ModRelay.RELAY_STRUCTURE.get();
    }
}
