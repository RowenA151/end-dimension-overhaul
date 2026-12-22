package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * What is left of the First's road along their causeways (Dec 21, rebuilt Dec 22): once one bridge ran from well to well;
 * now each stepping stone carries a paved span of it, worn through in places and snapped off a little way out over the
 * void at either end, all of them pointing on along the chain, so it reads as a way from far above. Every
 * {@code margin.causewayWaymarkEvery}-th has a milestone beside it with an End Rod on its top. The stones come from
 * {@link CausewayStones} (seed maths); a span is laid from the chunk its stone's middle is in and reaches at most
 * {@link #REACH} blocks from there along the road, so every read and write stays within a chunk of it (C2ME safe).
 */
public class CausewayWaymarkFeature extends Feature<NoneFeatureConfiguration> {
    /** Farthest a span reaches from its stone's middle: with its width it stays inside the next chunk. */
    static final int REACH = 14;
    /** The road's half width, and where its purpur kerb begins: the kerb is what shows the way on End Stone from afar. */
    private static final double HALF = 2.5, KERB = 1.5;
    /** Half the least gap left between two spans, in blocks. */
    private static final double GAP = 2;

    public CausewayWaymarkFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        var cw = CausewayStones.of(EndLattice.forSeed(level.getSeed()));
        if (cw == null) return false;
        int x0 = ctx.origin().getX() >> 4 << 4, z0 = ctx.origin().getZ() >> 4 << 4;
        boolean any = false;
        for (var s : cw.spans(x0, z0, x0 + 15, z0 + 15, MarginConfig.causewayWaymarkEvery())) {
            int x = (int) Math.floor(s.stone().x()), z = (int) Math.floor(s.stone().z());
            int y = top(level, x, z);
            if (y == Integer.MIN_VALUE || EyrieGen.onWildNest(level.getSeed(), x, z, REACH)) continue;
            Roll roll = new Roll(level.getSeed() ^ BlockPos.asLong(x, s.k(), z));
            if (s.milestone() || roll.of(1, 0) < MarginConfig.causewayRoadShare()) any |= road(level, s, x, y, z, roll);
            if (s.milestone()) any |= milestone(level, s, x, z, roll);
        }
        return any;
    }

    /** The y of the End Stone ground at (x, z), or MIN_VALUE where there is none under open air. */
    private static int top(WorldGenLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        if (y <= level.getMinBuildHeight() + 1) return Integer.MIN_VALUE;
        BlockPos p = new BlockPos(x, y, z);
        BlockState ground = level.getBlockState(p);
        return (ground.is(Blocks.END_STONE) || ground.is(io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE.get())) && level.getBlockState(p.above()).isAir() ? y : Integer.MIN_VALUE;
    }

    /** The paved span over one stone, level with its middle, and its two snapped ends out over the void. */
    private static boolean road(WorldGenLevel level, WellCauseways.Span s, int cx, int cy, int cz, Roll roll) {
        boolean any = false;
        for (int way = -1; way <= 1; way += 2) {
            int over = (int) Math.round((0.5 + 0.5 * roll.of(2, way)) * MarginConfig.causewayRoadOverhang()), out = 0;
            // its own half of the way to the next stone and no more, so two spans never meet, whichever chunk comes first
            int cap = (int) Math.max(0, Math.min(REACH - 2, (way < 0 ? s.back() : s.ahead()) / 2 - GAP));
            // where the ground stops along the middle of the road, this way
            for (int t = 0; t <= cap; t++) {
                int x = cx + (int) Math.round(s.ux() * t * way), z = cz + (int) Math.round(s.uz() * t * way);
                if (Math.abs(top(level, x, z) - (long) cy) <= 2) out = t;
            }
            int end = Math.min(cap, out + over);
            for (int dx = -REACH; dx <= REACH; dx++)
                for (int dz = -REACH; dz <= REACH; dz++) {
                    double along = (dx * s.ux() + dz * s.uz()) * way, side = Math.abs(-dx * s.uz() + dz * s.ux());
                    if (along < (way < 0 ? 0.01 : 0) || side > HALF) continue;
                    // the snapped end: ragged, each column of paving breaking off where it will
                    if (along > end - roll.of(3 + dx * 31, dz) * 2) continue;
                    int x = cx + dx, z = cz + dz;
                    int y = top(level, x, z);
                    boolean kerb = side > KERB;
                    BlockState brick = kerb ? Blocks.PURPUR_BLOCK.defaultBlockState() : roll.of(5 + dx * 37, dz) < 0.25 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
                    if (y != Integer.MIN_VALUE && Math.abs(y - cy) <= 1) {
                        // on the stone: laid flush with the ground, worn through to it in patches
                        if (along > 2 && roll.patch(dx, dz) > 0.72) continue;
                        any |= set(level, x, y, z, brick);
                    } else if (along > out - 2 && open(level, x, cy, z)) {
                        // past the stone's edge: a deck on the level of its middle, thick by the stone and thin at the tip
                        boolean thin = along > out + 2;
                        any |= set(level, x, cy, z, thin ? (kerb ? Blocks.PURPUR_SLAB : Blocks.END_STONE_BRICK_SLAB).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP) : brick);
                        if (!thin && side < KERB && open(level, x, cy - 1, z)) set(level, x, cy - 1, z, Blocks.END_STONE_BRICKS.defaultBlockState());
                    }
                }
            // a kerb stone or two still standing by the road
            for (int n = 0; n < 2; n++) {
                double t = Math.min(cap, 2 + roll.of(7 + n, way) * Math.max(1, out - 3)), w = n == 0 ? 3.4 : -3.4;
                int x = cx + (int) Math.round(s.ux() * t * way - s.uz() * w), z = cz + (int) Math.round(s.uz() * t * way + s.ux() * w);
                int y = top(level, x, z);
                if (y != Integer.MIN_VALUE && Math.abs(y - cy) <= 1 && roll.of(9 + n, way) < 0.7)
                    any |= set(level, x, y + 1, z, n == 0 ? Blocks.END_STONE_BRICK_WALL.defaultBlockState() : Blocks.END_STONE_BRICK_SLAB.defaultBlockState());
            }
        }
        return any;
    }

    /** A milestone beside the road: a carved block on a stepped foot, a purpur shaft and an End Rod on its top. */
    private static boolean milestone(WorldGenLevel level, WellCauseways.Span s, int cx, int cz, Roll roll) {
        for (int side : roll.of(11, 0) < 0.5 ? new int[] {-1, 1} : new int[] {1, -1})
            for (double off = 4; off <= 5; off++) {
                int x = cx + (int) Math.round(-s.uz() * off * side), z = cz + (int) Math.round(s.ux() * off * side), y = top(level, x, z);
                if (y == Integer.MIN_VALUE) continue;
                set(level, x, y, z, Blocks.END_STONE_BRICKS.defaultBlockState());
                set(level, x, y + 1, z, Blocks.END_STONE_BRICKS.defaultBlockState());
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int fx = x + d.getStepX(), fz = z + d.getStepZ();
                    if (top(level, fx, fz) == y)
                        set(level, fx, y + 1, fz, Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, d.getOpposite()));
                }
                for (int k = 2; k <= 4; k++) set(level, x, y + k, z, Blocks.PURPUR_PILLAR.defaultBlockState());
                set(level, x, y + 5, z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
                set(level, x, y + 6, z, Blocks.END_ROD.defaultBlockState());
                return true;
            }
        return false;
    }

    private static boolean open(WorldGenLevel level, int x, int y, int z) {
        return level.getBlockState(new BlockPos(x, y, z)).isAir();
    }

    private static boolean set(WorldGenLevel level, int x, int y, int z, BlockState s) {
        return level.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS);
    }

    /** Seeded numbers of one span, the same whatever order its blocks are laid in. */
    private record Roll(long seed) {
        /** A number in [0, 1) for (a, b). */
        double of(int a, int b) {
            long h = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL);
            h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
            h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
            return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
        }

        /** The wear at (x, z): patches about three blocks across, not single blocks. */
        double patch(int x, int z) {
            return of(100 + Math.floorDiv(x, 3), Math.floorDiv(z, 3));
        }
    }
}
