package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A First village (docs/07): a Void Well with its Heart on a Wastes island, never inside or near a domain, a few
 * standing stones and sculk around it. The First themselves arrive when the Heart first ticks.
 */
public class FirstVillageStructure extends Structure {
    public static final MapCodec<FirstVillageStructure> CODEC = simpleCodec(FirstVillageStructure::new);

    public FirstVillageStructure(StructureSettings settings) {
        super(settings);
    }

    /** True if End (x, z) and every point {@code clearance} around it lie outside every domain. Pure lattice maths. */
    public static boolean inWastes(ClusterLattice l, int x, int z, int clearance) {
        double e = l.settings().endScale();
        for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            double px = (x + d[0] * clearance * (d[0] != 0 && d[1] != 0 ? 0.7071 : 1)) / e, pz = (z + d[1] * clearance * (d[0] != 0 && d[1] != 0 ? 0.7071 : 1)) / e;
            if (l.nearestCluster(px, pz).inDomain(px, pz)) return false;
        }
        return true;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        if (!inWastes(l, x, z, EndOverhaulConfig.villageClearance())) return Optional.empty();
        if (!EndLattice.gates(ctx.seed()).near(x, z, 96).isEmpty()) return Optional.empty();
        // Dry land above the void-tear ocean: solid ground with nothing liquid over it, everywhere under the camp.
        int floor = Math.max(ctx.heightAccessor().getMinBuildHeight() + 2, ctx.chunkGenerator().getSeaLevel() + 1);
        int y = ground(ctx, x, z);
        if (y <= floor) return Optional.empty();
        for (int[] d : new int[][] {{-4, -4}, {-4, 4}, {4, -4}, {4, 4}, {0, 6}, {6, 0}, {0, -6}, {-6, 0}}) {
            int h = ground(ctx, x + d[0], z + d[1]);
            if (h <= floor || Math.abs(h - y) > 3) return Optional.empty();
        }
        BlockPos center = new BlockPos(x, y, z); // the well's surface is level with the ground
        long seed = ctx.seed();
        return Optional.of(new GenerationStub(center, b -> b.addPiece(new FirstVillagePiece(center, seed))));
    }

    /** Solid ground height, or the minimum build height where the column ends in the void-tear ocean. Public for the Relay. */
    public static int ground(GenerationContext ctx, int x, int z) {
        int solid = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
        int surface = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        return solid == surface ? solid : ctx.heightAccessor().getMinBuildHeight();
    }

    @Override
    public StructureType<?> type() {
        return ModFirst.VILLAGE_STRUCTURE.get();
    }
}
