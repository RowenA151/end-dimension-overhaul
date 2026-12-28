package io.github.rowena151.endoverhaul.hoard;

import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** A Hoard Crystal in the hand: a bar shows how many of its charges it holds (a single one: on a stack it would lie over the count). */
public class HoardCrystalItem extends TooltipBlockItem {
    public HoardCrystalItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.getCount() == 1;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, Math.round(13F * HoardCrystalBlock.charges(stack) / HoardCharges.MAX));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xA8F056;
    }
}
