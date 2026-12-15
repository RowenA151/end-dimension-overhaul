package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModAnchored;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Anchored upgrade (docs/10): template + Dragon Scale on anything with durability; nothing else changes. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class AnchoredGameTests {
    private AnchoredGameTests() {}

    @GameTest(template = "empty5", batch = "anchored")
    public static void theTemplateAndAScaleAnchorASwordAndKeepItsEnchantments(GameTestHelper h) {
        var level = h.getLevel();
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        var sharpness = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS);
        sword.enchant(sharpness, 4);
        sword.setDamageValue(50);
        var in = new SmithingRecipeInput(new ItemStack(ModAnchored.TEMPLATE.get()), sword, new ItemStack(ModItems.DRAGON_SCALE.get()));
        var r = level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, in, level);
        h.assertTrue(r.isPresent(), "template, sword and scale match no smithing recipe");
        ItemStack out = r.get().value().assemble(in, level.registryAccess());
        h.assertTrue(out.is(Items.DIAMOND_SWORD) && out.has(ModAnchored.ANCHORED.get()), "the sword was not anchored: " + out);
        h.assertTrue(out.getEnchantments().getLevel(sharpness) == 4 && out.getDamageValue() == 50, "anchoring changed the sword");
        // Again: no second anchoring; and nothing without durability.
        var twice = new SmithingRecipeInput(new ItemStack(ModAnchored.TEMPLATE.get()), out, new ItemStack(ModItems.DRAGON_SCALE.get()));
        h.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, twice, level).isEmpty(), "an anchored sword anchors again");
        var dirt = new SmithingRecipeInput(new ItemStack(ModAnchored.TEMPLATE.get()), new ItemStack(Items.DIRT), new ItemStack(ModItems.DRAGON_SCALE.get()));
        h.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, dirt, level).isEmpty(), "dirt can be anchored");
        var noScale = new SmithingRecipeInput(new ItemStack(ModAnchored.TEMPLATE.get()), new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.DIAMOND));
        h.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, noScale, level).isEmpty(), "anchored without a Dragon Scale");
        h.succeed();
    }
}
