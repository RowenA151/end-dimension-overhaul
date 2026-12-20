package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.FirstConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.first.WellAskOffer;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Wellkeeper asks (w6 audit, ticket B; docs/07): the Wellkeeper holds what its well asks today; the whole count
 * handed over brings a reward and warms the well; each player answers a well once a day, alone (no splitting), and only
 * so many asks a day in all; a machine's fake player and a First that is not the Wellkeeper are not asked.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WellAskGameTests {
    private WellAskGameTests() {}

    private static final BlockPos WELL = new BlockPos(2, 1, 2);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    /** A one-block well with its heart and its Wellkeeper (no AI, kept). */
    private static TheFirst keeper(GameTestHelper h) {
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        h.setBlock(WELL.east(), ModFirst.WELL_HEART.get());
        WellHeartBlockEntity heart = (WellHeartBlockEntity) h.getBlockEntity(WELL.east());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        f.setNoAi(true);
        f.setPersistenceRequired();
        heart.join(h.getLevel(), f);
        h.assertTrue(f.role() == FirstRole.WELLKEEPER && f.getUUID().equals(heart.keeper()), "the well's first First is not its Wellkeeper");
        return f;
    }

    private static WellAskOffer.Today today(GameTestHelper h, TheFirst f, long now) {
        WellAskOffer.Today t = WellAskOffer.today(h.getLevel(), f.heart(), now);
        if (t == null) throw new net.minecraft.gametest.framework.GameTestAssertException("the well asks nothing (firstAsks.enabled off or an empty table?)");
        return t;
    }

    private static Player player(GameTestHelper h) {
        @SuppressWarnings("removal")
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        return p;
    }

    private static int rewards(Player p) {
        int n = 0;
        for (var i : java.util.List.of(ModFirst.FIRST_LIQUID.get(), ModFirst.SEALED_FIRST_LIQUID.get(), ModFirst.ARCHITECTURAL_FRAGMENT.get(), ModFirst.FIRST_TRINKET.get(),
                io.github.rowena151.endoverhaul.registry.ModItems.DRIFTING_ENDER_EYE.get(), io.github.rowena151.endoverhaul.registry.ModMotes.BOTTLED_VOID_MOTE.get()))
            n += p.getInventory().countItem(i);
        return n;
    }

    @GameTest(template = "empty5", batch = "well_ask")
    public static void theWellkeeperHoldsTheDaysAskAndTheWholeCountIsAnswered(GameTestHelper h) {
        TheFirst f = keeper(h);
        long now = h.getLevel().getGameTime();
        var t = today(h, f, now);
        WellAskOffer.dress(h.getLevel(), f.heart());
        h.assertTrue(f.getMainHandItem().is(t.item()), "the Wellkeeper holds " + f.getMainHandItem() + ", the well asks " + t.item());
        Player p = player(h);
        // Something else passes (to the trinket, the Mender...).
        p.setItemInHand(HAND, new ItemStack(Items.DIRT));
        h.assertTrue(WellAskOffer.offer(f, p, HAND, now) == InteractionResult.PASS, "dirt did not pass");
        double before = f.heart().tableGenerosity(now);
        if (t.count() > 1) {
            p.setItemInHand(HAND, new ItemStack(t.item(), t.count() - 1));
            h.assertTrue(WellAskOffer.offer(f, p, HAND, now) == InteractionResult.SUCCESS, "a part of the ask was refused");
            h.assertTrue(p.getItemInHand(HAND).isEmpty() && rewards(p) == 0, "a part of the ask was rewarded");
        }
        p.setItemInHand(HAND, new ItemStack(t.item(), 5));
        h.assertTrue(WellAskOffer.offer(f, p, HAND, now) == InteractionResult.SUCCESS, "the rest of the ask was refused");
        int want = t.count() > 1 ? 4 : 5 - t.count();
        h.assertTrue(p.getItemInHand(HAND).getCount() == want, "took more than was asked: " + p.getItemInHand(HAND).getCount() + " left of 5");
        h.assertTrue(rewards(p) > 0 || FirstConfig.askRewardLoot() == null, "an answered ask brought nothing");
        h.assertTrue(f.heart().tableGenerosity(now) >= before + FirstConfig.askFavourGenerosity() - 1e-9, "an answered ask did not warm the well");
        // Answered: the same player is not asked again today, and keeps what is in hand.
        int got = rewards(p);
        h.assertTrue(WellAskOffer.offer(f, p, HAND, now) == InteractionResult.FAIL && p.getItemInHand(HAND).getCount() == want && rewards(p) == got,
                "the same player answered one well twice in a day");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "well_ask")
    public static void twoPlayersNeverSplitOneAskAndAMachineIsNotAsked(GameTestHelper h) {
        TheFirst f = keeper(h);
        long now = h.getLevel().getGameTime();
        var t = today(h, f, now);
        Player a = player(h), b = player(h);
        if (t.count() > 1) {
            a.setItemInHand(HAND, new ItemStack(t.item(), t.count() - 1));
            WellAskOffer.offer(f, a, HAND, now);
            b.setItemInHand(HAND, new ItemStack(t.item(), 1));
            WellAskOffer.offer(f, b, HAND, now);
            h.assertTrue(rewards(b) == 0 && rewards(a) == 0, "one item finished another player's ask");
            h.assertTrue(f.heart().askGiven(b.getUUID()) == 1 && f.heart().askGiven(a.getUUID()) == t.count() - 1, "the players' counts were shared");
        }
        var fake = FakePlayerFactory.getMinecraft(h.getLevel());
        fake.setItemInHand(HAND, new ItemStack(t.item(), 64));
        h.assertTrue(WellAskOffer.offer(f, fake, HAND, now) == InteractionResult.FAIL && fake.getItemInHand(HAND).getCount() == 64, "a fake player was asked");
        fake.setItemInHand(HAND, ItemStack.EMPTY);
        // A First that is not the Wellkeeper asks nothing.
        TheFirst other = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(4, 1, 4));
        other.setNoAi(true);
        other.setPersistenceRequired();
        f.heart().join(h.getLevel(), other);
        a.setItemInHand(HAND, new ItemStack(t.item(), 64));
        h.assertTrue(other.role() == FirstRole.WELLKEEPER || WellAskOffer.offer(other, a, HAND, now) == InteractionResult.PASS, "a First that is not the Wellkeeper took the ask");
        // A new ask-day forgets yesterday's part-counts.
        long later = now + FirstConfig.askDayTicks();
        f.heart().askDay(today(h, f, later).day());
        h.assertTrue(f.heart().askGiven(a.getUUID()) == 0, "a part-count outlived its day");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "well_ask")
    public static void aPlayerAnswersOnlySoManyAsksADayEvenAfterDying(GameTestHelper h) {
        TheFirst f = keeper(h);
        long now = h.getLevel().getGameTime();
        var t = today(h, f, now);
        Player p = player(h);
        // As if the player had answered their day's asks at other wells.
        var d = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        d.putLong("endoverhaul_asks_start", now);
        d.putInt("endoverhaul_asks_taken", FirstConfig.askPerPlayerPerDay());
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, d);
        p.setItemInHand(HAND, new ItemStack(t.item(), 64));
        h.assertTrue(WellAskOffer.offer(f, p, HAND, now) == InteractionResult.FAIL && p.getItemInHand(HAND).getCount() == 64 && rewards(p) == 0,
                "a player answered more than firstAsks.perPlayerPerDay asks in a day");
        h.assertTrue(WellAskOffer.spent(p, now), "the tally is not kept where death keeps it");
        // A day on, they are asked again (whatever the well asks then).
        long later = now + Math.max(FirstConfig.askDayTicks(), 24000);
        var t2 = today(h, f, later);
        p.setItemInHand(HAND, new ItemStack(t2.item(), 64));
        h.assertTrue(WellAskOffer.offer(f, p, HAND, later) == InteractionResult.SUCCESS && p.getItemInHand(HAND).getCount() == 64 - t2.count(),
                "a new day did not ask the player again");
        h.assertTrue(WellAskOffer.tally(p).taken() == 1, "the new day's tally is " + WellAskOffer.tally(p).taken());
        h.succeed();
    }
}
