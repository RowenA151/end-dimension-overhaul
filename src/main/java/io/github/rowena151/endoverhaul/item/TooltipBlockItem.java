package io.github.rowena151.endoverhaul.item;

import java.util.List;
import java.util.function.IntSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * A block item with the mod's one-line tooltip ({@code tooltip.endoverhaul.<id>}), for blocks whose class is vanilla's
 * (stairs, doors, fences...). An optional furnace burn time comes from config, so it stays a config value.
 */
public class TooltipBlockItem extends BlockItem {
    private final @Nullable IntSupplier burnTicks;

    public TooltipBlockItem(Block block, Properties props) {
        this(block, props, null);
    }

    public TooltipBlockItem(Block block, Properties props, @Nullable IntSupplier burnTicks) {
        super(block, props);
        this.burnTicks = burnTicks;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(line(this));
    }

    @Override
    public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> type) {
        return burnTicks != null ? burnTicks.getAsInt() : super.getBurnTime(stack, type);
    }

    /** The grey tooltip line of a mod item. */
    public static Component line(Item item) {
        return Component.translatable("tooltip." + BuiltInRegistries.ITEM.getKey(item).toLanguageKey()).withStyle(ChatFormatting.GRAY);
    }

    /** A door's item: places both halves like vanilla's, with the tooltip line. */
    public static class Door extends net.minecraft.world.item.DoubleHighBlockItem {
        public Door(Block block, Properties props) {
            super(block, props);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(line(this));
        }
    }
}
