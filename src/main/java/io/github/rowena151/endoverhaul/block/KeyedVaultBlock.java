package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A vanilla vault (a key, once per player, the vault's own block entity and renderer) with the End's own look, so the
 * Eyrie Vault (Dragon Scale) and the Threshold Ruin's vault (Trial Key) no longer pass for a Trial Chambers vault or for
 * each other (Rowen, 2026-12-16: "three that look alike"). Its block entity is vanilla's: the block is added to
 * {@code BlockEntityType.VAULT}'s valid blocks at startup. Each kind knows its key and loot, so one placed by hand or
 * by any structure opens the way its tooltip says.
 */
public class KeyedVaultBlock extends VaultBlock {
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final MapCodec<VaultBlock> CODEC = (MapCodec) RecordCodecBuilder.<KeyedVaultBlock>mapCodec(i -> i.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("key").forGetter(b -> b.key.get()),
            ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("loot").forGetter(b -> b.loot),
            propertiesCodec()).apply(i, (key, loot, props) -> new KeyedVaultBlock(props, () -> key, loot)));

    private final Supplier<? extends Item> key;
    private final ResourceKey<LootTable> loot;

    public KeyedVaultBlock(Properties properties, Supplier<? extends Item> key, ResourceKey<LootTable> loot) {
        super(properties);
        this.key = key;
        this.loot = loot;
    }

    /** Vanilla's vault distances and no display table, with this vault's own key and loot. */
    public VaultConfig config() {
        return new VaultConfig(loot, 4.0, 4.5, new ItemStack(key.get()), Optional.empty());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        VaultBlockEntity vault = new VaultBlockEntity(pos, state);
        vault.setConfig(config()); // a saved vault's own config replaces this when it loads
        return vault;
    }

    @Override
    public MapCodec<VaultBlock> codec() {
        return CODEC;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul." + BuiltInRegistries.BLOCK.getKey(this).getPath()).withStyle(ChatFormatting.GRAY));
    }

    /** Opening the Eyrie Spire's vault earns "The Spire's Hoard" (T22a). */
    @Override
    public net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        boolean wasActive = state.getValue(STATE) == net.minecraft.world.level.block.entity.vault.VaultState.ACTIVE;
        net.minecraft.world.ItemInteractionResult r = super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (wasActive && player instanceof net.minecraft.server.level.ServerPlayer sp
                && level.getBlockState(pos).getValue(STATE) == net.minecraft.world.level.block.entity.vault.VaultState.UNLOCKING
                && BuiltInRegistries.BLOCK.getKey(this).getPath().equals("eyrie_vault"))
            io.github.rowena151.endoverhaul.ModAdvancements.moment(sp, io.github.rowena151.endoverhaul.advancement.Moment.THE_SPIRES_HOARD);
        return r;
    }
}
