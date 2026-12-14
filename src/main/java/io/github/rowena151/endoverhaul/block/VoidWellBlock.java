package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.first.FirstWell;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The surface of a Void Well (docs/07): dark, half deep, and the place offerings go. An item that settles in it is
 * answered by the First (first.FirstWell); what they don't take floats back up.
 */
public class VoidWellBlock extends TooltipBlock {
    public static final MapCodec<VoidWellBlock> CODEC = simpleCodec(VoidWellBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public VoidWellBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel sl && entity instanceof ItemEntity item && item.isAlive()) FirstWell.offer(sl, pos, item);
    }
}
