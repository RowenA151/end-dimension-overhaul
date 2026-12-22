package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.CubeCompany;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.alive.WyrmRounds;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithManager;
import io.github.rowena151.endoverhaul.lith.LithPath;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** alive/ for the creatures that are like no other: Tear Cubes, Wyrms and Liths. Each test has its own batch: noises, dragons and players reach far. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class OddLifeGameTests {
    private static TearCube cube(GameTestHelper h, int size, double x, double z) {
        TearCube c = ModTearPond.TEAR_CUBE.get().create(h.getLevel());
        c.setSize(size, true);
        c.setPersistenceRequired();
        c.setMergeCooldown(100000); // two that can't be one
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        c.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(c);
        return c;
    }

    private static void sweep(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(h.absolutePos(new BlockPos(2, 2, 2))).inflate(24), e -> e instanceof TearCube || e instanceof Wyrm || e instanceof Lith).forEach(Entity::discard);
        MobLifeGameTests.clear(h);
    }

    private static ServerPlayer player(GameTestHelper h, Vec3 rel) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(rel);
        p.moveTo(at.x, at.y, at.z);
        return p;
    }

    private static Entity dragon(GameTestHelper h, double y) {
        for (int x = -2; x < 7; x++) for (int z = -2; z < 7; z++) for (int up = 8; up < y + 2; up++) h.setBlock(new BlockPos(x, up, z), Blocks.AIR);
        var d = EntityType.ENDER_DRAGON.create(h.getLevel());
        Vec3 up = h.absoluteVec(new Vec3(2.5, y, 2.5));
        d.moveTo(up.x, up.y, up.z);
        d.setNoAi(true);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    /**
     * Both have ticked a little: a pen can straddle a chunk border, and the far chunk starts to tick a second or more after
     * the near one. Without AI till then, neither has gone anywhere.
     */
    private static boolean ticking(Entity a, Entity b) {
        return a.tickCount >= 5 && b.tickCount >= 5;
    }

    @GameTest(template = "empty5", batch = "oddlife_cube_doze", timeoutTicks = 300)
    public static void aSleepingTearCubeSeesNobodyTillANoise(GameTestHelper h) {
        MobLifeGameTests.pen(h, 5);
        TearCube c = cube(h, 2, 2.5, 2.5);
        long[] slept = {-1};
        boolean[] woke = {false};
        h.onEachTick(() -> {
            if (c.isRemoved()) return;
            if (slept[0] < 0) {
                if (c.company().asleep()) slept[0] = h.getTick();
                else c.company().settle();
            } else if (h.getTick() == slept[0] + 5) {
                ServerPlayer p = player(h, new Vec3(2.5, 1, 6.5));
                p.setShiftKeyDown(true);
                c.setTarget(p);
                h.assertTrue(c.getTarget() == null, "it hunts in its sleep");
            } else if (h.getTick() == slept[0] + 40) {
                h.assertTrue(c.company().asleep(), "somebody sneaking four blocks off woke it: " + c.company().about());
                h.getLevel().players().forEach(p -> p.setShiftKeyDown(false));
            } else if (h.getTick() > slept[0] + 40) woke[0] |= !c.company().asleep();
        });
        h.succeedWhen(() -> {
            h.assertTrue(slept[0] >= 0, "it never slept: " + c.company().about());
            h.assertTrue(woke[0], "it slept on with somebody beside it");
            sweep(h);
        });
    }

    @GameTest(template = "empty5", batch = "oddlife_cube_greet", timeoutTicks = 500)
    public static void twoTearCubesKeepCompanyAndPart(GameTestHelper h) {
        MobLifeGameTests.pen(h, 4);
        TearCube a = cube(h, 2, 0.5, 0.5), b = cube(h, 2, 4.5, 4.5);
        boolean[] asked = {false}, met = {false};
        h.onEachTick(() -> {
            if (!asked[0] && !a.isRemoved() && ticking(a, b)) asked[0] = a.company().meet(b, CubeCompany.Way.PLAY);
            met[0] |= a.company().meeting() && b.company().meeting();
        });
        h.succeedWhen(() -> {
            h.assertTrue(met[0], "they never came together: " + a.company().about() + " / " + b.company().about());
            h.assertFalse(a.company().busy() || b.company().busy(), "they never parted");
            sweep(h);
        });
    }

    @GameTest(template = "empty5", batch = "oddlife_cube_ride", timeoutTicks = 700)
    public static void aSmallTearCubeRidesABigOneThatStillHops(GameTestHelper h) {
        MobLifeGameTests.pen(h, 5);
        MobLifeGameTests.roof(h, 5, Blocks.GLASS);
        TearCube small = cube(h, 1, -0.5, 2.5), big = cube(h, 4, 4.5, 2.5);
        long[] up = {-1};
        double[] hopped = {0, 0};
        h.onEachTick(() -> {
            if (small.isRemoved() || big.isRemoved()) return;
            if (up[0] < 0) {
                if (small.getVehicle() == big) {
                    up[0] = h.getTick();
                    hopped[0] = big.getY();
                } else small.company().meet(big, CubeCompany.Way.CLIMB);
            } else hopped[1] = Math.max(hopped[1], big.getY() - hopped[0]);
        });
        h.succeedWhen(() -> {
            h.assertTrue(up[0] >= 0, "it never got up: " + small.company().about() + " at " + h.relativeVec(small.position()) + ", the other at " + h.relativeVec(big.position()));
            h.assertTrue(hopped[1] > 0.3, "the big one stands rooted under it");
            if (small.isPassenger()) small.hurt(h.getLevel().damageSources().generic(), 0.1F);
            h.assertFalse(small.isPassenger(), "hurt, it stays up there");
            sweep(h);
        });
    }

    @GameTest(template = "empty5", batch = "oddlife_cube_dread", timeoutTicks = 200)
    public static void aTearCubeLiesFlatUnderADragon(GameTestHelper h) {
        MobLifeGameTests.pen(h, 4);
        TearCube c = cube(h, 2, 2.5, 2.5);
        Entity d = dragon(h, 14);
        h.succeedWhen(() -> {
            h.assertTrue(c.company().hiding() && c.getPose() == io.github.rowena151.endoverhaul.alive.Mind.DOZING, "it takes no notice: " + c.company().about());
            d.discard();
            sweep(h);
        });
    }

    // ---- Wyrms ----

    private static Wyrm wyrm(GameTestHelper h, Vec3 rel) {
        Wyrm w = ModWyrms.WYRM.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(rel);
        w.moveTo(at.x, at.y, at.z, 0, 0);
        w.setPersistenceRequired();
        h.getLevel().addFreshEntity(w);
        return w;
    }

    /** A Wyrm curled in a hollow at the middle of a pen. */
    private static Wyrm curled(GameTestHelper h) {
        MobLifeGameTests.pen(h, 6);
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) if (x != 2 || z != 2) h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
        Wyrm w = wyrm(h, new Vec3(2.5, 1, 2.5));
        w.curlUp(h.absolutePos(new BlockPos(2, 1, 2)), 4000);
        return w;
    }

    @GameTest(template = "empty5", batch = "oddlife_wyrm_wake", timeoutTicks = 200)
    public static void aCurledWyrmWatchesASneakerAndFliesFromAWalker(GameTestHelper h) {
        Wyrm w = curled(h);
        ServerPlayer p = player(h, new Vec3(2.5, 1, 5));
        p.setShiftKeyDown(true);
        boolean[] looked = {false};
        h.onEachTick(() -> {
            if (w.isRemoved()) return;
            looked[0] |= w.stirring();
            if (h.getTick() < 60) h.assertTrue(w.isCurled(), "somebody sneaking woke it");
            else {
                p.setShiftKeyDown(false);
                p.setKnownMovement(new Vec3(0, 0, -0.2));
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(h.getTick() > 60 && looked[0], "it never lifted its head");
            h.assertFalse(w.isCurled(), "it slept on with somebody walking up");
            sweep(h);
        });
    }

    @GameTest(template = "empty5", batch = "oddlife_wyrm_noise", timeoutTicks = 100)
    public static void aFarNoiseStirsACurledWyrmAndASecondWakesIt(GameTestHelper h) {
        Wyrm w = curled(h);
        Vec3 at = h.absoluteVec(new Vec3(8.5, 2, 8.5));
        h.runAfterDelay(10, () -> {
            Minds.hear(h.getLevel(), at, 14);
            h.assertTrue(w.stirring(), "it did not hear");
        });
        h.runAfterDelay(35, () -> {
            h.assertTrue(w.isCurled(), "one far noise drove it off");
            Minds.hear(h.getLevel(), at, 14);
            h.assertFalse(w.isCurled(), "it lies there still");
        });
        h.runAfterDelay(65, () -> {
            h.assertTrue(w.getHealth() == w.getMaxHealth(), "getting up out of its hollow hurt it");
            sweep(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "oddlife_wyrm_dance", timeoutTicks = 700)
    public static void twoWyrmsSpiralUpRoundEachOther(GameTestHelper h) {
        MobLifeGameTests.pen(h, 7);
        Wyrm a = wyrm(h, new Vec3(-1.5, 4, 2.5)), b = wyrm(h, new Vec3(6.5, 4, 2.5));
        a.setNoAi(true);
        b.setNoAi(true);
        double[] turned = {0, 0}, low = {0};
        boolean[] begun = {false};
        h.onEachTick(() -> {
            if (a.isRemoved() || b.isRemoved()) return;
            if (!begun[0]) {
                if (!ticking(a, b)) return;
                a.setNoAi(false);
                b.setNoAi(false);
                begun[0] = WyrmRounds.begin(a, b);
                low[0] = a.getY();
                return;
            }
            if (a.dance == null) return;
            Vec3 to = b.position().subtract(a.position());
            double now = Math.atan2(to.z, to.x);
            if (turned[1] != 0) turned[0] += Math.abs(net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(now - turned[1])));
            turned[1] = now;
            h.assertTrue(to.horizontalDistance() > 0.8, "they fly into each other");
        });
        h.succeedWhen(() -> {
            h.assertTrue(begun[0], "they would not");
            h.assertTrue(a.dance == null && b.dance == null, "still at it");
            h.assertTrue(turned[0] > 720, "they went only " + turned[0] + " degrees round");
            h.assertTrue(a.getY() > low[0] + 3, "they never rose");
            sweep(h);
        });
    }

    @GameTest(template = "empty5", batch = "oddlife_wyrm_alone", timeoutTicks = 400)
    public static void noWyrmDancesAlone(GameTestHelper h) {
        MobLifeGameTests.pen(h, 7);
        Wyrm a = wyrm(h, new Vec3(-1.5, 4, 2.5)), b = wyrm(h, new Vec3(6.5, 4, 2.5));
        b.welcoming = true;
        h.assertFalse(WyrmRounds.begin(a, b), "it danced with one that circles somebody");
        b.welcoming = false;
        a.setNoAi(true);
        b.setNoAi(true);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ticking(a, b), "their chunks don't tick yet"))
                .thenExecute(() -> {
                    a.setNoAi(false);
                    b.setNoAi(false);
                    h.assertTrue(WyrmRounds.begin(a, b), "they would not");
                })
                .thenExecuteAfter(10, () -> {
                    h.assertTrue(a.dance != null && a.dance == b.dance, "they stopped by themselves");
                    b.curlUp(b.blockPosition(), 4000);
                })
                .thenExecuteAfter(10, () -> {
                    h.assertTrue(a.dance == null && b.dance == null, "one still dances with a partner that lies curled up");
                    sweep(h);
                }).thenSucceed();
    }

    @GameTest(template = "empty5", batch = "oddlife_wyrm_welcome", timeoutTicks = 400)
    public static void aTendedWyrmCirclesWhoeverComesHome(GameTestHelper h) {
        MobLifeGameTests.pen(h, 6);
        Wyrm w = wyrm(h, new Vec3(2.5, 6, 2.5));
        w.setTended(h.absolutePos(new BlockPos(2, 1, 2)));
        ServerPlayer p = player(h, new Vec3(5.5, 1, 5.5));
        double[] turned = {0, 0};
        h.onEachTick(() -> {
            if (w.isRemoved()) return;
            Vec3 to = w.position().subtract(p.position());
            if (to.horizontalDistance() > 5 || to.y > 3) return;
            double now = Math.atan2(to.z, to.x);
            if (turned[1] != 0) turned[0] += Math.abs(net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(now - turned[1])));
            turned[1] = now;
        });
        h.succeedWhen(() -> {
            h.assertTrue(turned[0] > 300, "it went only " + turned[0] + " degrees round them");
            sweep(h);
        });
    }

    // ---- Liths ----

    /** A Lith {@code ticks} before it leaves end A of a lane along x, {@code dz} aside. */
    private static Lith lith(GameTestHelper h, double dz, int ticks) {
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).add(h.absoluteVec(new Vec3(2.5, 3, 2.5 + dz)), h.absoluteVec(new Vec3(22.5, 3, 2.5 + dz)), LithVariant.BARE,
                (float) EndOverhaulConfig.lithHealth(), h.getLevel().getGameTime() - Lith.GROW_TICKS);
        lane.held = h.getLevel().getGameTime() - EndOverhaulConfig.lithPause() + ticks;
        Lith l = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        h.assertTrue(l != null, "no Lith was put down");
        return l;
    }

    private static boolean docked(GameTestHelper h, Lith l) {
        return Lith.state(LithLanes.get(h.getLevel()).lane(l.laneId()), h.getLevel().getGameTime()).dock() != LithPath.Dock.NONE;
    }

    @GameTest(template = "empty5", batch = "oddlife_lith_wait", timeoutTicks = 200)
    public static void aLithWaitsForARunnerAndForNobodyElse(GameTestHelper h) {
        MobLifeGameTests.pen(h, 9);
        Lith l = lith(h, 0, 20);
        ServerPlayer p = player(h, new Vec3(-6.5, 3, 2.5));
        h.onEachTick(() -> {
            if (!l.isRemoved()) p.setKnownMovement(h.getTick() < 60 ? new Vec3(0.25, 0, 0) : Vec3.ZERO);
        });
        h.runAfterDelay(58, () -> h.assertTrue(docked(h, l) && l.manners().waited() > 20, "it left them behind, waited " + l.manners().waited()));
        h.runAfterDelay(100, () -> {
            h.assertFalse(docked(h, l), "it waits for somebody who stopped coming");
            sweep(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "oddlife_lith_dead", timeoutTicks = 300)
    public static void anEmptyLithPlaysDeadUnderADragon(GameTestHelper h) {
        MobLifeGameTests.pen(h, 6);
        Lith l = lith(h, 0, -40);
        Entity d = dragon(h, 18);
        Vec3[] at = {null};
        h.succeedWhen(() -> {
            if (at[0] == null) {
                h.assertTrue(l.mode() == Lith.STILL, "it drifts on under it");
                at[0] = l.position();
                d.discard();
                h.fail("waiting");
            }
            h.assertTrue(l.mode() == Lith.DRIFTING, "it never came to life again");
            h.assertTrue(l.position().distanceTo(at[0]) < 0.6, "it moved while it lay still, or jumped after: " + l.position().distanceTo(at[0]));
            sweep(h);
        });
    }

    @GameTest(template = "empty5", batch = "oddlife_lith_greet")
    public static void twoLithsGreetOnce(GameTestHelper h) {
        MobLifeGameTests.pen(h, 6);
        Lith a = lith(h, -4, -20), b = lith(h, 4, -20);
        a.manners().sociable();
        b.manners().sociable();
        h.assertTrue(a.manners().greet(b), "they would not");
        h.assertFalse(b.manners().greet(a), "they greet again at once");
        h.assertTrue(MobLifeConfig.lithGreetRange() > 8, "they would never see each other");
        sweep(h);
        h.succeed();
    }
}
