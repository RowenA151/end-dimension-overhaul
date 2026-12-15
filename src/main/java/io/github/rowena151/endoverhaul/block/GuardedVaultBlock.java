package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Guarded Vault (Rowen chose it to replace the Shulker Shell lock): a Domain City vault chained shut while the city's
 * shulkers around it live. Clear them and the chains fall; then it opens by hand, once for each player, and ejects its
 * loot. No key, no screen. When the city decays it becomes a Cracked Vault.
 */
public class GuardedVaultBlock extends CrackedVaultBlock {
    public static final MapCodec<GuardedVaultBlock> CODEC = simpleCodec(GuardedVaultBlock::new);
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");

    public GuardedVaultBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SEALED, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(SEALED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GuardedVaultBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || !state.getValue(SEALED) ? null : createTickerHelper(type, entityType(), GuardedVaultBlockEntity::serverTick);
    }

    /** The block entity type this vault ticks. */
    protected BlockEntityType<? extends GuardedVaultBlockEntity> entityType() {
        return ModEnchanting.GUARDED_VAULT_ENTITY.get();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && !(sp instanceof net.neoforged.neoforge.common.util.FakePlayer)
                && level.getBlockEntity(pos) instanceof GuardedVaultBlockEntity v) {
            if (v.check(sl)) {
                int n = v.guardCount(sl);
                sl.playSound(null, pos, SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 1.0F, 0.7F);
                sp.displayClientMessage(n > 1 ? Component.translatable("message.endoverhaul.guarded_vault.sealed", n)
                        : Component.translatable("message.endoverhaul.guarded_vault.sealed_one"), true);
            } else v.open(sl, sp, state.getValue(FACING));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul." + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath()).withStyle(ChatFormatting.GRAY));
    }
}
