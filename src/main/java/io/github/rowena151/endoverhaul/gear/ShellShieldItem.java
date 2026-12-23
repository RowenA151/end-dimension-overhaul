package io.github.rowena151.endoverhaul.gear;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;

/** A shield faced with two Shulker Shells: it sends a shot met just in time back ({@link Rebound}), as a shut shulker does. */
public class ShellShieldItem extends ShieldItem {
    public ShellShieldItem(Properties props) {
        super(props);
    }

    @Override // a bannered shield keeps its banner, but not a name for every dye
    public String getDescriptionId(ItemStack stack) {
        return getDescriptionId();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
        return with.is(Items.SHULKER_SHELL);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.shell_shield").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, ctx, lines, flag);
    }
}
