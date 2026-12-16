package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.VaultBlock;

/**
 * A vanilla vault (a key, once per player, the vault's own block entity and renderer) with the End's own look, so the
 * Eyrie Vault (Dragon Scale) and the Threshold Ruin's vault (Trial Key) no longer pass for a Trial Chambers vault or for
 * each other (Rowen, 2026-12-16: "three that look alike"). Its block entity is vanilla's: the block is added to
 * {@code BlockEntityType.VAULT}'s valid blocks at startup.
 */
public class KeyedVaultBlock extends VaultBlock {
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final MapCodec<VaultBlock> CODEC = (MapCodec) simpleCodec(KeyedVaultBlock::new);

    public KeyedVaultBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<VaultBlock> codec() {
        return CODEC;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul." + BuiltInRegistries.BLOCK.getKey(this).getPath()).withStyle(ChatFormatting.GRAY));
    }
}
