package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** The dragon's arena on each Eyrie: the perch and its ring of crystal pillars. Placed from the Eyrie's own chunk. */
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
        // The perch stands up high on its hill (Rowen: "the dragons roost should maybe be up high on some sort of generated hill").
        int rise = EndOverhaulConfig.perchRise();
        int y = ground + rise;
        List<DragonArena.Pillar> pillars = DragonArena.pillars(ctx.seed(), c.cell(), EndOverhaulConfig.pillarCount(), EndOverhaulConfig.pillarRing(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pillarGapDegrees());
        int[] bases = new int[pillars.size()];
        for (int i = 0; i < bases.length; i++) {
            int g = height(ctx, perch[0] + pillars.get(i).dx(), perch[1] + pillars.get(i).dz());
            bases[i] = g < 10 ? -30 - rise : Math.max(-30 - rise, g - y - 4);
        }
        BlockPos origin = new BlockPos(perch[0], y - 1, perch[1]);
        long seed = ctx.seed();
        return Optional.of(new GenerationStub(origin, b -> b.addPiece(new EyrieArenaPiece(origin, seed, c.cell(), bases, rise))));
    }

    private static int height(GenerationContext ctx, int x, int z) {
        return ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModDragon.EYRIE_ARENA.get();
    }
}
