package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.anim.ChainPostMotion;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Chain Post's block entity. It stores nothing: it exists so {@code client.ChainPostRenderer} can draw the post's
 * jaws and heart crystal. The fields below are the client's: how they move, and what the post's chain is doing.
 */
public class ChainPostBlockEntity extends BlockEntity {
    /** Client only: where its jaws and crystal are. */
    public final ChainPostMotion motion;
    /** Client only: the time (seconds) the motion last moved on, or NaN before the first frame. */
    public double lastTime = Double.NaN;
    private long shotSeen = Long.MIN_VALUE;
    private boolean hauling;
    /** Client only: where the end of its chain is. */
    public double shotX, shotZ;

    public ChainPostBlockEntity(BlockPos pos, BlockState state) {
        super(ModDomain.CHAIN_POST_BE.get(), pos, state);
        motion = new ChainPostMotion(ChainPostMotion.phaseOf(pos.getX(), pos.getY(), pos.getZ()));
    }

    /** Client only: its chain is out this tick, its end at x, z; {@code holds} once it has caught somebody. */
    public void chainOut(long time, double x, double z, boolean holds) {
        shotSeen = time;
        shotX = x;
        shotZ = z;
        hauling = holds;
    }

    /** Client only: whether its chain is out at {@code time}. */
    public boolean shot(long time) {
        return Math.abs(time - shotSeen) <= 2;
    }

    /** Client only: whether that chain holds somebody. */
    public boolean hauling(long time) {
        return hauling && shot(time);
    }
}
