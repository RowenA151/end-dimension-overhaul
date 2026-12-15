package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tendril Pods (Void Kelp Forest): food (like glow berries), Drifter lure and bait, and placeable as a podded Void
 * Tendril. It doesn't take over the tendril's own item: breaking a tendril with shears still gives a Void Tendril.
 */
public class TendrilPodsItem extends BlockItem {
    public TendrilPodsItem(Block tendril, Properties props) {
        super(tendril, props);
    }

    @Nullable
    @Override
    protected BlockState getPlacementState(BlockPlaceContext ctx) {
        BlockState s = super.getPlacementState(ctx);
        return s == null ? null : s.setValue(VoidTendrilBlock.PODS, true);
    }

    @Override
    public String getDescriptionId() {
        return getOrCreateDescriptionId(); // the item's own name, not the tendril's
    }

    @Override
    public void registerBlocks(Map<Block, Item> map, Item item) {
        // The Void Tendril's item stays the block's item.
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.tendril_pods").withStyle(ChatFormatting.GRAY));
    }
}
