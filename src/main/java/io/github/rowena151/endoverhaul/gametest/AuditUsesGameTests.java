package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Uses for items an audit (2026-12-17) found useless or one-use: the recipes, Popped Chorus fuel. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AuditUsesGameTests {
    @GameTest(template = "empty5")
    public static void theNewRecipesExistAndMakeWhatTheySay(GameTestHelper h) {
        Map<String, net.minecraft.world.item.Item> want = Map.ofEntries(
                Map.entry("tether_lead_from_severed_tether", io.github.rowena151.endoverhaul.registry.ModMounts.TETHER_LEAD.get()),
                Map.entry("xp_altar", io.github.rowena151.endoverhaul.registry.ModRift.XP_ALTAR.get().asItem()),
                Map.entry("drift_crystal", io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL_ITEM.get()),
                Map.entry("spyglass_from_shelf_crystal", Items.SPYGLASS),
                Map.entry("tinted_glass_from_shelf_crystal", Items.TINTED_GLASS),
                Map.entry("calibrated_sculk_sensor_from_shelf_crystal", Items.CALIBRATED_SCULK_SENSOR),
                Map.entry("amethyst_spyglass", io.github.rowena151.endoverhaul.registry.ModItems.AMETHYST_SPYGLASS.get()),
                Map.entry("duskcap_stew", io.github.rowena151.endoverhaul.registry.ModFoods.DUSKCAP_STEW.get()),
                Map.entry("crafted_ender_relay", io.github.rowena151.endoverhaul.registry.ModRelay.CRAFTED_ENDER_RELAY_ITEM.get()),
                Map.entry("purpur_block_from_crumbled_purpur", Items.PURPUR_BLOCK),
                Map.entry("purpur_stairs_from_crumbled_purpur_stairs", Items.PURPUR_STAIRS),
                Map.entry("purpur_slab_from_crumbled_purpur_slab", Items.PURPUR_SLAB),
                Map.entry("purpur_pillar_from_crumbled_purpur_pillar", Items.PURPUR_PILLAR));
        List<String> bad = new ArrayList<>();
        want.forEach((id, item) -> {
            var r = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, id));
            if (r.isEmpty()) bad.add("no recipe " + id);
            else if (!r.get().value().getResultItem(h.getLevel().registryAccess()).is(item)) bad.add(id + " makes " + r.get().value().getResultItem(h.getLevel().registryAccess()));
        });
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    /** Change plan 2026-12-21: the Amethyst Spyglass is smithed (shard, spyglass, Amethyst Block) and keeps First-sight and its name. */
    @GameTest(template = "empty5")
    public static void theAmethystSpyglassIsSmithedAndKeepsFirstSight(GameTestHelper h) {
        var lookup = h.getLevel().registryAccess();
        var sight = lookup.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(io.github.rowena151.endoverhaul.enchant.RareVoidEnchants.FIRST_SIGHT);
        ItemStack glass = new ItemStack(Items.SPYGLASS);
        glass.enchant(sight, 1);
        glass.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Far Eye"));
        var input = new net.minecraft.world.item.crafting.SmithingRecipeInput(new ItemStack(Items.AMETHYST_SHARD), glass, new ItemStack(Items.AMETHYST_BLOCK));
        var found = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, h.getLevel());
        h.assertTrue(found.isPresent(), "no smithing recipe takes shard + spyglass + amethyst block");
        h.assertTrue(found.get().id().equals(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "amethyst_spyglass")), "wrong recipe " + found.get().id());
        ItemStack out = found.get().value().assemble(input, lookup);
        h.assertTrue(out.is(io.github.rowena151.endoverhaul.registry.ModItems.AMETHYST_SPYGLASS.get()), "made " + out);
        h.assertTrue(out.getEnchantmentLevel(sight) == 1, "First-sight lost");
        h.assertTrue("Far Eye".equals(out.getHoverName().getString()), "name lost: " + out.getHoverName().getString());
        // The old crafting recipes are gone.
        h.assertTrue(h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "amethyst_spyglass_from_shelf_crystal")).isEmpty(),
                "the Shelf Crystal crafting recipe is still there");
        h.assertTrue(found.get().value().getType() == RecipeType.SMITHING, "not a smithing recipe");
        h.succeed();
    }

    /** The Anchored Upgrade's viewer examples (JEI, EMI, REI) are what the real recipe makes. */
    @GameTest(template = "empty5")
    public static void anchoredViewerExamplesMatchTheRealRecipe(GameTestHelper h) {
        var lookup = h.getLevel().registryAccess();
        var list = io.github.rowena151.endoverhaul.anchored.AnchoredRecipe.viewerRecipes();
        h.assertTrue(!list.isEmpty(), "no examples");
        for (var ex : list) {
            var t = (net.minecraft.world.item.crafting.SmithingTransformRecipe) ex.value();
            ItemStack shown = t.getResultItem(lookup);
            var input = new net.minecraft.world.item.crafting.SmithingRecipeInput(
                    new ItemStack(io.github.rowena151.endoverhaul.registry.ModAnchored.TEMPLATE.get()), new ItemStack(shown.getItem()),
                    new ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()));
            h.assertTrue(t.matches(input, h.getLevel()), ex.id() + " doesn't match its own example");
            h.assertTrue(io.github.rowena151.endoverhaul.anchored.AnchoredRecipe.INSTANCE.matches(input, h.getLevel()), ex.id() + ": the real recipe refuses it");
            ItemStack real = io.github.rowena151.endoverhaul.anchored.AnchoredRecipe.INSTANCE.assemble(input, lookup);
            h.assertTrue(ItemStack.isSameItemSameComponents(real, shown), ex.id() + " shows " + shown + " but makes " + real);
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void poppedChorusFruitBurnsLikeAStick(GameTestHelper h) {
        int t = new ItemStack(Items.POPPED_CHORUS_FRUIT).getBurnTime(RecipeType.SMELTING);
        h.assertTrue(t == EndOverhaulConfig.poppedChorusBurnTicks(), "popped chorus burns " + t + " ticks");
        h.succeed();
    }
}
