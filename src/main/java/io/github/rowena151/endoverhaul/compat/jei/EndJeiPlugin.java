package io.github.rowena151.endoverhaul.compat.jei;

import io.github.rowena151.endoverhaul.enhance.EnhanceRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.client.RelayPanel;
import io.github.rowena151.endoverhaul.compat.EndInfo;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;

/** JEI (optional): an information page for each End item, the End Furnace as a furnace, and the ingredient list kept off the ender chest's Relay panel. */
@JeiPlugin
public final class EndJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return EndOverhaul.id("jei");
    }

    /** Void Enchantments and Potion Clumps are one item each, told apart by their component: list each kind. */
    @Override
    public void registerItemSubtypes(mezz.jei.api.registration.ISubtypeRegistration r) {
        r.registerSubtypeInterpreter(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT_ITEM.get(), new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(net.minecraft.world.item.ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext ctx) {
                var h = s.get(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT.get());
                return h == null ? null : h.unwrapKey().map(k -> k.location().toString()).orElse(null);
            }

            @Override
            public String getLegacyStringSubtypeInfo(net.minecraft.world.item.ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext ctx) {
                Object o = getSubtypeData(s, ctx);
                return o == null ? "" : o.toString();
            }
        });
        r.registerSubtypeInterpreter(io.github.rowena151.endoverhaul.registry.ModBrewer.POTION_CLUMP.get(), new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(net.minecraft.world.item.ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext ctx) {
                var c = s.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
                return c == null ? null : c.potion().flatMap(net.minecraft.core.Holder::unwrapKey).map(k -> k.location() + (io.github.rowena151.endoverhaul.brewer.PotionClumpItem.splash(s) ? "/splash" : "")).orElse(null);
            }

            @Override
            public String getLegacyStringSubtypeInfo(net.minecraft.world.item.ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext ctx) {
                Object o = getSubtypeData(s, ctx);
                return o == null ? "" : o.toString();
            }
        });
        r.registerSubtypeInterpreter(io.github.rowena151.endoverhaul.registry.ModBrewer.BOTTLED_CULTURE.get(), new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(net.minecraft.world.item.ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext ctx) {
                return io.github.rowena151.endoverhaul.brewer.Cultures.key(s);
            }

            @Override
            public String getLegacyStringSubtypeInfo(net.minecraft.world.item.ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext ctx) {
                String k = io.github.rowena151.endoverhaul.brewer.Cultures.key(s);
                return k == null ? "" : k;
            }
        });
        // A charged material isn't the plain one: its uses are the enhancements.
        for (var e : io.github.rowena151.endoverhaul.enhance.Enhancement.values())
            r.registerSubtypeInterpreter(e.material(), new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
                @Override
                public Object getSubtypeData(net.minecraft.world.item.ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext ctx) {
                    return io.github.rowena151.endoverhaul.enhance.Charged.is(s) ? "charged" : null;
                }

                @Override
                public String getLegacyStringSubtypeInfo(net.minecraft.world.item.ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext ctx) {
                    return io.github.rowena151.endoverhaul.enhance.Charged.is(s) ? "charged" : "";
                }
            });
    }

    @Override
    public void registerRecipes(IRecipeRegistration r) {
        for (EndInfo.Page p : EndInfo.pages(net.minecraft.client.Minecraft.getInstance().level == null ? null : net.minecraft.client.Minecraft.getInstance().level.registryAccess())) r.addItemStackInfo(p.item(), p.text());
        // Enhancing is a custom smithing recipe JEI can't draw: show it on a few examples in the Smithing tab.
        r.addRecipes(mezz.jei.api.constants.RecipeTypes.SMITHING, EnhanceRecipe.shown().stream().map(x -> new RecipeHolder<SmithingRecipe>(x.id(), new SmithingTransformRecipe(Ingredient.EMPTY,
                DataComponentIngredient.of(false, x.gear()), DataComponentIngredient.of(false, x.material()), x.result()))).toList());
        r.addRecipes(mezz.jei.api.constants.RecipeTypes.CRAFTING, io.github.rowena151.endoverhaul.brewer.ClumpBottlingRecipe.viewerRecipes());
    }

    private static mezz.jei.api.runtime.IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime now) {
        runtime = now;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    /** Opens JEI's page of the recipes that use {@code stack}, or that make it (client/ViewerTour). */
    public static void show(net.minecraft.world.item.ItemStack stack, boolean uses) {
        if (runtime == null) return;
        runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory().createFocus(
                uses ? mezz.jei.api.recipe.RecipeIngredientRole.INPUT : mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, mezz.jei.api.constants.VanillaTypes.ITEM_STACK, stack));
    }

    /** The End Furnace smelts and burns fuel as vanilla's furnace does. */
    @Override
    public void registerRecipeCatalysts(mezz.jei.api.registration.IRecipeCatalystRegistration r) {
        r.addRecipeCatalyst(new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModEndStone.END_FURNACE.get()),
                mezz.jei.api.constants.RecipeTypes.SMELTING, mezz.jei.api.constants.RecipeTypes.FUELING);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration r) {
        r.addGuiContainerHandler(ContainerScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(ContainerScreen screen) {
                return RelayPanel.area(screen).map(List::of).orElse(List.of());
            }
        });
    }
}
