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

/**
 * The Ender Relay: a drop point, no screen. Use is handled in {@code relay.EnderRelays}. A generated Relay cannot be
 * mined (a shared drop point cannot be torn out); one a player placed ({@link #PLACED}, crafted from Architectural
 * Fragments) mines with a pickaxe and drops itself.
 */
public class EnderRelayBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<EnderRelayBlock> CODEC = simpleCodec(EnderRelayBlock::new);
    /** Placed by a player (false for every generated Relay). */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty PLACED =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("placed");

    public EnderRelayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(PLACED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PLACED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(PLACED, true);
    }

    /** A generated Relay is unbreakable in survival; a placed one mines like any block of its hardness. */
    @Override
    protected float getDestroyProgress(BlockState state, net.minecraft.world.entity.player.Player player, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return state.getValue(PLACED) ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.ender_relay").withStyle(ChatFormatting.GRAY));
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
