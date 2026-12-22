package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Breath Fen's tree (2026-12-22; the fen was flat): a low Pith trunk stooping over a tear pool under one broad crown of
 * pale Stabilised fronds, long Driftvines trailing from its rim almost to the ground. The dragon's breath that pools here
 * steadies the chorus, so a living fen is a place to find stable fruit and sprouts. In a dead fen the crown is withered and
 * nothing hangs from it; after that the live life turns the crown as it does a grove's
 * ({@link io.github.rowena151.endoverhaul.life.LifeRules}). Reaches at most {@link #REACH} blocks sideways from its foot.
 */
public final class FenWillow {
    private FenWillow() {}

    /** The stoop (2), the crown (3) and its limb. */
    public static final int REACH = 5;
    private static final int CROWN = 3;

    /**
     * Grows a willow whose foot is the air block {@code foot}, stooping {@code toward}.
     * False (nothing placed) where there is no solid ground under it or no room over it.
     */
    public static boolean grow(LevelAccessor level, BlockPos foot, RandomSource r, Direction toward, boolean alive) {
        int lo = FenConfig.willowMin(), h = lo + r.nextInt(FenConfig.willowMax() - lo + 1);
        if (!level.getBlockState(foot.below()).isSolid()) return false;
        // Room for the trunk and for the crown over it, so willows don't grow through each other or into a Rookery Stack.
        BlockPos top = foot.above(h - 1).relative(toward, 2);
        for (int dy = 0; dy <= h; dy++) if (!clear(level, foot.above(dy))) return false;
        for (BlockPos p : BlockPos.betweenClosed(top.offset(-CROWN, 0, -CROWN), top.offset(CROWN, 1, CROWN))) if (!clear(level, p)) return false;

        BlockState pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState();
        BlockPos at = foot;
        for (int dy = 0; dy < h; dy++) {
            int out = dy >= h - 1 ? 2 : dy >= h - 3 ? 1 : 0;
            BlockPos next = foot.above(dy).relative(toward, out);
            // The step out lies on wood already there, so the trunk stays joined.
            if (dy > 0 && !next.below().equals(at))
                level.setBlock(next.below(), pith.setValue(RotatedPillarBlock.AXIS, toward.getAxis()), 2);
            level.setBlock(next, pith, 2);
            at = next;
        }
        // One or two roots, on the side away from the stoop.
        for (Direction d : new Direction[] {toward.getOpposite(), r.nextBoolean() ? toward.getClockWise() : toward.getCounterClockWise()}) {
            BlockPos root = foot.relative(d);
            if (clear(level, root) && level.getBlockState(root.below()).isSolid()) level.setBlock(root, pith.setValue(RotatedPillarBlock.AXIS, d.getAxis()), 2);
        }

        BlockState frond = ModChorusWood.CHORUS_FRONDS.get().defaultBlockState().setValue(ChorusFrondsBlock.TYPE, alive ? ChorusType.STABLE : ChorusType.UNSTABLE);
        double phase = r.nextDouble() * 6.28, bloom = FenConfig.willowBloom();
        for (int dx = -CROWN; dx <= CROWN; dx++)
            for (int dz = -CROWN; dz <= CROWN; dz++) {
                double d = Math.hypot(dx, dz), edge = CROWN + 0.2 + 0.35 * Math.sin(3 * Math.atan2(dz, dx) + phase);
                if (d > edge) continue;
                BlockPos q = at.offset(dx, 0, dz);
                put(level, q, frond.setValue(ChorusFrondsBlock.BLOOM, alive && r.nextDouble() < bloom));
                if (d < CROWN - 1.2) put(level, q.above(), frond);
                if (d <= edge - 1.3) continue;
                // The rim droops one, and its vines trail to within a block or three of what is under them.
                BlockPos rim = q;
                if (r.nextInt(3) > 0 && put(level, q.below(), frond)) rim = q.below();
                if (!alive || r.nextDouble() >= FenConfig.willowVines()) continue;
                int drop = 0;
                while (drop < h + 4 && level.isEmptyBlock(rim.below(drop + 1))) drop++;
                Driftvine.hang(level, rim, drop - 1 - r.nextInt(3), r);
            }
        return true;
    }

    private static boolean clear(LevelAccessor level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    private static boolean put(LevelAccessor level, BlockPos p, BlockState s) {
        return level.isEmptyBlock(p) && level.setBlock(p, s, 2);
    }
}
