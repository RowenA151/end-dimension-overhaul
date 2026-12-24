package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.dragon.DragonSense;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A dragon egg crafted with an Eye of Ender: points at the nearest living dragon, wherever it flies, and tells
 * of it when used (docs/05). Spins outside the End. */
public class DraconicCompassItem extends TooltipItem {
    public DraconicCompassItem(Properties props) {
        super(props);
    }

    /** A held compass whose target moves is not re-equipped (no bob). */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    /** Used, it says how far the dragon is, how old, and whether it rests. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) player.displayClientMessage(DragonSense.tell(sl, player.getX(), player.getZ()), true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        tickWorn(stack, holder);
    }

    /** Once a second, re-aims the needle at the nearest living dragon; also called from a Curios or Accessories charm slot. */
    public static void tickWorn(ItemStack stack, Entity holder) {
        if (holder.level() instanceof ServerLevel sl && sl.getGameTime() % 20 == (holder.getId() & 15))
            DragonSense.point(stack, sl, holder.getX(), holder.getY(), holder.getZ());
    }
}
