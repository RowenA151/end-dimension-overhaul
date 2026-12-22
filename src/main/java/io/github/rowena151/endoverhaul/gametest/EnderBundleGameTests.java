package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.relay.EnderRelays;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class EnderBundleGameTests {
    @GameTest(template = "empty5")
    public static void leatherOrRabbitHideCraftsAnEnderBundle(GameTestHelper h) {
        ItemStack s = new ItemStack(Items.STRING), f = new ItemStack(ModFirst.ARCHITECTURAL_FRAGMENT.get()), e = new ItemStack(Items.ECHO_SHARD);
        ItemStack leather = new ItemStack(Items.LEATHER), hide = new ItemStack(Items.RABBIT_HIDE);
        for (List<ItemStack> grid : List.of(
                List.of(s, f, s, leather, e, leather, leather, leather, leather),
                List.of(s, f, s, hide, e, hide, hide, hide, hide),
                List.of(s, f, s, hide, e, leather, leather, hide, leather))) {
            CraftingInput input = CraftingInput.of(3, 3, grid);
            ItemStack out = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                    .map(r -> r.value().assemble(input, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
            h.assertTrue(out.is(ModRelay.ENDER_BUNDLE.get()) && out.getCount() == 1, grid + " did not craft an Ender Bundle: " + out);
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anEnderBundlePutsTheOtherHandIntoYourEnderChestAndTakesTheLatestBack(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); // creative hands over only into an empty hand
        var chest = EnderRelays.personal(p);
        chest.clear();
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRelay.ENDER_BUNDLE.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 4));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getOffhandItem().isEmpty(), "the other hand's stack stayed");
        h.assertTrue(chest.total() == 4 && p.getEnderChestInventory().isEmpty(), "the diamonds did not reach the Relay store");
        h.assertTrue(EndOverhaulConfig.bundleCooldown() == 0 || p.getCooldowns().isOnCooldown(ModRelay.ENDER_BUNDLE.get()), "no cooldown after a use");
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 4, "the diamonds did not come back to the pack");
        h.assertTrue(p.getMainHandItem().is(ModRelay.ENDER_BUNDLE.get()), "the bundle left the hand");
        h.assertTrue(chest.isEmpty(), "the store kept a copy");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anEnderBundleStopsAtItsCapacityButStillTakes(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); // creative hands over only into an empty hand
        var store = EnderRelays.personal(p);
        store.clear();
        int cap = Math.min(EndOverhaulConfig.bundleItems(), EndOverhaulConfig.relayPersonalItems());
        store.deposit(new ItemStack(Items.STONE, 1), Long.MAX_VALUE);
        while (store.total() < cap - 5) store.deposit(new ItemStack(Items.STONE, (int) Math.min(64, cap - 5 - store.total())), Long.MAX_VALUE);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 10));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModRelay.ENDER_BUNDLE.get()));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 5 && store.total() == cap, "the bundle did not fill the store to its cap: " + store.total());
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.gameMode.useItem(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 5, "a full bundle took more");
        h.assertFalse(p.getCooldowns().isOnCooldown(ModRelay.ENDER_BUNDLE.get()), "a refused deposit started the cooldown");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        h.assertTrue(p.getMainHandItem().is(Items.EMERALD) && p.getMainHandItem().getCount() == 5, "the latest kind did not come back first: " + p.getMainHandItem());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aCreativePlayerTakesFromAnEnderBundleIntoTheEmptyOtherHand(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel(); // creative
        EnderRelays.personal(p).clear();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRelay.ENDER_BUNDLE.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GOLD_INGOT, 2));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getOffhandItem().is(Items.GOLD_INGOT) && p.getOffhandItem().getCount() == 2, "creative retrieve did not reach the empty hand: " + p.getOffhandItem());
        h.assertTrue(EnderRelays.personal(p).isEmpty(), "the store kept a copy");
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
