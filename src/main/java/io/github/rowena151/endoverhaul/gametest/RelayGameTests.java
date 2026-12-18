package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.relay.EnderRelays;
import io.github.rowena151.endoverhaul.relay.RelayStore;
import io.github.rowena151.endoverhaul.relay.RelayView;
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
    public static void aRelayStoreKeepsItemsByKindNewestFirstAndRefusesPastItsCap(GameTestHelper h) {
        RelayStore s = new RelayStore();
        s.deposit(new ItemStack(Items.DIAMOND, 3), 200);
        s.deposit(new ItemStack(Items.EMERALD, 2), 200);
        s.deposit(new ItemStack(Items.DIAMOND, 5), 200); // onto its kind, which moves to the top
        h.assertTrue(s.entries().size() == 2 && s.total() == 10, "kinds did not merge: " + s.entries());
        h.assertTrue(s.entries().get(1).item().is(Items.DIAMOND) && s.entries().get(1).count() == 8, "the topped-up kind is not on top");
        ItemStack stone = new ItemStack(Items.STONE, 64);
        s.deposit(stone, 200);
        s.deposit(new ItemStack(Items.STONE, 64), 200);
        ItemStack more = new ItemStack(Items.STONE, 64);
        h.assertTrue(s.deposit(more, 200) == 62 && more.getCount() == 2 && s.total() == 200, "the cap counts items, not stacks: " + s.total());
        h.assertTrue(s.entries().get(s.entries().size() - 1).count() == 190, "the store did not hold past a stack: " + s.entries());
        ItemStack out = s.takeLatest();
        h.assertTrue(out.is(Items.STONE) && out.getCount() == 64, "a take is one stack: " + out);
        h.assertTrue(s.take(0).is(Items.EMERALD), "taking by kind failed");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        s.deposit(sword, 1000);
        h.assertTrue(s.takeLatest().getCount() == 1, "an unstackable item came out more than one at a time");
        // A box with things in it is refused (it would carry a whole inventory through every sync); an empty one is fine.
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(new ItemStack(Items.DIRT))));
        h.assertTrue(s.deposit(box, 1000) == 0 && box.getCount() == 1, "a filled shulker box went in");
        h.assertTrue(s.deposit(new ItemStack(Items.SHULKER_BOX), 1000) == 1, "an empty shulker box was refused");
        // Saved and read back with components; an entry that no longer reads is dropped, not the whole store.
        ItemStack named = new ItemStack(Items.DIAMOND_SWORD);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Keepsake"));
        s.deposit(named.copy(), 1000);
        var ops = h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var tag = (net.minecraft.nbt.ListTag) RelayStore.CODEC.encodeStart(ops, s).getOrThrow();
        var bad = new net.minecraft.nbt.CompoundTag();
        var badItem = new net.minecraft.nbt.CompoundTag();
        badItem.putString("id", "gone_mod:thing");
        bad.put("item", badItem);
        bad.putInt("count", 5);
        tag.add(0, bad);
        RelayStore back = RelayStore.CODEC.parse(ops, tag).getOrThrow();
        h.assertTrue(back.total() == s.total() && back.indexOf(named) >= 0, "the store did not read back whole: " + back.entries());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theEnderChestPanelTakesAndStoresThroughTheOpenMenu(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        RelayStore s = EnderRelays.personal(p);
        s.clear();
        s.deposit(new ItemStack(Items.GOLD_INGOT, 100), 1000);
        // Not at an ender chest: a click does nothing.
        RelayView.click(p, new RelayView.Click(p.containerMenu.containerId, new ItemStack(Items.GOLD_INGOT), false));
        h.assertTrue(s.total() == 100 && p.containerMenu.getCarried().isEmpty(), "a panel click worked with no ender chest open");
        p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, pl) -> net.minecraft.world.inventory.ChestMenu.threeRows(id, inv, pl.getEnderChestInventory()),
                net.minecraft.network.chat.Component.translatable("container.enderchest")));
        h.assertTrue(RelayView.enderChestOpen(p), "the ender chest menu is not recognised");
        RelayView.click(p, new RelayView.Click(p.containerMenu.containerId, new ItemStack(Items.GOLD_INGOT), false));
        h.assertTrue(p.containerMenu.getCarried().is(Items.GOLD_INGOT) && p.containerMenu.getCarried().getCount() == 64 && s.total() == 36,
                "a click did not put a stack on the cursor: " + p.containerMenu.getCarried());
        RelayView.click(p, new RelayView.Click(p.containerMenu.containerId, ItemStack.EMPTY, false));
        h.assertTrue(p.containerMenu.getCarried().isEmpty() && s.total() == 100, "a click with a stack on the cursor did not store it");
        RelayView.click(p, new RelayView.Click(p.containerMenu.containerId, new ItemStack(Items.GOLD_INGOT), true));
        h.assertTrue(p.getInventory().countItem(Items.GOLD_INGOT) == 64 && s.total() == 36, "a shift-click did not send a stack to the pack");
        RelayView.click(p, new RelayView.Click(p.containerMenu.containerId + 1, new ItemStack(Items.GOLD_INGOT), false));
        h.assertTrue(s.total() == 36, "a click for another menu went through");
        RelayView.click(p, new RelayView.Click(p.containerMenu.containerId, new ItemStack(Items.EMERALD), false));
        h.assertTrue(p.containerMenu.getCarried().isEmpty() && s.total() == 36, "a click on a kind the store lacks handed something out");
        // Creative: a shift-click hands over only what the pack has room for, and the rest stays stored.
        p.getAbilities().instabuild = true;
        p.getInventory().clearContent();
        for (int i = 1; i < p.getInventory().items.size(); i++) p.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
        p.getInventory().items.set(0, new ItemStack(Items.GOLD_INGOT, 54));
        RelayView.click(p, new RelayView.Click(p.containerMenu.containerId, new ItemStack(Items.GOLD_INGOT), true));
        h.assertTrue(p.getInventory().countItem(Items.GOLD_INGOT) == 64 && s.total() == 26, "creative shift-click lost items: store " + s.total());
        p.getAbilities().instabuild = false;
        p.closeContainer();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A crafted Relay stores and gives back like a found one, mines back to itself, and found Relays stay unbreakable. */
    @GameTest(template = "empty5")
    public static void aCraftedRelayWorksAndMinesWhileFoundOnesStayUnbreakable(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2), found = new BlockPos(1, 1, 1);
        h.setBlock(at, ModRelay.CRAFTED_ENDER_RELAY.get());
        h.setBlock(found, ModRelay.ENDER_RELAY.get());
        BlockPos abs = h.absolutePos(at);
        var hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        var a = h.makeMockServerPlayerInLevel();
        EnderRelays.personal(a).clear();
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 5));
        a.setShiftKeyDown(true);
        a.gameMode.useItemOn(a, h.getLevel(), a.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(EnderRelays.personal(a).total() == 5, "a crafted Relay did not store the stack");
        a.setShiftKeyDown(false);
        a.gameMode.useItemOn(a, h.getLevel(), a.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(a.getMainHandItem().is(Items.EMERALD) && a.getMainHandItem().getCount() == 5, "a crafted Relay did not give the stack back");
        var level = h.getLevel();
        h.assertTrue(level.getBlockState(h.absolutePos(found)).getDestroySpeed(level, h.absolutePos(found)) < 0, "a found Relay became breakable");
        var crafted = level.getBlockState(abs);
        h.assertTrue(crafted.getDestroySpeed(level, abs) > 0, "a crafted Relay cannot be mined");
        h.assertTrue(new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(crafted) && !new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(crafted),
                "a crafted Relay does not need a diamond pickaxe");
        var drops = net.minecraft.world.level.block.Block.getDrops(crafted, level, abs, null, a, new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModRelay.CRAFTED_ENDER_RELAY_ITEM.get()), "a crafted Relay did not drop itself: " + drops);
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
        EnderRelays.personal(a).clear();
        EnderRelays.personal(b).clear();
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 4));
        a.setShiftKeyDown(true);
        var r = a.gameMode.useItemOn(a, h.getLevel(), a.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(r.consumesAction(), "the crouched click fell through: " + r);
        h.assertTrue(a.getMainHandItem().isEmpty(), "the stack stayed in hand");
        h.assertTrue(EnderRelays.personal(a).total() == 4 && a.getEnderChestInventory().isEmpty(), "the stack did not reach the player's own Relay store");
        b.setShiftKeyDown(false);
        b.gameMode.useItemOn(b, h.getLevel(), b.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(b.getMainHandItem().isEmpty(), "outside a domain another player took from someone else's Relay");
        a.setShiftKeyDown(false);
        a.gameMode.useItemOn(a, h.getLevel(), a.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(a.getMainHandItem().is(Items.DIAMOND) && a.getMainHandItem().getCount() == 4, "the owner did not get the diamonds back");
        h.assertTrue(EnderRelays.personal(a).isEmpty(), "the store kept a copy");
        var bot = tester(h, "relay_bot");
        bot.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND));
        bot.setShiftKeyDown(true);
        bot.gameMode.useItemOn(bot, h.getLevel(), bot.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertTrue(bot.getMainHandItem().is(Items.DIAMOND), "a machine fake player used a Relay");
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
        for (String v : VillageRelays.VILLAGES)
            for (String t : VillageRelays.templates(v)) {
                var template = h.getLevel().getStructureManager().get(ResourceLocation.parse(t));
                h.assertTrue(template.isPresent(), "the plot template " + t + " is missing");
                // Each holds a Relay on its obsidian heart and a way in from the street.
                var blocks = template.get().filterBlocks(net.minecraft.core.BlockPos.ZERO,
                        new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), ModRelay.ENDER_RELAY.get());
                h.assertTrue(blocks.size() == 1, t + " holds " + blocks.size() + " Relays");
                h.assertTrue(!template.get().filterBlocks(net.minecraft.core.BlockPos.ZERO,
                        new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), net.minecraft.world.level.block.Blocks.JIGSAW).isEmpty(), t + " has no jigsaw");
            }
        h.succeed();
    }
}
