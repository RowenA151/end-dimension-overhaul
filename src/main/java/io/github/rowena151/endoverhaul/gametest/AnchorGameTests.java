package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock;
import io.github.rowena151.endoverhaul.first.FirstWell;
import io.github.rowena151.endoverhaul.first.Offerings;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AnchorGameTests {
    private static final BlockPos ANCHOR = new BlockPos(4, 1, 4);

    private static ServerPlayer player(GameTestHelper h, BlockPos anchor) {
        ServerPlayer p = TestPlayers.survivor(h, new net.minecraft.world.phys.Vec3(0.5, 1, 0.5));
        p.setRespawnPosition(h.getLevel().dimension(), h.absolutePos(anchor), 0, false, false);
        p.getInventory().add(new ItemStack(Items.DIAMOND, 3));
        p.getInventory().add(new ItemStack(Items.STICK, 5));
        return p;
    }

    private static int count(GameTestHelper h, BlockPos at, double r, net.minecraft.world.item.Item item) {
        return h.getEntities(EntityType.ITEM, at, r).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty5")
    public static void dieChargedItemsAtTheAnchor(GameTestHelper h) {
        h.setBlock(ANCHOR, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.CHARGE, 3));
        ServerPlayer p = player(h, ANCHOR);
        p.die(h.getLevel().damageSources().generic());
        h.assertTrue(EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR)) == 2, "the death left charge " + EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR)));
        h.assertTrue(count(h, ANCHOR.above(), 1.5, Items.DIAMOND) == 3 && count(h, ANCHOR.above(), 1.5, Items.STICK) == 5, "the items are not at the anchor");
        h.assertTrue(count(h, new BlockPos(0, 1, 0), 1.5, Items.DIAMOND) + count(h, new BlockPos(0, 1, 0), 1.5, Items.STICK) == 0, "items stayed where the player fell");
        h.assertTrue(h.getEntities(EntityType.ITEM, ANCHOR.above(), 1.5).stream().allMatch(i -> i.getAge() == -32768),
                "the returned items will despawn");
        h.succeed();
    }

    /** Does {@code death} while another mod, at NORMAL as Quark, adds an emerald to what {@code p} drops. */
    static void withLateDrop(ServerPlayer p, Runnable death) {
        Consumer<LivingDropsEvent> adds = d -> {
            if (d.getEntity() == p) d.getDrops().add(new ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), new ItemStack(Items.EMERALD)));
        };
        NeoForge.EVENT_BUS.addListener(LivingDropsEvent.class, adds);
        try {
            death.run();
        } finally {
            NeoForge.EVENT_BUS.unregister(adds);
        }
    }

    /** A grave mod that listens at NORMAL gets nothing from a charged anchor, and what is added after costs no second charge. */
    @GameTest(template = "empty5")
    public static void theAnchorComesBeforeAGrave(GameTestHelper h) {
        h.setBlock(ANCHOR, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.CHARGE, 3));
        ServerPlayer p = player(h, ANCHOR);
        int[] buried = {0};
        Consumer<LivingDropsEvent> grave = d -> {
            if (d.getEntity() != p || d.getDrops().isEmpty()) return;
            buried[0] += d.getDrops().size();
            d.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(LivingDropsEvent.class, grave);
        try {
            p.die(h.getLevel().damageSources().generic());
        } finally {
            NeoForge.EVENT_BUS.unregister(grave);
        }
        h.assertTrue(buried[0] == 0 && count(h, ANCHOR.above(), 1.5, Items.DIAMOND) == 3, buried[0] + " went to the grave");
        withLateDrop(p, () -> { // the second death: the pockets are empty by now
            p.getInventory().add(new ItemStack(Items.STICK));
            p.die(h.getLevel().damageSources().generic());
        });
        int charge = EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR));
        h.assertTrue(charge == 1 && count(h, ANCHOR.above(), 1.5, Items.EMERALD) == 1, "two deaths left charge " + charge + ", " + count(h, ANCHOR.above(), 1.5, Items.EMERALD) + " emeralds at the anchor");
        h.succeed();
    }

    /** Each death spends one charge: two charges bring back two deaths' items, and the third death's stay where the player fell. */
    @GameTest(template = "empty5")
    public static void everyChargeCoversOneDeath(GameTestHelper h) {
        h.setBlock(ANCHOR, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.CHARGE, 2));
        BlockPos fell = new BlockPos(0, 1, 0);
        for (int death = 1; death <= 3; death++) {
            player(h, ANCHOR).die(h.getLevel().damageSources().generic());
            int left = EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR)), home = Math.min(death, 2);
            h.assertTrue(left == 2 - home, "death " + death + " left charge " + left);
            h.assertTrue(count(h, ANCHOR.above(), 1.5, Items.DIAMOND) == 3 * home, "death " + death + ": " + count(h, ANCHOR.above(), 1.5, Items.DIAMOND) + " diamonds at the anchor");
        }
        if (!net.neoforged.fml.ModList.get().isLoaded("quark")) h.assertTrue(count(h, fell, 2.5, Items.DIAMOND) == 3, "an empty anchor still took the items");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void dyingWithNothingCostsNoCharge(GameTestHelper h) {
        h.setBlock(ANCHOR, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.CHARGE, 2));
        ServerPlayer p = player(h, ANCHOR);
        p.getInventory().clearContent();
        p.die(h.getLevel().damageSources().generic());
        h.assertTrue(EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR)) == 2, "an empty-handed death spent a charge");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void keepInventoryLeavesTheChargeAlone(GameTestHelper h) {
        var rule = h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY);
        boolean was = rule.get();
        rule.set(true, h.getLevel().getServer());
        try {
            h.setBlock(ANCHOR, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.CHARGE, 2));
            ServerPlayer p = player(h, ANCHOR);
            p.die(h.getLevel().damageSources().generic());
            h.assertTrue(EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR)) == 2, "keepInventory still spent the charge");
            h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 3, "keepInventory lost the items");
        } finally {
            rule.set(was, h.getLevel().getServer());
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anUnchargedAnchorProtectsNothing(GameTestHelper h) {
        h.setBlock(ANCHOR, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState());
        ServerPlayer p = player(h, ANCHOR);
        p.die(h.getLevel().damageSources().generic());
        h.assertTrue(count(h, ANCHOR.above(), 1.2, Items.DIAMOND) == 0, "an uncharged anchor took the items");
        if (!net.neoforged.fml.ModList.get().isLoaded("quark")) // it puts them in its totem
            h.assertTrue(count(h, new BlockPos(0, 1, 0), 3, Items.DIAMOND) == 3, "the items did not drop where the player fell");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void sculkLiquidAndXpChargeItAndItIsAPlaceToWake(GameTestHelper h) {
        h.setBlock(ANCHOR, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState());
        ServerPlayer p = player(h, new BlockPos(0, 1, 0));
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SCULK, 2));
        h.useBlock(ANCHOR, p);
        h.assertTrue(EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR)) == 1 && p.getMainHandItem().getCount() == 1, "sculk did not charge it");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModFirst.FIRST_LIQUID.get(), 4));
        for (int i = 0; i < 3; i++) h.useBlock(ANCHOR, p);
        BlockState s = h.getBlockState(ANCHOR);
        h.assertTrue(EndRespawnAnchorBlock.charge(s) == 1 && s.getValue(EndRespawnAnchorBlock.MOTES) == 3, "three bottles should not be a charge yet: " + s);
        h.useBlock(ANCHOR, p);
        s = h.getBlockState(ANCHOR);
        h.assertTrue(EndRespawnAnchorBlock.charge(s) == 2 && s.getValue(EndRespawnAnchorBlock.MOTES) == 0, "four bottles should be one charge: " + s);
        h.assertTrue(p.getInventory().countItem(Items.GLASS_BOTTLE) == 4, "the bottles did not come back");
        // Raw XP: sneaking with an empty hand.
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.giveExperiencePoints(150);
        p.setShiftKeyDown(true);
        h.useBlock(ANCHOR, p);
        h.assertTrue(EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR)) == 3 && EndRespawnAnchorBlock.points(p) == 50, "xp did not charge it: xp " + EndRespawnAnchorBlock.points(p));
        h.useBlock(ANCHOR, p);
        h.assertTrue(EndRespawnAnchorBlock.charge(h.getBlockState(ANCHOR)) == 3, "it charged without enough xp");
        // Not sneaking: it becomes the spawn, and respawning there is possible.
        p.setShiftKeyDown(false);
        h.useBlock(ANCHOR, p);
        h.assertTrue(h.absolutePos(ANCHOR).equals(p.getRespawnPosition()), "the anchor did not set the spawn");
        var wake = h.getBlockState(ANCHOR).getRespawnPosition(EntityType.PLAYER, h.getLevel(), h.absolutePos(ANCHOR), 0);
        h.assertTrue(wake.isPresent(), "nowhere to stand up at the anchor");
        h.succeed();
    }

    /** Sealed First Liquid (audit 2026-12-17): on an anchor, a full charge; sneak-used anywhere else, unsealed into First Liquid. */
    @GameTest(template = "empty5")
    public static void sealedFirstLiquidChargesAnAnchorFullyOrUnseals(GameTestHelper h) {
        h.setBlock(ANCHOR, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.MOTES, 2));
        ServerPlayer p = player(h, new BlockPos(0, 1, 0));
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModFirst.SEALED_FIRST_LIQUID.get(), 3));
        h.useBlock(ANCHOR, p);
        BlockState s = h.getBlockState(ANCHOR);
        h.assertTrue(EndRespawnAnchorBlock.charge(s) == EndRespawnAnchorBlock.maxCharge() && s.getValue(EndRespawnAnchorBlock.MOTES) == 0,
                "a sealed liquid did not charge the anchor fully: " + s);
        h.assertTrue(p.getMainHandItem().getCount() == 2, "the sealed liquid was not used up");
        h.assertTrue(p.getInventory().countItem(net.minecraft.world.item.Items.GLASS_BOTTLE) == 1, "its bottle did not come back");
        // A full anchor takes no more: the use sets the spawn instead, and nothing is spent.
        h.useBlock(ANCHOR, p);
        h.assertTrue(p.getMainHandItem().getCount() == 2, "a full anchor took a sealed liquid");
        // Sneak-used in the air it unseals into First Liquid (a plain use drinks it, in the End only).
        p.setShiftKeyDown(true);
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        int yield = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.sealedLiquidYield();
        h.assertTrue(p.getInventory().countItem(ModFirst.SEALED_FIRST_LIQUID.get()) == 1, "unsealing did not use one sealed liquid");
        h.assertTrue(p.getInventory().countItem(ModFirst.FIRST_LIQUID.get()) == yield,
                "unsealing gave " + p.getInventory().countItem(ModFirst.FIRST_LIQUID.get()) + " First Liquid, expected " + yield);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theAnchorComesFromTheFirstAndTheCraft(GameTestHelper h) {
        h.assertTrue(FirstWell.gift(Offerings.Response.ANCHOR).is(ModFirst.END_RESPAWN_ANCHOR_ITEM.get()), "the rare answer is not an anchor");
        var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "end_respawn_anchor"));
        h.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(h.getLevel().registryAccess()).is(ModFirst.END_RESPAWN_ANCHOR_ITEM.get()), "no anchor recipe");
        h.assertTrue(ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().is(net.minecraft.tags.BlockTags.NEEDS_DIAMOND_TOOL), "it does not need a diamond pickaxe");
        h.succeed();
    }
}
