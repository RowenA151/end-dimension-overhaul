package io.github.rowena151.endoverhaul.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.client.RelayPanel;
import io.github.rowena151.endoverhaul.compat.EndInfo;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * EMI (optional), the same as the JEI and REI plugins: an information page for each End item, each Void Enchantment
 * and Potion Clump kind listed apart, and the ingredient list kept off the ender chest's Relay panel.
 */
@EmiEntrypoint
public final class EndEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry r) {
        r.setDefaultComparison(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT_ITEM.get(), Comparison.compareComponents());
        r.setDefaultComparison(io.github.rowena151.endoverhaul.registry.ModBrewer.POTION_CLUMP.get(), Comparison.compareComponents());
        r.setDefaultComparison(io.github.rowena151.endoverhaul.registry.ModBrewer.BOTTLED_CULTURE.get(), Comparison.compareComponents());
        for (EndInfo.Page p : EndInfo.pages(net.minecraft.client.Minecraft.getInstance().level == null ? null : net.minecraft.client.Minecraft.getInstance().level.registryAccess())) {
            String path = p.key();
            r.addRecipe(new EmiInfoRecipe(List.of(EmiStack.of(p.item())), List.of(p.text()), EndOverhaul.id("/info/" + path)));
        }
        // The Anchored Upgrade is a custom smithing recipe EMI can't draw: show it on a few examples in the Smithing tab.
        for (var h : io.github.rowena151.endoverhaul.anchored.AnchoredRecipe.viewerRecipes()) r.addRecipe(new SmithingExample(h));
        // Bottling a clump is a custom recipe too.
        for (var h : io.github.rowena151.endoverhaul.brewer.ClumpBottlingRecipe.viewerRecipes())
            r.addRecipe(new dev.emi.emi.api.recipe.EmiCraftingRecipe(h.value().getIngredients().stream().map(i -> (dev.emi.emi.api.stack.EmiIngredient) EmiStack.of(i.getItems()[0])).toList(),
                    EmiStack.of(h.value().getResultItem(null)), h.id().withPrefix("/"), true));
        // The End Furnace smelts and burns fuel as vanilla's furnace does.
        EmiStack furnace = EmiStack.of(io.github.rowena151.endoverhaul.registry.ModEndStone.END_FURNACE.get());
        r.addWorkstation(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.SMELTING, furnace);
        r.addWorkstation(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.FUEL, furnace);
        r.addExclusionArea(ContainerScreen.class, (screen, out) ->
                RelayPanel.area(screen).ifPresent(a -> out.accept(new Bounds(a.getX(), a.getY(), a.getWidth(), a.getHeight()))));
    }

    /** One Anchored Upgrade example laid out like EMI's own smithing recipes: template, base, addition, arrow, result. */
    private static final class SmithingExample extends dev.emi.emi.api.recipe.BasicEmiRecipe {
        SmithingExample(net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.SmithingRecipe> h) {
            super(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.SMITHING, h.id().withPrefix("/"), 112, 18);
            var t = (net.minecraft.world.item.crafting.SmithingTransformRecipe) h.value();
            var reg = net.minecraft.client.Minecraft.getInstance().level == null ? null : net.minecraft.client.Minecraft.getInstance().level.registryAccess();
            net.minecraft.world.item.ItemStack result = t.getResultItem(reg);
            inputs = List.of(EmiStack.of(io.github.rowena151.endoverhaul.registry.ModAnchored.TEMPLATE.get()),
                    EmiStack.of(result.getItem()), EmiStack.of(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()));
            outputs = List.of(EmiStack.of(result));
        }

        @Override
        public void addWidgets(dev.emi.emi.api.widget.WidgetHolder w) {
            w.addSlot(inputs.get(0), 0, 0);
            w.addSlot(inputs.get(1), 18, 0);
            w.addSlot(inputs.get(2), 36, 0);
            w.addTexture(dev.emi.emi.api.render.EmiTexture.EMPTY_ARROW, 62, 1);
            w.addSlot(outputs.get(0), 94, 0).recipeContext(this);
        }
    }
}
