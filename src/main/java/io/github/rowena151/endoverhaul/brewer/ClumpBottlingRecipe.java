package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** A potion clump and a glass bottle: the potion (a splash one from a splash clump), bottled, its effects lasting longer than a brewing stand's. */
public class ClumpBottlingRecipe extends CustomRecipe {
    public ClumpBottlingRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static ItemStack clump(CraftingInput input) {
        ItemStack clump = ItemStack.EMPTY;
        int bottles = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (s.is(Items.GLASS_BOTTLE)) bottles++;
            else if (s.is(ModBrewer.POTION_CLUMP.get()) && clump.isEmpty()) clump = s;
            else return ItemStack.EMPTY;
        }
        return bottles == 1 ? clump : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack c = clump(input);
        return !c.isEmpty() && c.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion().isPresent();
    }

    /** The bottled potion of {@code contents}: every lasting effect stretched by the configured factor. */
    public static ItemStack bottle(PotionContents contents) {
        if (contents.potion().isPresent() && !contents.hasEffects()) return PotionContents.createItemStack(Items.POTION, contents.potion().get()); // only a base: nothing to stretch, and a stand brews on from it
        double f = EndOverhaulConfig.brewerBottleFactor();
        List<MobEffectInstance> effects = new ArrayList<>();
        contents.forEachEffect(e -> effects.add(e.getEffect().value().isInstantenous() || e.isInfiniteDuration() ? e
                : new MobEffectInstance(e.getEffect(), (int) Math.round(e.getDuration() * f), e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon())));
        ItemStack out = new ItemStack(Items.POTION);
        out.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(contents.getColor()), effects));
        out.set(DataComponents.ITEM_NAME, Component.translatable("item.endoverhaul.bottled_clump",
                Component.translatable(Potion.getName(contents.potion(), "item.minecraft.potion.effect."))));
        return out;
    }

    /** The recipe spelled out for each clump there is: the viewers can't draw a custom one. */
    public static List<net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>> viewerRecipes() {
        List<net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>> out = new ArrayList<>();
        for (ItemStack clump : PotionClumpItem.examples()) {
            PotionContents c = clump.get(DataComponents.POTION_CONTENTS);
            boolean splash = PotionClumpItem.splash(clump);
            var id = io.github.rowena151.endoverhaul.EndOverhaul.id((splash ? "splash_clump_bottling/" : "clump_bottling/") + c.potion().orElseThrow().unwrapKey().orElseThrow().location().toString().replace(':', '/'));
            out.add(new net.minecraft.world.item.crafting.RecipeHolder<>(id, new net.minecraft.world.item.crafting.ShapelessRecipe("", CraftingBookCategory.MISC, splash ? bottle(c).transmuteCopy(Items.SPLASH_POTION, 1) : bottle(c),
                    net.minecraft.core.NonNullList.of(net.minecraft.world.item.crafting.Ingredient.EMPTY,
                            net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(true, clump), net.minecraft.world.item.crafting.Ingredient.of(Items.GLASS_BOTTLE)))));
        }
        return out;
    }

    /** Whether {@code s} is a bottled clump (a potion with no potion of its own, carrying its effects itself). */
    public static boolean bottled(ItemStack s) {
        PotionContents c = s.get(DataComponents.POTION_CONTENTS);
        return c != null && c.potion().isEmpty() && !c.customEffects().isEmpty() && s.has(DataComponents.ITEM_NAME);
    }

    /**
     * A brewing stand turns a bottled clump into its splash (gunpowder) or lingering (dragon's breath) form, carrying
     * its effects and name over; vanilla's own mixes need a potion and would take the ingredient for nothing.
     */
    public static final net.neoforged.neoforge.common.brewing.IBrewingRecipe CONTAINER = new net.neoforged.neoforge.common.brewing.IBrewingRecipe() {
        @Override
        public boolean isInput(ItemStack input) {
            return bottled(input) && (input.is(Items.POTION) || input.is(Items.SPLASH_POTION));
        }

        @Override
        public boolean isIngredient(ItemStack ingredient) {
            return ingredient.is(Items.GUNPOWDER) || ingredient.is(Items.DRAGON_BREATH);
        }

        @Override
        public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
            if (!isInput(input)) return ItemStack.EMPTY;
            net.minecraft.world.item.Item to = input.is(Items.POTION) && ingredient.is(Items.GUNPOWDER) ? Items.SPLASH_POTION
                    : input.is(Items.SPLASH_POTION) && ingredient.is(Items.DRAGON_BREATH) ? Items.LINGERING_POTION : null;
            return to == null ? ItemStack.EMPTY : input.transmuteCopy(to, 1);
        }
    };

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack clump = clump(input), out = bottle(clump.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY));
        return PotionClumpItem.splash(clump) ? out.transmuteCopy(Items.SPLASH_POTION, 1) : out;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModBrewer.CLUMP_BOTTLING.get();
    }
}
