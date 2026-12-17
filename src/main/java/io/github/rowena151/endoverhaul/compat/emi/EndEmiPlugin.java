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
        for (EndInfo.Page p : EndInfo.pages(net.minecraft.client.Minecraft.getInstance().level == null ? null : net.minecraft.client.Minecraft.getInstance().level.registryAccess())) {
            String path = p.key();
            r.addRecipe(new EmiInfoRecipe(List.of(EmiStack.of(p.item())), List.of(p.text()), EndOverhaul.id("/info/" + path)));
        }
        // The End Furnace smelts and burns fuel as vanilla's furnace does.
        EmiStack furnace = EmiStack.of(io.github.rowena151.endoverhaul.registry.ModEndStone.END_FURNACE.get());
        r.addWorkstation(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.SMELTING, furnace);
        r.addWorkstation(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.FUEL, furnace);
        r.addExclusionArea(ContainerScreen.class, (screen, out) ->
                RelayPanel.area(screen).ifPresent(a -> out.accept(new Bounds(a.getX(), a.getY(), a.getWidth(), a.getHeight()))));
    }
}
