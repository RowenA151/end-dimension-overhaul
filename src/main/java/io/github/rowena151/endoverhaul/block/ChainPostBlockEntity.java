package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.registry.ModDomain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Chain Post's block entity. It stores nothing: it exists so {@code client.ChainPostRenderer} can draw the post's
 * swaying chains and heart crystal. The fields below are the client's smoothing state for how stirred the post is.
 */
public class ChainPostBlockEntity extends BlockEntity {
    /** Client only: smoothed 0..1 closeness of the local player, and how hard the chains reach for a flier. */
    public float stir, strain;
    /** Client only: the time (seconds) the smoothing last ran, or NaN before the first frame. */
    public float lastTime = Float.NaN;

    public ChainPostBlockEntity(BlockPos pos, BlockState state) {
        super(ModDomain.CHAIN_POST_BE.get(), pos, state);
    }
}
