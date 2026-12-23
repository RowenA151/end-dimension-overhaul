package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.ClumpBottlingRecipe;
import io.github.rowena151.endoverhaul.brewer.PotionClumpItem;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.fml.ModList;

/**
 * Dev-only look at our custom recipes in a recipe viewer, prefix {@code viewer}, with {@code -PwithJei}, {@code -PwithEmi}
 * or {@code -PwithRei}: what a Potion Clump and a splash one are used for, and how the bottles they make are made.
 */
final class ViewerTour {
    private ViewerTour() {}

    /** Opens the viewer's page of the recipes that use {@code stack}, or that make it. */
    interface Viewer {
        void show(ItemStack stack, boolean uses);
    }

    /** Each viewer's own classes are only touched with it there. */
    private static Viewer viewer() {
        if (ModList.get().isLoaded("roughlyenoughitems")) return ReiView::show;
        if (ModList.get().isLoaded("emi")) return EmiView::show;
        if (ModList.get().isLoaded("jei")) return JeiView::show;
        return null;
    }

    static void stops(VisualPassTour.Sink sink) {
        sink.add("viewer-go", List.of("gamemode survival @s", "effect give @s minecraft:slow_falling infinite 0 true"), 60, null);
        page(sink, "uses-clump", PotionClumpItem.of(Potions.HARMING, 1), true);
        page(sink, "uses-splash", splash(PotionClumpItem.of(Potions.HARMING, 1)), true);
        page(sink, "uses-awkward", PotionClumpItem.of(Potions.AWKWARD, 1), true);
        page(sink, "makes-potion", made(false), false);
        page(sink, "makes-splash", made(true), false);
        page(sink, "void-enchantment", () -> io.github.rowena151.endoverhaul.compat.EndInfo.pages(Minecraft.getInstance().level.registryAccess()).stream()
                .map(p -> p.item()).filter(s -> s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ENCHANTMENT_ITEM.get())).findFirst().orElse(ItemStack.EMPTY), true);
        sink.add("viewer-end", List.of("effect clear @s", "gamemode spectator @s"), 5, () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null)));
    }

    private static ItemStack splash(ItemStack clump) {
        clump.set(io.github.rowena151.endoverhaul.registry.ModBrewer.SPLASH.get(), net.minecraft.util.Unit.INSTANCE);
        return clump;
    }

    /** What the viewers' own recipe for a clump of Swiftness makes. */
    private static ItemStack made(boolean splash) {
        String id = (splash ? "splash_clump_bottling/" : "clump_bottling/") + "minecraft/swiftness";
        return ClumpBottlingRecipe.viewerRecipes().stream().filter(h -> h.id().equals(EndOverhaul.id(id))).findFirst().orElseThrow().value().getResultItem(null).copy();
    }

    private static void page(VisualPassTour.Sink sink, String name, ItemStack stack, boolean uses) {
        page(sink, name, () -> stack, uses);
    }

    private static void page(VisualPassTour.Sink sink, String name, java.util.function.Supplier<ItemStack> of, boolean uses) {
        sink.add("viewer-" + name, List.of(), 30, () -> Minecraft.getInstance().execute(() -> {
            Minecraft mc = Minecraft.getInstance();
            Viewer v = viewer();
            ItemStack stack = of.get();
            mc.setScreen(new InventoryScreen(mc.player));
            if (v == null) EndOverhaul.LOGGER.error("TOUR no recipe viewer here: add -PwithJei, -PwithEmi or -PwithRei");
            else v.show(stack, uses);
            EndOverhaul.LOGGER.info("TOUR viewer {}: {} opened {}", name, stack, mc.screen == null ? "nothing" : mc.screen.getClass().getName());
        }));
    }

    private static final class ReiView {
        static void show(ItemStack stack, boolean uses) {
            var search = me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder();
            var entry = me.shedaniel.rei.api.common.util.EntryStacks.of(stack);
            (uses ? search.addUsagesFor(entry) : search.addRecipesFor(entry)).open();
        }
    }

    private static final class EmiView {
        static void show(ItemStack stack, boolean uses) {
            var s = dev.emi.emi.api.stack.EmiStack.of(stack);
            if (uses) dev.emi.emi.api.EmiApi.displayUses(s);
            else dev.emi.emi.api.EmiApi.displayRecipes(s);
        }
    }

    private static final class JeiView {
        static void show(ItemStack stack, boolean uses) {
            io.github.rowena151.endoverhaul.compat.jei.EndJeiPlugin.show(stack, uses);
        }
    }
}
