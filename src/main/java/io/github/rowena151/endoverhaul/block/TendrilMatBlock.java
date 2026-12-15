package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Tendril Mat (Void Kelp Forest): a root-matted block that softens a landing like a hay bale. */
public class TendrilMatBlock extends TooltipBlock {
    public TendrilMatBlock(Properties p) {
        super(p);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, (float) EndOverhaulConfig.kelpMatFallDamage(), level.damageSources().fall());
    }
}
