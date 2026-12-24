package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.FirstDaysConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstDays;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.first.Regard;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The First's days: the Wellkeeper's round, meetings, a Mender mending kin, kin mourned, and how they hold a player. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FirstDaysGameTests {
    private static final BlockPos HEART = new BlockPos(13, 1, 13);

    /** A well on open ground with no First of its own yet (its number is taken as none, so the census adds none). */
    private static WellHeartBlockEntity well(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
            for (int y = 14; y < 48; y++) {
                BlockPos p = h.absolutePos(new BlockPos(x, y, z));
                if (!h.getLevel().getBlockState(p).isAir()) h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.setBlock(HEART.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(HEART, ModFirst.WELL_HEART.get());
        return (WellHeartBlockEntity) h.getBlockEntity(HEART);
    }

    private static TheFirst first(GameTestHelper h, WellHeartBlockEntity be, FirstRole role, int x, int z) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(x, 1, z));
        f.setPersistenceRequired();
        be.adopt(f);
        f.setRole(role);
        return f;
    }

    @GameTest(template = "empty27", batch = "first_rim", timeoutTicks = 500)
    public static void theWellkeeperTendsItsRim(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst k = first(h, be, FirstRole.WELLKEEPER, 17, 13);
        k.hurry(FirstDays.RimGoal.class);
        boolean[] tended = new boolean[1];
        h.onEachTick(() -> tended[0] |= k.doing() == TheFirst.Doing.TEND_WELL && k.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) < 25);
        h.succeedWhen(() -> h.assertTrue(tended[0], "the Wellkeeper has not tended its well: " + k.doing() + " at " + k.blockPosition()));
    }

    @GameTest(template = "empty27", batch = "first_mend", timeoutTicks = 500)
    public static void aMenderMendsItsKin(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst m = first(h, be, FirstRole.MENDER, 9, 9), kin = first(h, be, FirstRole.GATHERER, 17, 9);
        kin.setHealth(10);
        m.hurry(FirstDays.MendKinGoal.class);
        h.succeedWhen(() -> h.assertTrue(kin.getHealth() >= 10 + FirstDaysConfig.mendHealth() - 0.01, "the hurt one is still at " + kin.getHealth()));
    }

    @GameTest(template = "empty27", batch = "first_meet", timeoutTicks = 500)
    public static void oneWalksOverToAnotherAndLetsItGoAfter(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst a = first(h, be, FirstRole.MOURNER, 9, 9), b = first(h, be, FirstRole.ELDER, 17, 9);
        a.hurry(FirstDays.MeetGoal.class);
        int[] state = new int[1];
        h.onEachTick(() -> {
            if (state[0] == 0 && b.attending(a) && a.distanceToSqr(b) < 9) state[0] = 1;
            else if (state[0] == 1 && !b.attending(a)) state[0] = 2;
        });
        h.succeedWhen(() -> h.assertTrue(state[0] == 2, state[0] == 0 ? "they have not met" : "they never parted"));
    }

    @GameTest(template = "empty27", batch = "first_search", timeoutTicks = 500)
    public static void aFirstSearchesWhereItsPreyDugIn(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst f = first(h, be, FirstRole.GATHERER, 6, 6);
        f.hurry(FirstDays.class); // a goal of no kind: all the others wait, for one that is busy takes no notice
        var mole = h.spawn(io.github.rowena151.endoverhaul.registry.ModPrey.SHARDMOLE.get(), new BlockPos(14, 1, 6));
        mole.setPersistenceRequired();
        f.setTarget(mole);
        boolean[] bent = new boolean[1];
        h.onEachTick(() -> h.assertFalse(mole.burrowed() && f.getTarget() == null && f.getNavigation().isInProgress() && f.doing() == TheFirst.Doing.NONE && !bent[0] && f.idle(),
                "on its way to the spot it is free to be called off"));
        h.onEachTick(() -> bent[0] |= mole.burrowed() && f.doing() == TheFirst.Doing.FORAGE && f.distanceToSqr(mole) < 9);
        h.succeedWhen(() -> {
            h.assertTrue(bent[0], "it has not searched the ground: mole dug in " + mole.burrowed() + ", First " + f.doing() + " " + f.distanceTo(mole) + " off");
            h.assertTrue(f.doing() == TheFirst.Doing.NONE, "it never gave up");
            h.assertTrue(mole.isAlive(), "the dug-in mole was killed");
        });
    }

    @GameTest(template = "empty27", batch = "first_search_late", timeoutTicks = 300)
    public static void aFirstForgetsPreyThatDugInLongAgo(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst f = first(h, be, FirstRole.GATHERER, 6, 6);
        f.hurry(FirstDays.SearchGoal.class);
        var mole = h.spawn(io.github.rowena151.endoverhaul.registry.ModPrey.SHARDMOLE.get(), new BlockPos(9, 1, 6));
        mole.setPersistenceRequired();
        mole.setBurrowed(true);
        f.mourn(130, mole.position()); // held still past the time it would still look
        f.setTarget(mole);
        h.onEachTick(() -> h.assertFalse(f.searching(), "it searched for prey long gone"));
        h.runAfterDelay(20, () -> h.assertTrue(f.getTarget() == null, "it still hunts a dug-in mole"));
        h.runAfterDelay(220, h::succeed);
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty27", batch = "first_mote", timeoutTicks = 200)
    public static void theFirstTurnToAMoteSetFree(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst f = first(h, be, FirstRole.MENDER, 9, 13);
        f.hurry(FirstDays.class); // a goal of no kind: all the others wait, for one that is busy takes no notice
        var p = h.makeMockServerPlayerInLevel();
        Vec3 at = h.absoluteVec(new Vec3(13.5, 2, 9.5));
        p.moveTo(at.x, at.y, at.z);
        // Once it is listed at its well (a tick late) and has nothing on: one that is busy takes no notice.
        h.startSequence().thenWaitUntil(() -> h.assertTrue(f.idle() && be.first(h.getLevel()).contains(f), "it is never idle at its well")).thenExecute(() -> {
            var mote = io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem.release(h.getLevel(), p, p.getEyePosition());
            h.assertTrue(f.attending(mote), "it took no notice of the mote");
            h.runAfterDelay(FirstDaysConfig.moteWatchTicks() + 5, () -> {
                h.assertFalse(f.attending(), "it never turned away again");
                h.getLevel().getServer().getPlayerList().remove(p);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty27", batch = "first_kin_mourned")
    public static void kinMournOneThatDies(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst dead = first(h, be, FirstRole.GATHERER, 9, 9), kin = first(h, be, FirstRole.MENDER, 12, 9);
        TheFirst stranger = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(9, 1, 12));
        dead.kill();
        h.assertTrue(kin.mourning(), "its kin did not mourn it");
        h.assertFalse(stranger.mourning(), "one of no well mourned another well's dead");
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "first_kin_fight", timeoutTicks = 200)
    public static void kinInAFightMournOnlyAfterIt(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst dead = first(h, be, FirstRole.GATHERER, 9, 9), fighter = first(h, be, FirstRole.MENDER, 12, 9), onlooker = first(h, be, FirstRole.ELDER, 9, 12);
        var foe = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(20, 1, 20));
        fighter.setTarget(foe);
        dead.kill();
        h.assertFalse(fighter.mourning(), "one in a fight stopped to mourn");
        h.assertTrue(onlooker.mourning(), "one in no fight did not mourn");
        onlooker.setTarget(foe);
        h.runAfterDelay(5, () -> {
            h.assertFalse(fighter.mourning() || onlooker.mourning(), "mourning held one of them still in a fight");
            fighter.setTarget(null);
            onlooker.setTarget(null);
            foe.discard();
            h.runAfterDelay(5, () -> {
                h.assertTrue(fighter.mourning() && onlooker.mourning(), "the fight over, they did not mourn");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty27", batch = "first_still")
    public static void noOneWorksInTheStillSpell(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst k = first(h, be, FirstRole.WELLKEEPER, 17, 13);
        first(h, be, FirstRole.ELDER, 15, 10);
        try {
            for (var phase : new io.github.rowena151.endoverhaul.first.FirstDay.Phase[] {io.github.rowena151.endoverhaul.first.FirstDay.Phase.STILL,
                    io.github.rowena151.endoverhaul.first.FirstDay.Phase.WORK}) {
                FirstDays.forced = phase;
                boolean work = phase == io.github.rowena151.endoverhaul.first.FirstDay.Phase.WORK;
                for (var g : java.util.List.<io.github.rowena151.endoverhaul.first.WellLife.Paced>of(new FirstDays.RimGoal(k), new FirstDays.MeetGoal(k))) {
                    g.hurry();
                    h.assertTrue(g.canUse() == work, g.getClass().getSimpleName() + " in " + phase + ": " + !work);
                }
            }
        } finally {
            FirstDays.forced = null;
        }
        h.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty27", batch = "first_regard")
    public static void aWellRemembersGiftsAndHarmThroughASave(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst f = first(h, be, FirstRole.WELLKEEPER, 9, 9);
        var p = h.makeMockServerPlayerInLevel();
        UUID id = p.getUUID();
        long now = h.getLevel().getGameTime();
        h.assertTrue(be.regard(id, now) == Regard.Tier.STRANGER, "a stranger is already held as " + be.regard(id, now));
        be.pleased(p, now, FirstDaysConfig.askRegard());
        h.assertTrue(be.regard(id, now) == Regard.Tier.KNOWN, "an answered ask left it " + be.regard(id, now));
        h.assertTrue(be.greets(id, now) && !be.greets(id, now + 1) && be.greets(id, now + FirstDaysConfig.greetCooldownTicks()), "greeted too often or never again");
        be.wronged(p, now, FirstDaysConfig.killRegard());
        h.assertTrue(be.regard(id, now) == Regard.Tier.WRONGED, "a killing left it " + be.regard(id, now));
        var reg = h.getLevel().registryAccess();
        var tag = be.saveWithoutMetadata(reg);
        be.loadWithComponents(tag, reg);
        h.assertTrue(be.regard(id, now) == Regard.Tier.WRONGED, "forgotten through a save: " + be.regard(id, now));
        f.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty27", batch = "first_turned", timeoutTicks = 400)
    public static void theyTurnFromAPlayerWhoWrongedThem(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst f = first(h, be, FirstRole.MENDER, 9, 13);
        var p = h.makeMockServerPlayerInLevel();
        Vec3 at = h.absoluteVec(new Vec3(13.5, 2, 9.5));
        p.moveTo(at.x, at.y, at.z);
        be.wronged(p, h.getLevel().getGameTime(), FirstDaysConfig.killRegard());
        // It starts face to face. Head and body are what shows: a standing mob's own yaw stays where its last step left it.
        f.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        f.setYBodyRot(f.getYRot());
        f.hurry(FirstDays.GreetGoal.class); // or it may stroll off first, out of the range in which it minds who is there
        h.succeedWhen(() -> {
            Vec3 to = p.position().subtract(f.position()).multiply(1, 0, 1).normalize();
            double head = Vec3.directionFromRotation(0, f.getYHeadRot()).dot(to), body = Vec3.directionFromRotation(0, f.yBodyRot).dot(to);
            h.assertTrue(f.doing() == TheFirst.Doing.TURNED && head < -0.5 && body < -0.5,
                    "it has not turned its back: " + f.doing() + ", head " + head + ", body " + body);
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty27", batch = "first_hold", timeoutTicks = 300)
    public static void anOfferingIsHeldUpBeforeTheFirstThenAnswered(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst k = first(h, be, FirstRole.WELLKEEPER, 16, 13);
        be.promote(h.getLevel());
        var p = h.makeMockServerPlayerInLevel();
        Vec3 far = h.absoluteVec(new Vec3(1.5, 2, 1.5));
        p.moveTo(far.x, far.y, far.z);
        Vec3 at = h.absoluteVec(new Vec3(14.5, 2.2, 13.5));
        var item = new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), at.x, at.y, at.z,
                new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModCoral.BLEACHED_DOMAIN_CORAL_ITEM.get()));
        item.setDeltaMovement(Vec3.ZERO);
        item.setThrower(p);
        h.getLevel().addFreshEntity(item);
        int[] held = new int[1];
        boolean[] faced = new boolean[1];
        h.onEachTick(() -> {
            if (!item.isAlive()) return;
            if (k.doing() == TheFirst.Doing.STAND) faced[0] = true;
            if (faced[0]) held[0]++;
        });
        h.succeedWhen(() -> {
            h.assertTrue(!item.isAlive(), "the offering was never taken: at " + item.position() + ", the Wellkeeper " + k.doing());
            h.assertTrue(faced[0] && held[0] >= FirstDaysConfig.offeringHoldTicks() - 10, "it was held only " + held[0] + " ticks before the First");
            h.assertTrue(be.regard(p.getUUID(), h.getLevel().getGameTime()) == Regard.Tier.STRANGER, "one gift made a friend");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }
}
