package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.FirstConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.first.FirstWell;
import io.github.rowena151.endoverhaul.first.WellAskOffer;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Wellkeeper asks (w6 audit, ticket B; docs/07): the Wellkeeper holds what its well asks today; the whole count
 * thrown into the well brings a reward; each player answers a well once a day, alone (no splitting), and only
 * so many asks a day in all; a machine's fake player is not asked.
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

    /** {@code p} throws {@code s} into the well at {@code now}; what is left of the stack (0: all taken). */
    private static int give(GameTestHelper h, TheFirst f, Player p, ItemStack s, long now) {
        BlockPos well = h.absolutePos(WELL);
        var e = new ItemEntity(h.getLevel(), well.getX() + 0.5, well.getY() + 0.2, well.getZ() + 0.5, s);
        e.setThrower(p);
        h.getLevel().addFreshEntity(e);
        if (!WellAskOffer.take(h.getLevel(), well, f.heart(), e, now)) {
            e.discard();
            return -1;
        }
        int left = e.isAlive() ? e.getItem().getCount() : 0;
        h.assertTrue(left == 0 || FirstWell.isAnswered(e), "what is over the count does not float back");
        e.discard();
        return left;
    }

    /** What rose out of the well. */
    private static List<ItemEntity> rewards(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(WELL)).inflate(3), FirstWell::isAnswered);
    }

    @GameTest(template = "empty5", batch = "well_ask")
    public static void theWellkeeperHoldsTheDaysAskAndTheWholeCountInTheWellIsAnswered(GameTestHelper h) {
        TheFirst f = keeper(h);
        long now = h.getLevel().getGameTime();
        var t = today(h, f, now);
        WellAskOffer.dress(h.getLevel(), f.heart());
        h.assertTrue(f.getMainHandItem().is(t.item()), "the Wellkeeper holds " + f.getMainHandItem() + ", the well asks " + t.item());
        Player p = player(h);
        h.assertTrue(give(h, f, p, new ItemStack(Items.DIRT), now) == -1, "dirt went toward the ask");
        // By hand it takes nothing; anything else passes (to the trinket, a gate to mend...).
        p.setItemInHand(HAND, new ItemStack(t.item(), 1));
        h.assertTrue(WellAskOffer.hint(f, p, HAND) == InteractionResult.SUCCESS && p.getItemInHand(HAND).getCount() == 1, "the Wellkeeper took the ask by hand");
        p.setItemInHand(HAND, new ItemStack(Items.DIRT));
        h.assertTrue(WellAskOffer.hint(f, p, HAND) == InteractionResult.PASS, "dirt did not pass");
        if (t.count() > 1) {
            h.assertTrue(give(h, f, p, new ItemStack(t.item(), t.count() - 1), now) == 0, "a part of the ask was refused");
            h.assertTrue(rewards(h).isEmpty(), "a part of the ask was rewarded");
        }
        int want = t.count() > 1 ? 4 : 5 - t.count(), left = give(h, f, p, new ItemStack(t.item(), 5), now);
        h.assertTrue(left == want, "took more or less than was asked: " + left + " left of 5");
        h.assertTrue(!rewards(h).isEmpty() || FirstConfig.askRewardLoot() == null, "an answered ask brought nothing");
        h.assertTrue(f.heart().regard(p.getUUID(), now) != io.github.rowena151.endoverhaul.first.Regard.Tier.STRANGER
                || io.github.rowena151.endoverhaul.config.FirstDaysConfig.askRegard() < io.github.rowena151.endoverhaul.config.FirstDaysConfig.knownAt(), "they do not know who answered them");
        // Answered: the same player is not asked again today.
        int got = rewards(h).size();
        h.assertTrue(give(h, f, p, new ItemStack(t.item(), 5), now) == -1 && rewards(h).size() == got, "the same player answered one well twice in a day");
        rewards(h).forEach(ItemEntity::discard);
        h.succeed();
    }

    /** Not over the turn of the well's day, when it begins to ask for something else. */
    private static void sameDay(GameTestHelper h, TheFirst f) {
        long now = h.getLevel().getGameTime();
        h.assertTrue(today(h, f, now).day() == today(h, f, now + 200).day(), "the ask is about to change");
    }

    /** Through the well itself: the asked thing is held up like any offering, then taken whole. */
    @SuppressWarnings("removal")
    @GameTest(template = "empty5", batch = "well_ask", timeoutTicks = 600)
    public static void theAskThrownIntoTheWellIsHeldUpThenTaken(GameTestHelper h) {
        TheFirst f = keeper(h);
        BlockPos well = h.absolutePos(WELL);
        ItemEntity[] thrown = new ItemEntity[1];
        var p = h.makeMockServerPlayerInLevel();
        h.startSequence().thenWaitUntil(() -> sameDay(h, f)).thenExecute(() -> {
            var t = today(h, f, h.getLevel().getGameTime());
            var e = thrown[0] = new ItemEntity(h.getLevel(), well.getX() + 0.5, well.getY() + 0.6, well.getZ() + 0.5, new ItemStack(t.item(), t.count()));
            e.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            e.setThrower(p);
            h.getLevel().addFreshEntity(e);
        }).thenExecuteAfter(io.github.rowena151.endoverhaul.config.FirstDaysConfig.offeringHoldTicks() / 2, () -> {
            if (io.github.rowena151.endoverhaul.config.FirstDaysConfig.offeringHoldTicks() > 10)
                h.assertTrue(thrown[0].isAlive() && !FirstWell.isAnswered(thrown[0]), "the ask was not held up first");
        }).thenWaitUntil(() -> {
            h.assertTrue(!thrown[0].isAlive(), "the ask was never taken: " + thrown[0].getItem() + " at " + h.relativeVec(thrown[0].position()));
            h.assertTrue(f.heart().askAnswered(p.getUUID()), "the whole count did not answer the ask");
        }).thenExecute(() -> {
            rewards(h).forEach(ItemEntity::discard);
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    @GameTest(template = "empty5", batch = "well_ask")
    public static void twoPlayersNeverSplitOneAskAndAMachineIsNotAsked(GameTestHelper h) {
        TheFirst f = keeper(h);
        long now = h.getLevel().getGameTime();
        var t = today(h, f, now);
        Player a = player(h), b = player(h);
        if (t.count() > 1) {
            give(h, f, a, new ItemStack(t.item(), t.count() - 1), now);
            give(h, f, b, new ItemStack(t.item(), 1), now);
            h.assertTrue(rewards(h).isEmpty(), "one item finished another player's ask");
            h.assertTrue(f.heart().askGiven(b.getUUID()) == 1 && f.heart().askGiven(a.getUUID()) == t.count() - 1, "the players' counts were shared");
        }
        h.assertTrue(give(h, f, FakePlayerFactory.getMinecraft(h.getLevel()), new ItemStack(t.item(), 64), now) == -1, "a fake player was asked");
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
        h.assertTrue(give(h, f, p, new ItemStack(t.item(), 64), now) == -1 && rewards(h).isEmpty(), "a player answered more than firstAsks.perPlayerPerDay asks in a day");
        h.assertTrue(WellAskOffer.spent(p, now), "the tally is not kept where death keeps it");
        // A day on, they are asked again (whatever the well asks then).
        long later = now + Math.max(FirstConfig.askDayTicks(), 24000);
        var t2 = today(h, f, later);
        int left = give(h, f, p, new ItemStack(t2.item(), 64), later);
        h.assertTrue(left == 64 - t2.count(), "a new day did not ask the player again: " + left + " left of 64");
        h.assertTrue(WellAskOffer.tally(p).taken() == 1, "the new day's tally is " + WellAskOffer.tally(p).taken());
        rewards(h).forEach(ItemEntity::discard);
        h.succeed();
    }

    /** Vanilla makes one stack of equal things that lie together, and it would all count for one of the two. */
    @GameTest(template = "empty5", batch = "well_ask_two", timeoutTicks = 600)
    public static void twoWhoGiveTheSameAtOnceAreEachAnswered(GameTestHelper h) {
        TheFirst f = keeper(h);
        BlockPos well = h.absolutePos(WELL);
        List<net.minecraft.server.level.ServerPlayer> both = List.of(TestPlayers.survivor(h, new net.minecraft.world.phys.Vec3(0.5, 1, 4.5)), TestPlayers.survivor(h, new net.minecraft.world.phys.Vec3(4.5, 1, 4.5)));
        h.startSequence().thenWaitUntil(() -> sameDay(h, f)).thenExecute(() -> {
            var t = today(h, f, h.getLevel().getGameTime());
            for (int i = 0; i < 2; i++) {
                var e = new ItemEntity(h.getLevel(), well.getX() + 0.3 + 0.4 * i, well.getY() + 0.6, well.getZ() + 0.5, new ItemStack(t.item(), t.count()));
                e.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                e.setThrower(both.get(i));
                h.getLevel().addFreshEntity(e);
            }
        }).thenWaitUntil(() -> {
            for (var p : both) {
                h.assertTrue(f.heart().askAnswered(p.getUUID()), "one of them is not answered");
                h.assertTrue(FirstConfig.askRewardLoot() == null || rewards(h).stream().anyMatch(e -> p.getUUID().equals(e.getTarget())), "nothing rose for one of them");
            }
        }).thenExecute(() -> rewards(h).forEach(ItemEntity::discard)).thenSucceed();
    }
}
