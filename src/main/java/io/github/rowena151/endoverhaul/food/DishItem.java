package io.github.rowena151.endoverhaul.food;

import io.github.rowena151.endoverhaul.item.TooltipItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * An End dish. Its one tooltip line names what it gives; a dish that carries a Farmer's Delight effect reads
 * {@code tooltip.endoverhaul.<id>.fd} when that mod is installed, so the line never promises an effect that isn't there.
 */
public class DishItem extends TooltipItem {
    private final boolean fdLine;

    public DishItem(Properties props, boolean fdLine) {
        super(props);
        this.fdLine = fdLine;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        String key = "tooltip." + BuiltInRegistries.ITEM.getKey(this).toLanguageKey();
        if (fdLine && FarmersDelight.loaded()) key += ".fd";
        lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
