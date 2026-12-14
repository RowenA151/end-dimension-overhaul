package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.relay.RelayPool;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class EnderBundleGameTests {
    @GameTest(template = "empty5")
    public static void anEnderBundlePutsTheOtherHandIntoYourEnderChestAndTakesTheLatestBack(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); // creative hands over only into an empty hand
        var chest = p.getEnderChestInventory();
        chest.clearContent();
        p.getData(ModRelay.PERSONAL_ORDER).clear();
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRelay.ENDER_BUNDLE.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 4));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getOffhandItem().isEmpty(), "the other hand's stack stayed");
        h.assertTrue(RelayPool.used(chest, 27) == 1, "the diamonds did not reach the ender chest");
        h.assertTrue(EndOverhaulConfig.bundleCooldown() == 0 || p.getCooldowns().isOnCooldown(ModRelay.ENDER_BUNDLE.get()), "no cooldown after a use");
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 4, "the diamonds did not come back to the pack");
        h.assertTrue(p.getMainHandItem().is(ModRelay.ENDER_BUNDLE.get()), "the bundle left the hand");
        h.assertTrue(chest.isEmpty(), "the ender chest kept a copy");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anEnderBundleStartsNoStackPastItsCapacityButStillTopsUpAndTakes(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); // creative hands over only into an empty hand
        var chest = p.getEnderChestInventory();
        chest.clearContent();
        var order = p.getData(ModRelay.PERSONAL_ORDER);
        order.clear();
        int cap = EndOverhaulConfig.bundleStacks();
        for (int i = 0; i < cap - 1; i++) chest.setItem(i, new ItemStack(Items.STONE)); // put there by hand
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 10));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModRelay.ENDER_BUNDLE.get()));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        h.assertTrue(p.getMainHandItem().isEmpty() && RelayPool.used(chest, 27) == cap, "the last stack below capacity was refused");
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 3));
        p.gameMode.useItem(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 3 && RelayPool.used(chest, 27) == cap, "a full bundle started another stack");
        h.assertFalse(p.getCooldowns().isOnCooldown(ModRelay.ENDER_BUNDLE.get()), "a refused deposit started the cooldown");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 5));
        p.gameMode.useItem(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        h.assertTrue(p.getMainHandItem().isEmpty() && RelayPool.used(chest, 27) == cap, "a full bundle refused to top up the latest stack");
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        h.assertTrue(p.getMainHandItem().is(Items.EMERALD) && p.getMainHandItem().getCount() == 15, "the latest deposit did not come back first: " + p.getMainHandItem());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aCreativePlayerTakesFromAnEnderBundleIntoTheEmptyOtherHand(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel(); // creative
        p.getEnderChestInventory().clearContent();
        p.getData(ModRelay.PERSONAL_ORDER).clear();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRelay.ENDER_BUNDLE.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GOLD_INGOT, 2));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getOffhandItem().is(Items.GOLD_INGOT) && p.getOffhandItem().getCount() == 2, "creative retrieve did not reach the empty hand: " + p.getOffhandItem());
        h.assertTrue(p.getEnderChestInventory().isEmpty(), "the ender chest kept a copy");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aMachineCannotUseAnEnderBundle(GameTestHelper h) {
        var bot = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "bundle_bot"));
        bot.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRelay.ENDER_BUNDLE.get()));
        bot.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND));
        bot.setShiftKeyDown(true);
        bot.gameMode.useItem(bot, h.getLevel(), bot.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(bot.getOffhandItem().is(Items.DIAMOND), "a machine fake player put items into an unsaved ender chest");
        h.succeed();
    }
}
