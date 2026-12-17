package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The End Furnace's block entity: a vanilla furnace (smelting recipes, vanilla furnace menu) with two End perks. Chorus
 * fuels (tag {@code endoverhaul:chorus_fuel}) burn {@code endFurnaceChorusBurn} times as long, and End foods and End
 * stone (tag {@code endoverhaul:end_furnace_fast}) cook in {@code endFurnaceFastCook} of the time. The cook time comes
 * from vanilla's private {@code getTotalCookTime}, which {@link io.github.rowena151.endoverhaul.mixin.EndFurnaceCookTimeMixin}
 * routes through {@link #cookTime}.
 */
public class EndFurnaceBlockEntity extends AbstractFurnaceBlockEntity {
    public static final TagKey<Item> CHORUS_FUEL = TagKey.create(Registries.ITEM, EndOverhaul.id("chorus_fuel"));
    public static final TagKey<Item> FAST = TagKey.create(Registries.ITEM, EndOverhaul.id("end_furnace_fast"));

    public EndFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModEndStone.END_FURNACE_BLOCK_ENTITY.get(), pos, state, RecipeType.SMELTING);
    }

    /** Ticks {@code fuel} burns here, from a furnace's {@code base}: longer for chorus fuels. */
    public static int burnTime(ItemStack fuel, int base) {
        return base > 0 && fuel.is(CHORUS_FUEL) ? (int) Math.round(base * EndOverhaulConfig.endFurnaceChorusBurn()) : base;
    }

    /** Ticks {@code input} takes to cook here, from its recipe's {@code base}: shorter for End foods and stone. */
    public static int cookTime(ItemStack input, int base) {
        return input.is(FAST) ? Math.max(1, (int) Math.round(base * EndOverhaulConfig.endFurnaceFastCook())) : base;
    }

    @Override
    protected int getBurnDuration(ItemStack fuel) {
        return burnTime(fuel, super.getBurnDuration(fuel));
    }

    /** How long {@code fuel} burns in this furnace. Public for tests. */
    public int burnDurationOf(ItemStack fuel) {
        return getBurnDuration(fuel);
    }

    /** The current input's total cook time, as the menu's arrow shows it. Public for tests. */
    public int totalCookTime() {
        return dataAccess.get(DATA_COOKING_TOTAL_TIME);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.endoverhaul.end_furnace");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new FurnaceMenu(id, inventory, this, this.dataAccess);
    }
}
