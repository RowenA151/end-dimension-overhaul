package io.github.rowena151.endoverhaul.brewer;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A brewing ingredient in liquid form, bottled from a cauldron an Ingestor poured into: it brews as the real one does ({@link Cultures}). */
public class BottledCultureItem extends Item {
    public BottledCultureItem(Properties p) {
        super(p);
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemStack real = Cultures.real(stack);
        return real.isEmpty() || real == stack ? super.getName(stack) : Component.translatable("item.endoverhaul.bottled_culture.of", real.getHoverName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.bottled_culture").withStyle(ChatFormatting.GRAY));
    }
}
