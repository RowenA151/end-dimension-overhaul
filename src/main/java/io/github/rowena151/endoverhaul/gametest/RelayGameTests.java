package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.relay.RelayPool;
import io.github.rowena151.endoverhaul.relay.VillageRelays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class RelayGameTests {
    private static ServerPlayer tester(GameTestHelper h, String name) {
        return net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name));
    }

    @GameTest(template = "empty5")
    public static void aRelayPoolIsLastInFirstOutAndRefusesWhenFull(GameTestHelper h) {
        SimpleContainer c = new SimpleContainer(27);
        java.util.List<Integer> o = new java.util.ArrayList<>();
        RelayPool.deposit(c, new ItemStack(Items.DIAMOND, 3), 3, o);
        RelayPool.deposit(c, new ItemStack(Items.EMERALD, 2), 3, o);
        RelayPool.deposit(c, new ItemStack(Items.EMERALD, 5), 3, o);
        h.assertTrue(RelayPool.used(c, 3) == 2, "a matching stack did not merge onto the top");
        ItemStack big = new ItemStack(Items.STONE, 64);
        RelayPool.deposit(c, big, 3, o);
        ItemStack more = new ItemStack(Items.DIRT, 8);
        h.assertTrue(RelayPool.deposit(c, more, 3, o) == 0 && more.getCount() == 8, "a full pool took more");
        h.assertTrue(RelayPool.take(c, 3, o).is(Items.STONE), "the most recent deposit did not come out first");
        ItemStack em = RelayPool.take(c, 3, o);
        h.assertTrue(em.is(Items.EMERALD) && em.getCount() == 7, "the emeralds came out wrong: " + em);
        h.assertTrue(RelayPool.take(c, 3, o).is(Items.DIAMOND) && RelayPool.take(c, 3, o).isEmpty(), "the pool did not empty in order");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void crouchPutsInAndAPlainClickTakesOutOfYourOwnRelay(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModRelay.ENDER_RELAY.get());
        BlockPos abs = h.absolutePos(at);
        var hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        var a = h.makeMockServerPlayerInLevel(); // machine fake players are refused
        var b = h.makeMockServerPlayerInLevel();
        a.getEnderChestInventory().clearContent();
        b.getEnderChestInventory().clearContent();
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 4));
        a.setShiftKeyDown(true);
        var r = a.gameMode.useItemOn(a, h.getLevel(), a.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(r.consumesAction(), "the crouched click fell through: " + r);
        h.assertTrue(a.getMainHandItem().isEmpty(), "the stack stayed in hand");
        h.assertTrue(RelayPool.used(a.getEnderChestInventory(), 27) == 1, "the stack did not reach the player's own pool");
        b.setShiftKeyDown(false);
        b.gameMode.useItemOn(b, h.getLevel(), b.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(b.getMainHandItem().isEmpty(), "outside a domain another player took from someone else's Relay");
        a.setShiftKeyDown(false);
        a.gameMode.useItemOn(a, h.getLevel(), a.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(a.getMainHandItem().is(Items.DIAMOND) && a.getMainHandItem().getCount() == 4, "the owner did not get the diamonds back");
        h.assertTrue(a.getEnderChestInventory().isEmpty(), "the pool kept a copy");
        var bot = tester(h, "relay_bot");
        bot.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND));
        bot.setShiftKeyDown(true);
        bot.gameMode.useItemOn(bot, h.getLevel(), bot.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(bot.getMainHandItem().is(Items.DIAMOND), "a machine fake player used a Relay");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aHandArrangedEnderChestStillGivesBackTheLatestDeposit(GameTestHelper h) {
        SimpleContainer c = new SimpleContainer(27);
        java.util.List<Integer> o = new java.util.ArrayList<>();
        c.setItem(26, new ItemStack(Items.GOLD_BLOCK)); // put there by hand at an ender chest
        c.setItem(3, new ItemStack(Items.IRON_BLOCK));
        RelayPool.deposit(c, new ItemStack(Items.DIRT, 5), 27, o);
        ItemStack out = RelayPool.take(c, 27, o);
        h.assertTrue(out.is(Items.DIRT) && out.getCount() == 5, "got " + out + " back instead of the dirt just put in");
        RelayPool.deposit(c, new ItemStack(Items.CLAY_BALL), 27, o);
        RelayPool.deposit(c, new ItemStack(Items.FLINT), 27, o);
        int flintSlot = o.get(o.size() - 1);
        h.assertTrue(RelayPool.take(c, 27, o).is(Items.FLINT), "the flint did not come back first");
        c.setItem(flintSlot, new ItemStack(Items.DIAMOND_SWORD)); // put by hand into the slot just emptied
        h.assertTrue(RelayPool.take(c, 27, o).is(Items.CLAY_BALL), "a hand-placed item was taken for the latest deposit");
        RelayPool.deposit(c, new ItemStack(Items.DIRT, 2), 27, o);
        RelayPool.deposit(c, new ItemStack(Items.SAND, 2), 27, o);
        h.assertTrue(RelayPool.take(c, 27, o).is(Items.SAND) && RelayPool.take(c, 27, o).is(Items.DIRT), "deposits did not come back newest first");
        h.assertTrue(RelayPool.take(c, 27, o).is(Items.GOLD_BLOCK), "with no deposits left, the highest slot did not come next");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void villagesCanBuildARelayPlot(GameTestHelper h) {
        var pools = h.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        for (String v : VillageRelays.VILLAGES) {
            var pool = pools.get(ResourceLocation.withDefaultNamespace("village/" + v + "/houses"));
            h.assertTrue(pool != null && VillageRelays.holds(pool), "the " + v + " village houses pool has no Relay plot");
        }
        h.assertTrue(VillageRelays.inject(h.getLevel().getServer()) == 0, "the plot was added twice");
        h.assertTrue(h.getLevel().getStructureManager().get(ResourceLocation.parse(VillageRelays.TEMPLATE)).isPresent(), "the plot template is missing");
        h.succeed();
    }
}
