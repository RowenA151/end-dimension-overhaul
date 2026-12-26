package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;

/**
 * What an Ingestor can grow, and the liquid it pours (Rowen 2026-12-22). Its seeds ({@link Ingestor#SEEDS}) grow as the
 * item itself, for the hand, and are only ever poured into an End Brewer. Every other brewing ingredient (vanilla's or a mod's) and every potion grows as a liquid only: it leaves
 * the sac by being poured into a cauldron and bottled. A bottled ingredient ({@link BottledCultureItem}) does
 * what the ingredient does in a brewing stand or a Brewer and nothing else, so brewing supplies can be multiplied but
 * Blaze Powder for Eyes of Ender can't.
 */
public final class Cultures {
    private Cultures() {}

    /** The ingredient a bottle holds in liquid form, or {@code s} itself if it is no bottled culture. */
    public static ItemStack real(ItemStack s) {
        if (!s.is(ModBrewer.BOTTLED_CULTURE.get())) return s;
        Holder<Item> h = s.get(ModBrewer.CULTURE.get());
        return h == null || h.value() == ModBrewer.BOTTLED_CULTURE.get() ? ItemStack.EMPTY : new ItemStack(h);
    }

    private static boolean isPotion(ItemStack s) {
        return s.is(Items.POTION) || s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION);
    }

    /**
     * What feeding {@code held} makes an Ingestor grow, one of it, or empty if it turns it down. Copies carry nothing but
     * what makes them that brew, and an ingredient with anything of its own (an enchanted Turtle Shell) is refused.
     */
    public static ItemStack of(Level level, ItemStack held) {
        if (held.is(Ingestor.SEEDS)) return new ItemStack(held.getItem());
        if (isPotion(held)) {
            PotionContents c = held.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            if (c.is(Potions.WATER) || c.potion().isEmpty() && c.customEffects().isEmpty()) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(held.getItem());
            out.set(DataComponents.POTION_CONTENTS, c);
            if (ClumpBottlingRecipe.bottled(held)) out.set(DataComponents.ITEM_NAME, held.get(DataComponents.ITEM_NAME));
            return out;
        }
        if (held.is(ModBrewer.BOTTLED_CULTURE.get())) {
            ItemStack real = real(held);
            return !solid(real) && brewable(level, real) ? real : ItemStack.EMPTY; // a liquid never comes back out as the item
        }
        return held.getComponentsPatch().isEmpty() && brewable(level, held) ? held.copyWithCount(1) : ItemStack.EMPTY;
    }

    /** Whether {@code culture} grows as the item itself, taken by hand; anything else is a liquid. */
    public static boolean solid(ItemStack culture) {
        return culture.is(Ingestor.SEEDS);
    }

    /** Whether {@code culture} can be poured out for bottling: a potion, or anything a brewing stand takes. */
    public static boolean brewable(Level level, ItemStack culture) {
        return !culture.isEmpty() && (isPotion(culture) || level.potionBrewing().isIngredient(culture));
    }

    /** What a glass bottle takes out of a cauldron of {@code culture}: a potion or an already bottled liquid as it is, else its liquid form. */
    public static ItemStack bottled(ItemStack culture) {
        // First Liquid comes only from the First's wells: grown, it is good for brewing and nothing else.
        boolean first = culture.is(ModFirst.FIRST_LIQUID.get()) || culture.is(ModFirst.SEALED_FIRST_LIQUID.get());
        if (isPotion(culture) || !first && culture.getCraftingRemainingItem().is(Items.GLASS_BOTTLE)) return culture.copyWithCount(1);
        ItemStack out = new ItemStack(ModBrewer.BOTTLED_CULTURE.get());
        out.set(ModBrewer.CULTURE.get(), culture.getItemHolder());
        return out;
    }

    /** Vanilla ingredients that brew nothing alone, or whose potion says little about them. */
    private static final Map<Item, Integer> COLORS = Map.of(Items.NETHER_WART, 0x6E2A5C, Items.REDSTONE, 0xA02C6E, Items.GLOWSTONE_DUST, 0xF0D080,
            Items.GUNPOWDER, 0x7C7C7C, Items.FERMENTED_SPIDER_EYE, 0x8A4A5E, Items.DRAGON_BREATH, 0x3FE6D2,
            Items.SUGAR, 0xEFEFEA, Items.GHAST_TEAR, 0xC9DCDC, Items.GOLDEN_CARROT, 0xE6B43C, Items.TURTLE_HELMET, 0x5FB04A);
    private static final Map<Item, Integer> BREWED = new ConcurrentHashMap<>();

    /** The colour of the liquid: a potion's own, a seed's, or that of the potion the ingredient brews. */
    public static int color(Level level, ItemStack culture) {
        if (isPotion(culture)) return culture.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getColor() & 0xFFFFFF;
        if (culture.is(Ingestor.SEEDS)) return Ingestor.seedColor(culture);
        Integer own = COLORS.get(culture.getItem());
        if (own != null) return own;
        return BREWED.computeIfAbsent(culture.getItem(), i -> EndBrewer.brew(level, new ItemStack(i))
                .map(p -> new PotionContents(p).getColor() & 0xFFFFFF).orElse(EndBrewer.BUD_COLOR));
    }

    /** The bottled forms the creative tab and the recipe viewers list: vanilla's ingredients. Any other works the same. */
    public static List<ItemStack> examples() {
        return java.util.stream.Stream.of(Items.NETHER_WART, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.GUNPOWDER, Items.FERMENTED_SPIDER_EYE,
                Items.SUGAR, Items.RABBIT_FOOT, Items.BLAZE_POWDER, Items.GLISTERING_MELON_SLICE, Items.SPIDER_EYE, Items.GHAST_TEAR, Items.MAGMA_CREAM,
                Items.PUFFERFISH, Items.GOLDEN_CARROT, Items.TURTLE_HELMET, Items.BREEZE_ROD, Items.SLIME_BLOCK, Items.STONE, Items.COBWEB)
                .map(i -> bottled(new ItemStack(i))).toList();
    }

    /** The id of the ingredient in a bottled culture, for the recipe viewers to tell them apart; null if none. */
    public static String key(ItemStack bottle) {
        Holder<Item> h = bottle.get(ModBrewer.CULTURE.get());
        return h == null ? null : BuiltInRegistries.ITEM.getKey(h.value()).toString();
    }

    /** A brewing stand takes a bottled culture for the ingredient in it, in every mix that ingredient has, and gives the bottle back. */
    public static final IBrewingRecipe STAND = new IBrewingRecipe() {
        @Override
        public boolean isInput(ItemStack input) {
            return false; // it opens no new bottle slot item: whatever takes the real ingredient already does
        }

        @Override
        public boolean isIngredient(ItemStack ingredient) {
            return ingredient.is(ModBrewer.BOTTLED_CULTURE.get()) && !real(ingredient).isEmpty();
        }

        @Override
        public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
            if (input.isEmpty() || !isIngredient(ingredient)) return ItemStack.EMPTY;
            // Brewing runs on the server; a recipe has no level to ask.
            var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server == null) return ItemStack.EMPTY;
            PotionBrewing brewing = server.potionBrewing();
            ItemStack real = real(ingredient);
            return brewing.hasMix(input, real) ? brewing.mix(real, input) : ItemStack.EMPTY;
        }
    };
}
