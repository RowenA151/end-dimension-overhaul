package io.github.rowena151.endoverhaul.compat.rei;

import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
import me.shedaniel.rei.api.common.plugins.REIServerPlugin;
import me.shedaniel.rei.forge.REIPluginCommon;

/**
 * REI (optional): Void Enchantments, Potion Clumps and Bottled Cultures are one item each, told apart by their components,
 * so that a clump's page shows its own recipe and not every clump's. REI asks for this on both sides, hence its own plugin.
 */
@REIPluginCommon
public final class EndReiComparators implements REIServerPlugin {
    @Override
    public void registerItemComparators(ItemComparatorRegistry registry) {
        for (var e : io.github.rowena151.endoverhaul.enhance.Enhancement.values()) registry.registerComponents(e.material());
        registry.registerComponents(ModEnchanting.VOID_ENCHANTMENT_ITEM.get(), ModBrewer.POTION_CLUMP.get(), ModBrewer.BOTTLED_CULTURE.get());
    }
}
