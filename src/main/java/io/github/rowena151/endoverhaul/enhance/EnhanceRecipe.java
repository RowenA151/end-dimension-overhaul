package io.github.rowena151.endoverhaul.enhance;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Any gear and one charged material at a smithing table, with no template: a template makes a new item, this one keeps the
 * item it was given and all that is on it.
 */
public class EnhanceRecipe implements SmithingRecipe {
    /** One shared recipe: StreamCodec.unit refuses to encode anything but the very value it was made with. */
    public static final EnhanceRecipe INSTANCE = new EnhanceRecipe();
    public static final MapCodec<EnhanceRecipe> CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, EnhanceRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return input.template().isEmpty() && isAdditionIngredient(input.addition()) && !enhance(input.base(), Enhancement.of(input.addition())).isEmpty();
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        Enhancement e = Enhancement.of(input.addition());
        return e == null ? ItemStack.EMPTY : enhance(input.base(), e);
    }

    /** {@code gear} with {@code e} on it as well; empty if it takes none, or would come out as it went in. */
    public static ItemStack enhance(ItemStack gear, Enhancement e) {
        GearKind kind = GearKind.of(gear);
        if (kind == null) return ItemStack.EMPTY;
        Enhancements was = Enhancements.on(gear), now = was.with(e, Enhancements.slots(kind));
        if (now.equals(was)) return ItemStack.EMPTY;
        ItemStack out = gear.copyWithCount(1);
        out.set(ModEnhance.ENHANCEMENTS.get(), now);
        return out;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    /** No fixed result to show or unlock: it is whatever went in, enhanced. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return GearKind.of(stack) != null;
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return Charged.is(stack) && Enhancement.of(stack) != null;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModEnhance.RECIPE.get();
    }

    /** One line in a recipe viewer: this gear, that charged material, what comes out. */
    public record Shown(net.minecraft.resources.ResourceLocation id, ItemStack gear, ItemStack material, ItemStack result) {}

    /**
     * What the recipe viewers show: each enhancement on a sword, a bow, a shield and a chestplate, and one put on three
     * times. The recipe takes anything with durability, which no viewer could list.
     */
    public static List<Shown> shown() {
        List<Shown> out = new ArrayList<>();
        for (Enhancement e : Enhancement.values())
            for (Item gear : List.of(Items.DIAMOND_SWORD, Items.BOW, Items.SHIELD, Items.DIAMOND_CHESTPLATE)) out.add(shown(e, new ItemStack(gear), ""));
        ItemStack twice = enhance(enhance(new ItemStack(Items.NETHERITE_SWORD), Enhancement.UPFALL), Enhancement.UPFALL);
        out.add(shown(Enhancement.UPFALL, twice, "_again"));
        return out;
    }

    private static Shown shown(Enhancement e, ItemStack gear, String more) {
        return new Shown(EndOverhaul.id("enhancement/" + e.getSerializedName() + "/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(gear.getItem()).getPath() + more),
                gear, Charged.of(e), enhance(gear, e));
    }

    public static final class Serializer implements RecipeSerializer<EnhanceRecipe> {
        @Override
        public MapCodec<EnhanceRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EnhanceRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
