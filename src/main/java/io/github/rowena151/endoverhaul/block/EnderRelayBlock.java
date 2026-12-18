package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** The Ender Relay: a generated drop point, no screen. Use is handled in {@code relay.EnderRelays}. */
public class EnderRelayBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<EnderRelayBlock> CODEC = simpleCodec(EnderRelayBlock::new);

    public EnderRelayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul." + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath()).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 2; i++) {
            int dx = random.nextInt(2) * 2 - 1, dz = random.nextInt(2) * 2 - 1;
            level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5 + 0.25 * dx, pos.getY() + random.nextDouble(), pos.getZ() + 0.5 + 0.25 * dz,
                    random.nextDouble() * dx, (random.nextDouble() - 0.5) * 0.125, random.nextDouble() * dz);
        }
    }
}
