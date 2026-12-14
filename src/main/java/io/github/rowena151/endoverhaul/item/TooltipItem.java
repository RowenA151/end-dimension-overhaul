package io.github.rowena151.endoverhaul.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Every mod item carries one line saying what it does, and never a GUI. */
public class TooltipItem extends Item {
    public TooltipItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip." + BuiltInRegistries.ITEM.getKey(this).toLanguageKey()).withStyle(ChatFormatting.GRAY));
    }
}
