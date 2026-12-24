package io.github.rowena151.endoverhaul.structure;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The far ends of a satellite's extra Rift Gates ({@link RiftExtras}): in a chunk that holds a planned far half, a
 * shrine ({@link RiftWaystonePiece}) on the island's top, or a crypt ({@link RiftCryptPiece}) cut into it where the
 * island is thick enough (else a shrine after all). Where generation finds no ground after all (terrain that changed
 * under the plan) the shrine hangs over the void, so the gate is always there.
 *
 * <p>Thread safe: reads only the immutable lattice, the cached plans and the generator's noise columns.
 */
public class RiftOutpostStructure extends Structure {
    public static final MapCodec<RiftOutpostStructure> CODEC = simpleCodec(RiftOutpostStructure::new);
    public static final net.minecraft.resources.ResourceKey<Structure> KEY = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
            io.github.rowena151.endoverhaul.EndOverhaul.id("rift_outpost"));
    /** Crypt footprint samples (piece-local x, z): chamber, side rooms, ossuary, stair. */
    private static final int[][] SAMPLES = {{0, 0}, {-11, 0}, {11, 0}, {0, 11}, {-4, -4}, {4, 4}, {0, -10}};

    public RiftOutpostStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ClusterLattice l = EndLattice.forSeed(ctx.seed());
        List<RiftExtras.Extra> here = RiftExtraGates.farIn(l, ctx.chunkPos().x, ctx.chunkPos().z);
        if (here.isEmpty()) return Optional.empty();
        long seed = ctx.seed();
        RiftExtras.Extra first = here.get(0);
        return Optional.of(new GenerationStub(new BlockPos(first.farX(), 64, first.farZ()), b -> {
            for (RiftExtras.Extra x : here) {
                if (x.kind() == RiftExtras.Kind.DUNGEON) {
                    DungeonIslandPlan.atGate(ctx, x, seed).forEach(b::addPiece);
                    continue;
                }
                int y = ctx.chunkGenerator().getFirstOccupiedHeight(x.farX(), x.farZ(), Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                boolean ground = y > groundFloor(ctx);
                if (x.kind() == RiftExtras.Kind.CRYPT && ground) {
                    int[] crypt = cryptSite(ctx, x.farX(), x.farZ());
                    if (crypt != null) {
                        b.addPiece(new RiftCryptPiece(new BlockPos(x.farX(), crypt[0], x.farZ()), seed, x, crypt[1]));
                        continue;
                    }
                }
                b.addPiece(new RiftWaystonePiece(new BlockPos(x.farX(), ground ? y - 1 : io.github.rowena151.endoverhaul.config.EndOverhaulConfig.riftExtraHangY(), x.farZ()), seed, x, true, !ground));
            }
        }));
    }

    /**
     * The highest y that is not ground for a far half: the void's floor, and the deep layer's slabs under it (deep_shelf,
     * up to its biomeTop): a far half over the void hangs at {@code riftExtras.hangY}, it is not set 90 blocks down on a
     * slab (Dec 21: gates and dungeon islands stood at y -22, their stone reaching down through the tears' surface).
     */
    static int groundFloor(GenerationContext ctx) {
        return groundFloor(ctx.heightAccessor());
    }

    static int groundFloor(net.minecraft.world.level.LevelHeightAccessor heights) {
        return Math.max(heights.getMinBuildHeight() + 10, io.github.rowena151.endoverhaul.config.UnderConfig.biomeTop());
    }

    /** The crypt's floor y and the stair's climb (island top over the floor), or null where the island is too thin. */
    private static int[] cryptSite(GenerationContext ctx, int x, int z) {
        var gen = ctx.chunkGenerator();
        int min = ctx.heightAccessor().getMinBuildHeight(), max = Math.min(ctx.heightAccessor().getMaxBuildHeight(), io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling() + 1); // the ground, never the sky (docs/22)
        NoiseColumn[] cols = new NoiseColumn[SAMPLES.length];
        int minTop = Integer.MAX_VALUE, stairTop = 0;
        for (int i = 0; i < SAMPLES.length; i++) {
            cols[i] = gen.getBaseColumn(x + SAMPLES[i][0], z + SAMPLES[i][1], ctx.heightAccessor(), ctx.randomState());
            int top = Integer.MIN_VALUE;
            for (int y = max - 1; y > min; y--) {
                var s = cols[i].getBlock(y);
                if (!s.getFluidState().isEmpty()) return null;
                if (!s.isAir()) {
                    top = y;
                    break;
                }
            }
            if (top == Integer.MIN_VALUE) return null;
            minTop = Math.min(minTop, top);
            if (i == SAMPLES.length - 1) stairTop = top;
        }
        int floor = minTop - RiftCryptPiece.CEILING - io.github.rowena151.endoverhaul.config.EndOverhaulConfig.riftExtraCryptCover();
        if (floor < min + 8) return null;
        for (NoiseColumn c : cols)
            for (int y : new int[] {floor - 2, floor - 1, floor + 3}) {
                var s = c.getBlock(y);
                if (s.isAir() || !s.getFluidState().isEmpty()) return null;
            }
        return new int[] {floor, Math.max(RiftCryptPiece.CEILING + 1, stairTop - floor)};
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.RIFT_OUTPOST.get();
    }
}
