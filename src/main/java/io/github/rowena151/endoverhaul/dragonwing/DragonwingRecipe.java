package io.github.rowena151.endoverhaul.dragonwing;

import io.github.rowena151.endoverhaul.registry.ModDragonwing;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** An elytra and two Wing Membranes: a Dragonwing Elytra that keeps the elytra's enchantments, name and wear. */
public class DragonwingRecipe extends CustomRecipe {
    public DragonwingRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static ItemStack elytra(CraftingInput input) {
        ItemStack elytra = ItemStack.EMPTY;
        int membranes = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (s.is(ModItems.WING_MEMBRANE.get())) membranes++;
            else if (s.is(Items.ELYTRA) && elytra.isEmpty()) elytra = s;
            else return ItemStack.EMPTY;
        }
        return membranes == 2 ? elytra : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !elytra(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack from = elytra(input);
        if (from.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(ModItems.DRAGONWING_ELYTRA.get());
        for (var type : new net.minecraft.core.component.DataComponentType<?>[] {DataComponents.ENCHANTMENTS, DataComponents.REPAIR_COST, DataComponents.CUSTOM_NAME})
            copy(from, out, type);
        out.setDamageValue(Math.min(from.getDamageValue(), out.getMaxDamage() - 1));
        return out;
    }

    private static <T> void copy(ItemStack from, ItemStack to, net.minecraft.core.component.DataComponentType<T> type) {
        T v = from.get(type);
        if (v != null) to.set(type, v);
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModDragonwing.RECIPE.get();
    }
}
