package io.github.rowena151.endoverhaul.guide;

import io.github.rowena151.endoverhaul.item.TooltipItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Wayfarer's Guide to the End: use it to read it. The book is read on the client only (the screen and its pages
 * live in {@code client.GuideScreen}); the server does nothing with it.
 */
public class GuideBookItem extends TooltipItem {
    public GuideBookItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Only ever reached on the client, so the client-only screen class is never loaded on a server.
        if (level.isClientSide) io.github.rowena151.endoverhaul.client.GuideScreen.open();
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
