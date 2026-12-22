package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.registry.ModEndStone;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What a {@link FirstUrnBlock} holds: a decorated pot's contents and loot table, under its own type so vanilla's pot isn't drawn over it. */
public class FirstUrnBlockEntity extends DecoratedPotBlockEntity {
    public FirstUrnBlockEntity(BlockPos pos, BlockState s) {
        super(pos, s);
    }

    @Override
    public BlockEntityType<?> getType() {
        return ModEndStone.FIRST_URN_BLOCK_ENTITY.get();
    }
}
