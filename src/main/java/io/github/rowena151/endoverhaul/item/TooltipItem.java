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
        String key = "tooltip." + BuiltInRegistries.ITEM.getKey(this).toLanguageKey();
        // A Trial Key handed back by a vault is bound to its island: it lights that link and opens no vault.
        if (stack.has(io.github.rowena151.endoverhaul.registry.ModRift.KEY_SATELLITE.get())) key += ".bound";
        lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
