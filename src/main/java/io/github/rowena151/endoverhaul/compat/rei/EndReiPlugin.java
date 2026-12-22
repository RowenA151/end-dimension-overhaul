package io.github.rowena151.endoverhaul.compat.rei;

import io.github.rowena151.endoverhaul.client.RelayPanel;
import io.github.rowena151.endoverhaul.compat.EndInfo;
import java.util.List;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.plugin.client.BuiltinClientPlugin;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;

/** REI (optional): an information page for each End item, the End Furnace as a furnace, and the overlay kept off the ender chest's Relay panel. */
@REIPluginClient
public final class EndReiPlugin implements REIClientPlugin {
    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (EndInfo.Page p : EndInfo.pages(net.minecraft.client.Minecraft.getInstance().level == null ? null : net.minecraft.client.Minecraft.getInstance().level.registryAccess()))
            BuiltinClientPlugin.getInstance().registerInformation(EntryStacks.of(p.item()), p.item().getHoverName(), lines -> {
                lines.add(p.text());
                return lines;
            });
        // The Anchored Upgrade is a custom smithing recipe REI can't draw: show it on a few examples in the Smithing tab.
        var reg = net.minecraft.client.Minecraft.getInstance().level == null ? null : net.minecraft.client.Minecraft.getInstance().level.registryAccess();
        for (var h : io.github.rowena151.endoverhaul.anchored.AnchoredRecipe.viewerRecipes()) {
            var t = (net.minecraft.world.item.crafting.SmithingTransformRecipe) h.value();
            net.minecraft.world.item.ItemStack result = t.getResultItem(reg);
            registry.add(new me.shedaniel.rei.plugin.common.displays.DefaultSmithingDisplay(
                    List.of(me.shedaniel.rei.api.common.util.EntryIngredients.of(io.github.rowena151.endoverhaul.registry.ModAnchored.TEMPLATE.get()),
                            me.shedaniel.rei.api.common.util.EntryIngredients.of(result.getItem()),
                            me.shedaniel.rei.api.common.util.EntryIngredients.of(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get())),
                    List.of(me.shedaniel.rei.api.common.util.EntryIngredients.of(result)),
                    me.shedaniel.rei.plugin.common.displays.DefaultSmithingDisplay.SmithingRecipeType.TRANSFORM, java.util.Optional.of(h.id())));
        }
        // Bottling a clump is a custom recipe too.
        for (var h : io.github.rowena151.endoverhaul.brewer.ClumpBottlingRecipe.viewerRecipes())
            registry.add(new me.shedaniel.rei.plugin.common.displays.crafting.DefaultCustomShapelessDisplay(h.id(), null,
                    h.value().getIngredients().stream().map(i -> me.shedaniel.rei.api.common.util.EntryIngredients.of(i.getItems()[0])).toList(),
                    List.of(me.shedaniel.rei.api.common.util.EntryIngredients.of(h.value().getResultItem(null)))));
    }

    /** The End Furnace smelts and burns fuel as vanilla's furnace does. */
    @Override
    public void registerCategories(me.shedaniel.rei.api.client.registry.category.CategoryRegistry registry) {
        registry.addWorkstations(me.shedaniel.rei.plugin.common.BuiltinPlugin.SMELTING,
                EntryStacks.of(io.github.rowena151.endoverhaul.registry.ModEndStone.END_FURNACE.get()));
        registry.addWorkstations(me.shedaniel.rei.plugin.common.BuiltinPlugin.FUEL,
                EntryStacks.of(io.github.rowena151.endoverhaul.registry.ModEndStone.END_FURNACE.get()));
    }

    @Override
    public void registerExclusionZones(ExclusionZones zones) {
        zones.register(ContainerScreen.class, screen -> RelayPanel.area(screen)
                .map(a -> List.of(new Rectangle(a.getX(), a.getY(), a.getWidth(), a.getHeight()))).orElse(List.of()));
    }
}
