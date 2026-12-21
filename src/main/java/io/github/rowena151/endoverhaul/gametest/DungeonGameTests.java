package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dungeon.DungeonKeys;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The repeatable dungeons (change plan, Dec 21): their key, and the dragon portal's key tag. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class DungeonGameTests {
    @GameTest(template = "empty5")
    public static void theThresholdKeyOpensTheDragonPortal(GameTestHelper h) {
        ItemStack key = new ItemStack(ModItems.TRIAL_KEY.get());
        h.assertTrue(DungeonKeys.opensDragonPortal(key), "the Threshold Key is not in #endoverhaul:dragon_portal_keys");
        h.assertFalse(DungeonKeys.opensDragonPortal(new ItemStack(Items.TRIAL_KEY)), "vanilla's Trial Key opens the dragon portal");
        h.assertFalse(DungeonKeys.opensDragonPortal(ItemStack.EMPTY), "an empty hand opens the dragon portal");
        h.succeed();
    }
}
