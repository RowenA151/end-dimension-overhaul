package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Chain Post: the dragon's anchor. A player fall-flying under the breath cloud within reach of one is dragged to the
 * ground (see {@code domain.Grounding}). Posts are breakable; clear an area of them and it is free to fly in. They
 * only work inside an active domain.
 *
 * <p>The block model is the anchor alone; its four jaws and the heart crystal in them are drawn by
 * {@code client.ChainPostRenderer} through a stateless block entity, so they can move. Here: drifting motes and, now and then, a
 * quiet chain clink (config {@code domain.postMotes}, {@code domain.postClink}).
 */
public class ChainPostBlock extends Block implements EntityBlock {
    public static final MapCodec<ChainPostBlock> CODEC = simpleCodec(ChainPostBlock::new);
    /** What one bumps into, and what one aims at: the anchor with the jaws shut on it. */
    private static final VoxelShape SOLID = Block.box(1, 0, 1, 15, 12.5, 15);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 9, 15), Block.box(2, 9, 2, 14, 17, 14));

    public ChainPostBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChainPostBlockEntity(pos, state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (EndOverhaulConfig.postMotes()) {
            // A mote slips out between the jaws, or off the crystal through their top, and drifts up.
            boolean top = r.nextBoolean();
            double turn = r.nextDouble() * Math.PI * 2, out = top ? 0.08 : 0.42;
            double x = pos.getX() + 0.5 + Math.cos(turn) * out;
            double z = pos.getZ() + 0.5 + Math.sin(turn) * out;
            double y = pos.getY() + (top ? 1.35 : 0.75 + r.nextDouble() * 0.4);
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), x, y, z, 0, 0.02 + r.nextDouble() * 0.02, 0);
        }
        double clink = EndOverhaulConfig.postClink();
        if (clink > 0 && r.nextFloat() < clink)
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, ModSounds.CHAIN_RATTLE.get(), SoundSource.BLOCKS,
                    0.35F, 0.55F + r.nextFloat() * 0.25F, false);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SOLID;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.Item.TooltipContext ctx,
            java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.chain_post").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
