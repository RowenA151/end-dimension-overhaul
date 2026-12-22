package io.github.rowena151.endoverhaul.under;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The living Heartvein joined to a cradled Dragon Heart, sorted by how far along the wood it lies from the cradle: the
 * way a beat runs out through trunk, limbs and roots ({@code client/HeartPulse} draws it). Only blocks with an open side
 * are kept, since nothing is seen of the rest.
 */
public final class HeartVessels {
    private HeartVessels() {}

    /** The open-sided living veins at each step from the plate under {@code heart} (index = steps), out to {@code reach} blocks, {@code most} at most. */
    public static List<long[]> steps(BlockGetter level, BlockPos heart, int reach, int most) {
        List<long[]> out = new ArrayList<>();
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(), at = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (alive(level.getBlockState(m.setWithOffset(heart, dx, -1, dz))) && seen.add(m.asLong())) queue.enqueue(m.asLong());
        while (!queue.isEmpty() && seen.size() < most) {
            List<Long> open = new ArrayList<>();
            for (int left = queue.size(); left > 0; left--) {
                at.set(queue.dequeueLong());
                boolean bare = false;
                for (Direction d : Direction.values()) {
                    BlockState b = level.getBlockState(m.setWithOffset(at, d));
                    if (b.isAir()) bare = true;
                    else if (alive(b) && m.distSqr(heart) <= (double) reach * reach && seen.add(m.asLong())) queue.enqueue(m.asLong());
                }
                if (bare) open.add(at.asLong());
            }
            out.add(open.stream().mapToLong(Long::longValue).toArray());
        }
        return out;
    }

    private static boolean alive(BlockState b) {
        return b.getBlock() instanceof HeartveinBlock && !b.getValue(HeartveinBlock.SPENT);
    }
}
