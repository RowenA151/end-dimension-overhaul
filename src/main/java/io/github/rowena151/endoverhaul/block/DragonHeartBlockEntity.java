package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.registry.ModDomain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Dragon Heart's block entity. It stores nothing: it exists so {@code client.DragonHeartRenderer} can draw the Heart's glow. */
public class DragonHeartBlockEntity extends BlockEntity {
    /** Client only: whether it sat in a cradle when last looked at, when that was, and when it last began to beat (game time). */
    public boolean cradled, beating;
    public long lookedAt = Long.MIN_VALUE, beatAt = Long.MIN_VALUE;

    public DragonHeartBlockEntity(BlockPos pos, BlockState state) {
        super(ModDomain.DRAGON_HEART_BE.get(), pos, state);
    }
}
