package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EndFurnaceBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import java.util.Collections;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** End Stone's stone path: End Stone breaks to End Cobblestone, the set's recipes, and the End Furnace smelts. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class EndStoneGameTests {
    @GameTest(template = "empty5", batch = "end_stone")
    public static void endStoneBreaksToCobbleUnlessSilkTouched(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, Blocks.END_STONE);
        var drops = Block.getDrops(h.getBlockState(at), level, h.absolutePos(at), null, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModEndStone.END_COBBLESTONE.asItem()), "End Stone dropped " + drops);
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        drops = Block.getDrops(h.getBlockState(at), level, h.absolutePos(at), null, null, silk);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(Items.END_STONE), "Silk Touch End Stone dropped " + drops);
        // Back again in a furnace.
        var smelted = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(ModEndStone.END_COBBLESTONE.get())), level);
        h.assertTrue(smelted.isPresent() && smelted.get().value().getResultItem(level.registryAccess()).is(Items.END_STONE), "End Cobblestone smelts to End Stone");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "end_stone")
    public static void everyBlockOfTheSetIsMadeAndEightCobbleMakeTheEndFurnace(GameTestHelper h) {
        var level = h.getLevel();
        var recipes = level.getServer().getRecipeManager().getRecipes();
        for (var item : ModEndStone.ALL) {
            var target = item.get();
            if (target == ModEndStone.END_COBBLESTONE.asItem()) continue; // mined, not made
            h.assertTrue(recipes.stream().anyMatch(r -> r.value().getResultItem(level.registryAccess()).is(target)), "no recipe makes " + target);
        }
        var ring = new java.util.ArrayList<>(Collections.nCopies(9, new ItemStack(ModEndStone.END_COBBLESTONE.get())));
        ring.set(4, ItemStack.EMPTY);
        var input = CraftingInput.of(3, 3, ring);
        var made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).map(r -> r.value().assemble(input, level.registryAccess()));
        h.assertTrue(made.isPresent() && made.get().is(ModEndStone.END_FURNACE.asItem()), "eight End Cobblestone made " + made);
        // Stone tools take it; vanilla's furnace and brewing stand don't (stone_crafting_materials would clash with the End Furnace).
        h.assertTrue(new ItemStack(ModEndStone.END_COBBLESTONE.get()).is(ItemTags.STONE_TOOL_MATERIALS), "End Cobblestone makes stone tools");
        h.assertFalse(new ItemStack(ModEndStone.END_COBBLESTONE.get()).is(ItemTags.STONE_CRAFTING_MATERIALS), "End Cobblestone is not stone_crafting_materials");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "end_stone", timeoutTicks = 400)
    public static void theEndFurnaceSmelts(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModEndStone.END_FURNACE.get());
        h.assertTrue(h.getBlockEntity(at) instanceof EndFurnaceBlockEntity, "no End Furnace block entity");
        EndFurnaceBlockEntity furnace = h.getBlockEntity(at);
        h.assertTrue(h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, h.absolutePos(at),
                net.minecraft.core.Direction.UP) != null, "the End Furnace has no item handler for pipes");
        furnace.setItem(0, new ItemStack(Items.RAW_IRON));
        furnace.setItem(1, new ItemStack(Items.COAL));
        h.succeedWhen(() -> h.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "no iron yet: " + furnace.getItem(2)));
    }
}
