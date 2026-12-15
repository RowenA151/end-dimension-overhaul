package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.first.SculkRecession;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SculkVeinBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** Sculk veins random-tick so they can recede inside a resummoned domain ({@link SculkRecession}); elsewhere nothing changes. */
@Mixin(SculkVeinBlock.class)
public abstract class SculkVeinRecedeMixin extends MultifaceBlock {
    protected SculkVeinRecedeMixin(Properties p) {
        super(p);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        SculkRecession.randomTick(state, level, pos, random);
    }
}
