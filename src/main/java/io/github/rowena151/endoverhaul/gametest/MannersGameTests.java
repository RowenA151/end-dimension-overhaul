package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Manners;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHollow;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The small moments of those that keep no herd ({@link Manners}). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class MannersGameTests {
    private MannersGameTests() {}

    private static final String BATCH = "manners";

    private static void floor(GameTestHelper h) {
        for (int x = 0; x <= 26; x++) for (int z = 0; z <= 16; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
    }

    private static <T extends Mob & Manners.Mannered> T one(GameTestHelper h, EntityType<T> type, int x, int z) {
        T m = h.spawn(type, new BlockPos(x, 2, z));
        m.setPersistenceRequired();
        return m;
    }

    private static void shows(GameTestHelper h, Manners.Mannered who, String moment) {
        h.assertTrue(moment.equals(who.manners().shown()), who + " shows " + who.manners().shown() + ", not " + moment);
    }

    /** In creative, so that nothing turns on them. */
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.CREATIVE);
        put(h, p, x, z);
        return p;
    }

    private static void put(GameTestHelper h, ServerPlayer p, double x, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, 2, z));
        p.moveTo(at.x, at.y, at.z);
        p.setOnGround(true);
    }

    /** A noise: the Custodian cracks round to it and holds; a Shellward at its post stirs, and sleeps on. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 100)
    public static void aNoiseIsHeard(GameTestHelper h) {
        floor(h);
        var c = one(h, ModCustodian.CUSTODIAN.get(), 5, 8);
        Shellward s = one(h, ModKeeperCompanions.SHELLWARD.get(), 12, 8);
        c.goalSelector.removeAllGoals(g -> !(g instanceof Manners.Hold)); // on a stroll it would let the noise pass
        h.runAfterDelay(25, () -> {
            int heard = Minds.hear(h.getLevel(), h.absoluteVec(new Vec3(8.5, 2, 4.5)), 12);
            h.assertTrue(heard >= 2, "only " + heard + " of them heard: " + c + " aged " + c.tickCount + " shows " + c.manners().shown() + ", " + s + " aged " + s.tickCount + " shows " + s.manners().shown());
        });
        h.runAfterDelay(34, () -> {
            shows(h, c, "perk");
            h.assertTrue(c.manners().holding(), "the Custodian walks on");
            shows(h, s, "stir");
            h.assertTrue(!s.isAwake(), "the Shellward woke");
            h.succeed();
        });
    }

    /** A Hollow still knows the First, and is known. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 400)
    public static void aHollowAndAFirstGreet(GameTestHelper h) {
        floor(h);
        var f = one(h, ModFirst.THE_FIRST.get(), 6, 8);
        var o = one(h, ModHollow.HOLLOW.get(), 9, 8);
        // the First does not stroll off, and either may have something of its own to end first
        f.goalSelector.removeAllGoals(g -> !(g instanceof Manners.Hold));
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(o.manners().greet(h.getLevel()), "nobody to greet"))
                .thenIdle(20)
                .thenExecute(() -> {
                    shows(h, o, "greet");
                    shows(h, f, "greet");
                })
                .thenSucceed();
    }

    /** One that is walking goes on: a moment would be dropped on screen, and it would only stop for nothing. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 200)
    public static void oneOnItsWayIsNotStopped(GameTestHelper h) {
        floor(h);
        Shellward s = one(h, ModKeeperCompanions.SHELLWARD.get(), 3, 8);
        s.wake(null);
        s.goalSelector.removeAllGoals(g -> !(g instanceof Manners.Hold));
        Vec3 to = h.absoluteVec(new Vec3(22.5, 2, 8.5));
        h.runAfterDelay(20, () -> s.getNavigation().moveTo(to.x, to.y, to.z, 1));
        h.runAfterDelay(50, () -> {
            h.assertTrue(s.getNavigation().isInProgress(), "it does not walk");
            h.assertTrue(!s.manners().hear(s.position()), "it stops for a noise in mid-stride");
            h.succeed();
        });
    }

    /** The Peeled starts at whoever walks up, not at one who sneaks, and looks up at a dragon that goes over. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 160)
    public static void aPeeledStartsAndLooksUp(GameTestHelper h) {
        floor(h);
        for (int x = 0; x < 15; x++) for (int z = 0; z < 17; z++) for (int y = 6; y < 27; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR); // nothing between it and the sky
        var m = one(h, ModPeeled.PEELED.get(), 6, 8);
        m.goalSelector.removeAllGoals(g -> !(g instanceof Manners.Hold));
        ServerPlayer p = player(h, 24.5, 8.5);
        p.setYRot(-90); // its back to it: no staring
        p.setShiftKeyDown(true);
        h.runAfterDelay(20, () -> put(h, p, 12.5, 8.5));
        h.runAfterDelay(45, () -> {
            h.assertTrue(m.manners().shown() == null, "it started at one who sneaks: " + m.manners().shown());
            p.setShiftKeyDown(false);
        });
        h.runAfterDelay(65, () -> shows(h, m, "perk"));
        Mob dragon = EntityType.ENDER_DRAGON.create(h.getLevel());
        h.runAfterDelay(90, () -> {
            Vec3 at = h.absoluteVec(new Vec3(8, 14, 8));
            dragon.moveTo(at.x, at.y, at.z);
            dragon.setNoAi(true);
            h.getLevel().addFreshEntity(dragon);
        });
        h.runAfterDelay(115, () -> {
            dragon.discard();
            shows(h, m, "look_up");
            p.discard();
            h.succeed();
        });
    }

    /** Shut at its post, a Shellward peeks at whoever has their back to it; looked at, the lid drops, and it stays shut a while. */
    @GameTest(template = "empty27", batch = BATCH, timeoutTicks = 900)
    public static void aShellwardPeeksBehindYourBack(GameTestHelper h) {
        floor(h);
        Shellward s = one(h, ModKeeperCompanions.SHELLWARD.get(), 4, 8);
        s.setYRot(-90);
        s.setYBodyRot(-90);
        s.setYHeadRot(-90);
        ServerPlayer p = player(h, 15.5, 12.5); // to its side: the box must not turn after them
        boolean[] watching = {true};
        h.onEachTick(() -> {
            p.setYRot(watching[0] ? 110 : -70);
            p.setYHeadRot(p.getYRot());
            p.setXRot(watching[0] ? 5 : 0);
        });
        h.startSequence()
                .thenExecuteFor(200, () -> h.assertFalse(s.peeking(), "it peeks at one who looks at it"))
                .thenExecute(() -> watching[0] = false)
                .thenWaitUntil(() -> h.assertTrue(s.peeking(), "it doesn't peek"))
                .thenIdle(30)
                .thenExecute(() -> {
                    h.assertTrue(s.peeking() && !s.isAwake(), "it gave up by itself, or woke");
                    watching[0] = true;
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    h.assertFalse(s.peeking(), "caught, it goes on");
                    watching[0] = false;
                })
                .thenExecuteFor(150, () -> h.assertFalse(s.peeking(), "just caught, it peeks again"))
                .thenExecute(() -> {
                    h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(s.yBodyRot + 90)) < 1, "it turned round at its post, to " + s.yBodyRot);
                    p.discard();
                })
                .thenSucceed();
    }
}
