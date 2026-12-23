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
    /** Where the Spire stands when there is no ground at its spot or at the Eyrie centre. */
    private static final int FALLBACK_Y = 60;

    /** Most blocks the yard lies above or below the Spire's own ground. */
    private static final int YARD_STEP = 4;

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
        // The Spire carries the Eyrie's only portal, so it always stands: on the ground at its spot, else level with the
        // Eyrie centre's ground, else at a fixed height (its rock and foundations hang below it).
        int ground = ctx.chunkGenerator().getFirstOccupiedHeight(s[0], s[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (ground < 10) ground = ctx.chunkGenerator().getFirstOccupiedHeight(c.centerX() * e, c.centerZ() * e, Heightmap.Types.WORLD_SURFACE_WG,
                ctx.heightAccessor(), ctx.randomState());
        if (ground < 10) ground = FALLBACK_Y;
        BlockPos origin = new BlockPos(s[0], ground, s[1]);
        int[] halves = new int[c.satellites().size() * 2];
        int i = 0;
        for (Satellite sat : c.satellites()) {
            int[] h = RiftLattice.eyrieHalf(c, sat, e);
            halves[i++] = h[0] - s[0];
            halves[i++] = h[1] - s[1];
        }
        // The landing's floor, as ArrivalRoomStructure finds it (the top block at the centre, less one), so the Spire
        // leaves only the shrines' rooms open and not the whole column over them.
        int land = ctx.chunkGenerator().getFirstOccupiedHeight(c.centerX() * e, c.centerZ() * e, Heightmap.Types.WORLD_SURFACE_WG,
                ctx.heightAccessor(), ctx.randomState()) - 1;
        int landDy = land - origin.getY();
        // Its yard lies on its own ground, which may be a step up or down from the Spire's: its paving is level with it.
        SpireStory.Spot yard = SpireStory.spot(halves);
        int yardDy = 0;
        if (yard != null) {
            int[] ys = new int[5];
            for (int k = 0; k < 5; k++) {
                int u = k == 4 ? 2 : (k & 1) * (SpireStory.DEEP - 1), v = k == 4 ? 3 : (k >> 1) * (SpireStory.LONG - 1);
                ys[k] = ctx.chunkGenerator().getFirstOccupiedHeight(s[0] + yard.side() * (yard.near() + u), s[1] + yard.north() + v, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            }
            java.util.Arrays.sort(ys);
            yardDy = net.minecraft.util.Mth.clamp(ys[2] + 1 - ground, -YARD_STEP, YARD_STEP);
        }
        int dy = yardDy;
        long seed = ctx.seed();
        return Optional.of(new GenerationStub(origin, b -> b.addPiece(new EyrieSpirePiece(origin, seed, halves, landDy, dy))));
    }

    @Override
    public StructureType<?> type() {
        return ModDragon.EYRIE_SPIRE.get();
    }
}
