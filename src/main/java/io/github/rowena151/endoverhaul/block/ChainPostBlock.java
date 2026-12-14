package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Chain Post: the dragon's anchor. A player fall-flying under the breath cloud within reach of one is dragged to the
 * ground (see {@code domain.Grounding}). Posts are breakable; clear an area of them and it is free to fly in. They
 * only work inside an active domain.
 */
public class ChainPostBlock extends Block {
    public static final MapCodec<ChainPostBlock> CODEC = simpleCodec(ChainPostBlock::new);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public ChainPostBlock(Properties props) {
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
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.Item.TooltipContext ctx,
            java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.chain_post").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
