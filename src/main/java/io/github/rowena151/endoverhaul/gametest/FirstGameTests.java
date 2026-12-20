package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstWell;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FirstGameTests {
    private static final BlockPos WELL = new BlockPos(2, 1, 2);

    @SuppressWarnings("removal")
    private static ItemEntity drop(GameTestHelper h, ItemStack s) {
        ItemEntity e = loose(h, s);
        e.setThrower(h.makeMockServerPlayerInLevel());
        return e;
    }

    private static ItemEntity loose(GameTestHelper h, ItemStack s) {
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(WELL).add(0, 0.2, 0));
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, s);
        e.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static List<ItemEntity> items(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(WELL)).inflate(6), i -> i.getItem().is(item));
    }

    @GameTest(template = "empty5", batch = "well_bottles")
    public static void aWellRestsAfterABottleOEnchantingGivesFirstLiquid(GameTestHelper h) {
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        h.setBlock(WELL.east(), ModFirst.WELL_HEART.get());
        var heart = (io.github.rowena151.endoverhaul.block.WellHeartBlockEntity) h.getBlockEntity(WELL.east());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        f.setNoAi(true);
        // Bottles one at a time until one is answered with First Liquid (a 25% or so chance each).
        @SuppressWarnings("removal")
        var thrower = h.makeMockServerPlayerInLevel();
        for (int i = 0; i < 200 && items(h, ModFirst.FIRST_LIQUID.get()).isEmpty(); i++) {
            ItemEntity bottle = loose(h, new ItemStack(Items.EXPERIENCE_BOTTLE));
            bottle.setThrower(thrower);
            FirstWell.offer(h.getLevel(), h.absolutePos(WELL), bottle);
        }
        h.assertFalse(items(h, ModFirst.FIRST_LIQUID.get()).isEmpty(), "200 bottles gave no First Liquid");
        long now = h.getLevel().getGameTime();
        h.assertTrue(heart.bottleCooling(now), "the well does not rest after a bottle gave First Liquid");
        h.assertFalse(heart.bottleCooling(now + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.firstBottleCooldown()), "the rest never ends");
        ItemEntity late = drop(h, new ItemStack(Items.EXPERIENCE_BOTTLE, 2));
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), late);
        h.assertTrue(late.isAlive() && late.getItem().getCount() == 2 && FirstWell.isAnswered(late), "a resting well took a bottle");
        // Other offerings are still answered.
        ItemEntity star = drop(h, new ItemStack(Items.NETHER_STAR));
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), star);
        h.assertTrue(!star.isAlive() || star.getItem().isEmpty(), "a resting well refused a Nether Star");
        h.getLevel().getServer().getPlayerList().remove(thrower);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aNetherStarInTheWellIsAnsweredWhileDirtFloatsBack(GameTestHelper h) {
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        f.setNoAi(true);
        ItemEntity star = drop(h, new ItemStack(Items.NETHER_STAR, 2));
        ItemEntity dirt = drop(h, new ItemStack(Items.DIRT, 3));
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), star);
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), dirt);
        h.assertTrue(star.getItem().getCount() == 1 && FirstWell.isAnswered(star), "one star should be taken and the other float back");
        h.assertTrue(dirt.isAlive() && dirt.getItem().getCount() == 3 && dirt.getDeltaMovement().y > 0, "dirt was not floated back untouched");
        // A star is answered with First Liquid (three), an anchor (three, until step 34) or, rarely, nothing.
        int liquid = items(h, ModFirst.FIRST_LIQUID.get()).stream().mapToInt(i -> i.getItem().getCount()).sum();
        h.assertTrue(liquid == 0 || liquid == 3, "the star gave " + liquid + " First Liquid");
        h.assertTrue(items(h, ModFirst.FIRST_LIQUID.get()).stream().allMatch(FirstWell::isAnswered), "a gift could be offered again");
        // Offered again while lying there, an answered item is only pushed out.
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), star);
        h.assertTrue(star.getItem().getCount() == 1, "an answered item was taken again");
        h.succeed();
    }

    /** A First Trinket in the thrower's inventory makes the First kinder to that offering (audit 2026-12-17). */
    @GameTest(template = "empty5")
    public static void aTrinketCarrierIsGreetedMoreKindly(GameTestHelper h) {
        @SuppressWarnings("removal")
        var thrower = h.makeMockServerPlayerInLevel();
        ItemEntity star = loose(h, new ItemStack(Items.NETHER_STAR));
        star.setThrower(thrower);
        ItemEntity stray = loose(h, new ItemStack(Items.NETHER_STAR));
        double plain = FirstWell.generosityFor(h.getLevel(), null, star);
        h.assertTrue(FirstWell.generosityFor(h.getLevel(), null, stray) == plain, "an empty-handed thrower and no thrower should be met alike");
        thrower.getInventory().add(new ItemStack(ModFirst.FIRST_TRINKET.get()));
        h.assertTrue(FirstWell.carriesTrinket(thrower), "a trinket in the inventory is not carried");
        double kind = FirstWell.generosityFor(h.getLevel(), null, star);
        double bonus = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.trinketGenerosity();
        h.assertTrue(Math.abs(kind - plain - bonus) < 1e-9, "a trinket added " + (kind - plain) + ", expected " + bonus);
        // Kinder means the rarer answer at a roll that would otherwise give the usual one.
        var params = io.github.rowena151.endoverhaul.first.Offerings.Params.DEFAULT;
        double roll = params.sometimes() + params.swing() * 0.5 * Math.min(1, bonus);
        h.assertTrue(io.github.rowena151.endoverhaul.first.Offerings.respond("minecraft:nether_star", 0.99, roll, 0, true, params)
                == io.github.rowena151.endoverhaul.first.Offerings.Response.THREE_FIRST_LIQUID, "the plain answer at this roll is not the usual one");
        h.assertTrue(io.github.rowena151.endoverhaul.first.Offerings.respond("minecraft:nether_star", 0.99, roll, bonus, true, params)
                == io.github.rowena151.endoverhaul.first.Offerings.Response.ANCHOR, "a trinket's kindness did not bring the rarer answer");
        star.discard();
        stray.discard();
        h.getLevel().getServer().getPlayerList().remove(thrower);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anItemNoPlayerThrewIsNoOffering(GameTestHelper h) {
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        f.setNoAi(true);
        ItemEntity star = loose(h, new ItemStack(Items.NETHER_STAR));
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), star);
        h.assertTrue(star.isAlive() && star.getItem().getCount() == 1, "an item from a dropper or hopper was taken");
        h.succeed();
    }

    // Its own batch, and the First other tests left nearby sent away: the well's offer radius reaches past this plot.
    @GameTest(template = "empty5", batch = "lonely_well")
    public static void withNoFirstNearTheWellGivesNothingAndTakesNothing(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(TheFirst.class, new net.minecraft.world.phys.AABB(h.absolutePos(WELL))
                .inflate(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.firstOfferRadius() + 1)).forEach(TheFirst::discard);
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        ItemEntity star = drop(h, new ItemStack(Items.NETHER_STAR));
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), star);
        h.assertTrue(star.isAlive() && star.getItem().getCount() == 1, "a well with no First took the offering");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anEchoShardMakesTheFirstMournAndIsReturned(GameTestHelper h) {
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        ItemEntity shard = drop(h, new ItemStack(Items.ECHO_SHARD));
        FirstWell.offer(h.getLevel(), h.absolutePos(WELL), shard);
        h.assertTrue(f.mourning(), "the First did not mourn");
        h.assertTrue(shard.isAlive() && shard.getItem().getCount() == 1, "the shard was not returned");
        h.succeed();
    }

    @GameTest(template = "empty5")
    @SuppressWarnings("removal")
    public static void theFirstNeverAttackAPlayerAndPhaseAwayWhenHurt(GameTestHelper h) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(2, 1, 2));
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new Vec3(2.5, 1, 0.5)));
        h.assertFalse(f.canAttack(p), "a First may attack a player");
        Vec3 before = f.position();
        f.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F);
        h.assertTrue(f.isAlive(), "one blow killed it");
        h.assertTrue(f.position().distanceTo(before) > 1.0, "hurt by a player, it did not phase away");
        f.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aFirstLeavesSculkWhereItSteps(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 0, 2), Blocks.END_STONE);
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(2, 1, 2));
        f.setNoAi(true);
        for (int i = 0; i < 20; i++) f.trail();
        boolean vein = h.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.SCULK_VEIN), sculk = h.getBlockState(new BlockPos(2, 0, 2)).is(Blocks.SCULK);
        h.assertTrue(vein || sculk, "twenty steps grew no sculk");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aRoofedEndStoneFloorKeepsItsStone(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 0, 2), Blocks.END_STONE);
        h.setBlock(new BlockPos(2, 4, 2), Blocks.END_STONE); // a roof: a base, not open ground
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(2, 1, 2));
        f.setNoAi(true);
        for (int i = 0; i < 40; i++) f.trail();
        h.assertTrue(h.getBlockState(new BlockPos(2, 0, 2)).is(Blocks.END_STONE), "a roofed End Stone floor turned to sculk");
        f.discard();
        h.succeed();
    }

    /** Any of the First takes a First Trinket for a gift from first.trinketGifts (forced rolls), then rests a while. */
    @GameTest(template = "empty5")
    public static void aFirstTradesATrinketForAGiftThenRests(GameTestHelper h) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        f.setNoAi(true);
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var gifts = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.trinketGifts();
        int total = io.github.rowena151.endoverhaul.first.TrinketGifts.totalWeight(gifts);
        h.assertTrue(total > 0, "no trinket gifts configured");
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        p.setItemInHand(hand, new ItemStack(ModFirst.FIRST_TRINKET.get(), 2));
        for (var g : gifts) h.assertFalse(io.github.rowena151.endoverhaul.first.TrinketOffer.giftStack(g).isEmpty(), "no such gift item " + g.id());
        var first = io.github.rowena151.endoverhaul.first.TrinketGifts.pick(gifts, 0);
        ItemStack want = io.github.rowena151.endoverhaul.first.TrinketOffer.giftStack(first);
        var r = io.github.rowena151.endoverhaul.first.TrinketOffer.offer(f, p, hand, 0);
        h.assertTrue(r == net.minecraft.world.InteractionResult.SUCCESS, "the First refused a trinket: " + r);
        h.assertTrue(p.getItemInHand(hand).getCount() == 1, "the trinket was not taken");
        h.assertTrue(p.getInventory().countItem(want.getItem()) == want.getCount(), "the gift was not " + want);
        // Straight after, it rests: the next trinket stays in hand.
        r = io.github.rowena151.endoverhaul.first.TrinketOffer.offer(f, p, hand, 0);
        h.assertTrue(r == net.minecraft.world.InteractionResult.FAIL && p.getItemInHand(hand).getCount() == 1, "a resting First took another trinket");
        h.assertTrue(f.trinketReadyAt() == h.getLevel().getGameTime() + io.github.rowena151.endoverhaul.config.EndOverhaulConfig.trinketGiftCooldownTicks(),
                "the rest is not first.trinketGiftCooldownTicks");
        // Another First is not resting; the top of the roll lands on the last gift.
        TheFirst other = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(3, 1, 3));
        other.setNoAi(true);
        ItemStack last = io.github.rowena151.endoverhaul.first.TrinketOffer.giftStack(gifts.get(gifts.size() - 1));
        int before = p.getInventory().countItem(last.getItem());
        r = io.github.rowena151.endoverhaul.first.TrinketOffer.offer(other, p, hand, total - 1);
        h.assertTrue(r == net.minecraft.world.InteractionResult.SUCCESS && p.getInventory().countItem(ModFirst.FIRST_TRINKET.get()) == 0, "a second First refused the trinket");
        h.assertTrue(p.getInventory().countItem(last.getItem()) == before + last.getCount(), "the last gift was not " + last);
        // Anything else passes.
        p.setItemInHand(hand, new ItemStack(Items.DIRT));
        h.assertTrue(io.github.rowena151.endoverhaul.first.TrinketOffer.offer(other, p, hand, 0) == net.minecraft.world.InteractionResult.PASS, "dirt did not pass");
        f.discard();
        other.discard();
        h.succeed();
    }
}
