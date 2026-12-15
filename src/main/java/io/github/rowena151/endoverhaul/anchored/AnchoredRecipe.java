package io.github.rowena151.endoverhaul.anchored;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModAnchored;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/**
 * The End's smithing upgrade (docs/10): the Anchored template and a Dragon Scale on any tool, weapon or armour piece
 * (anything with durability). The item keeps everything it had and becomes Anchored; it gains no stats.
 */
public class AnchoredRecipe implements SmithingRecipe {
    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return isTemplateIngredient(input.template()) && isBaseIngredient(input.base()) && isAdditionIngredient(input.addition());
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        ItemStack out = input.base().copyWithCount(1);
        out.set(ModAnchored.ANCHORED.get(), Unit.INSTANCE);
        return out;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    /** No fixed result to show or unlock: it is whatever went in, anchored. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return stack.is(ModAnchored.TEMPLATE.get());
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return stack.isDamageableItem() && !stack.has(ModAnchored.ANCHORED.get());
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return stack.is(ModItems.DRAGON_SCALE.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModAnchored.RECIPE.get();
    }

    /** One shared recipe: StreamCodec.unit refuses to encode anything but the very value it was made with. */
    public static final AnchoredRecipe INSTANCE = new AnchoredRecipe();
    public static final MapCodec<AnchoredRecipe> CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, AnchoredRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    public static final class Serializer implements RecipeSerializer<AnchoredRecipe> {
        @Override
        public MapCodec<AnchoredRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AnchoredRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
