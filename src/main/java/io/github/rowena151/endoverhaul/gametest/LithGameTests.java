package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithManager;
import io.github.rowena151.endoverhaul.lith.LithPath;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class LithGameTests {
    /** A short lane across the test area, its Lith put down halfway across heading for end B. */
    private static LithLanes.Lane lane(GameTestHelper h) {
        Vec3 a = h.absoluteVec(new Vec3(0.5, 3, 2.5)), b = h.absoluteVec(new Vec3(4.5, 3, 2.5));
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).add(a, b, LithVariant.BARE, (float) EndOverhaulConfig.lithHealth(), h.getLevel().getGameTime() - Lith.GROW_TICKS);
        long now = h.getLevel().getGameTime();
        lane.held = now - LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 0.5, true);
        return lane;
    }

    private static ServerPlayer survivor(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    @GameTest(template = "empty5")
    public static void aLithIsWhereItsLaneSaysAndCarriesTwo(GameTestHelper h) {
        LithLanes.Lane lane = lane(h);
        Lith lith = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        h.assertTrue(lith != null, "no Lith was put down");
        h.assertTrue(lith.position().distanceTo(lane.point(0.5)) < 0.01, "the Lith is at " + lith.position() + ", not halfway");
        ServerPlayer p = survivor(h), q = survivor(h), r = survivor(h);
        p.interactOn(lith, InteractionHand.MAIN_HAND);
        q.interactOn(lith, InteractionHand.MAIN_HAND);
        r.interactOn(lith, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == lith && q.getVehicle() == lith, "two riders did not get on");
        h.assertTrue(r.getVehicle() == null, "a third rider got on");
        h.assertTrue(lith.getControllingPassenger() == null, "a rider steers the Lith");
        p.stopRiding();
        q.stopRiding();
        lith.discard();
        h.succeed();
    }

    /** Its swimming clips would throw about whoever is on its back, so it only swims with nobody there. */
    @GameTest(template = "empty5")
    public static void aLithKnowsWhenItIsLaden(GameTestHelper h) {
        LithLanes.Lane lane = lane(h);
        Lith bare = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        h.assertFalse(bare.laden(), "an empty Lith thinks it is laden");
        ServerPlayer p = survivor(h);
        p.startRiding(bare, true);
        h.assertTrue(bare.laden(), "it did not feel its rider");
        p.stopRiding();
        p.discard();
        bare.discard();
        Lith lith = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        var pig = net.minecraft.world.entity.EntityType.PIG.create(h.getLevel());
        pig.moveTo(lith.getX() + 1, lith.getBoundingBox().maxY, lith.getZ());
        h.getLevel().addFreshEntity(pig);
        h.assertTrue(lith.laden(), "it did not feel what stands on it");
        pig.discard();
        lith.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void killCommandDamageKillsADyingLith(GameTestHelper h) {
        LithLanes.Lane lane = lane(h);
        Lith lith = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        ServerPlayer p = survivor(h);
        p.startRiding(lith, true);
        lith.hurt(h.getLevel().damageSources().generic(), 100000.0F);
        h.assertTrue(lane.dying, "it did not start limping");
        lith.kill();
        h.assertTrue(!lith.isAlive(), "/kill did not kill a limping Lith");
        h.assertTrue(p.getVehicle() == null, "its rider is still aboard");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void onlyAPickaxeHurtsALithProperly(GameTestHelper h) {
        Lith lith = LithManager.spawn(h.getLevel(), lane(h), h.getLevel().getGameTime(), false);
        ServerPlayer p = survivor(h);
        float full = lith.getHealth();
        lith.hurt(h.getLevel().damageSources().playerAttack(p), 10.0F);
        float afterFist = lith.getHealth();
        h.assertTrue(Math.abs(full - afterFist - 10.0F * (float) EndOverhaulConfig.lithOtherDamage()) < 0.6F,
                "a bare hand took " + (full - afterFist) + " off");
        lith.invulnerableTime = 0;
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        lith.hurt(h.getLevel().damageSources().playerAttack(p), 10.0F);
        h.assertTrue(afterFist - lith.getHealth() > 5.0F, "a pickaxe took only " + (afterFist - lith.getHealth()) + " off");
        lith.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 300)
    public static void aLithBroughtDownMidGapCarriesItsRiderToTheNearerEndBeforeItCrumbles(GameTestHelper h) {
        LithLanes.Lane lane = lane(h);
        Lith lith = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        ServerPlayer p = survivor(h);
        p.startRiding(lith, true);
        lith.hurt(h.getLevel().damageSources().generic(), 100000.0F);
        h.assertTrue(lith.isAlive() && lane.dying, "a Lith brought down mid-gap with a rider died on the spot");
        h.assertTrue(p.getVehicle() == lith, "the rider was dropped");
        h.succeedWhen(() -> {
            h.assertTrue(!lith.isAlive(), "the Lith is still limping");
            h.assertTrue(lane.regrowAt > 0 && !lane.dying, "the lane does not wait to grow a new Lith");
            h.assertTrue(p.getVehicle() == null, "the rider still rides a crumbled Lith");
            double h2 = lith.getBbHeight();
            h.assertTrue(p.position().distanceTo(lane.shore(false, h2)) < 0.5 || p.position().distanceTo(lane.shore(true, h2)) < 0.5,
                    "the rider was not set on a shore: " + p.position());
        });
    }

    // ---- Moorings ----

    /** A Mooring (Lodestone in Worn End Stone) at relative (x, 1, z). */
    private static net.minecraft.core.BlockPos mooring(GameTestHelper h, int x, int z) {
        var m = new net.minecraft.core.BlockPos(x, 1, z);
        h.setBlock(m, net.minecraft.world.level.block.Blocks.LODESTONE);
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
            h.setBlock(m.relative(d), io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get());
        return h.absolutePos(m);
    }

    private static ItemStack compassTo(GameTestHelper h, net.minecraft.core.BlockPos m) {
        ItemStack c = new ItemStack(Items.COMPASS);
        c.set(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER, new net.minecraft.world.item.component.LodestoneTracker(
                java.util.Optional.of(net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), m)), true));
        return c;
    }

    /** Docks the lane's Lith at end A (or B), at the start of its wait. */
    private static void dockAt(GameTestHelper h, LithLanes.Lane lane, boolean b) {
        // Clock 0 is the start of the wait at A; clockFor(1, toward B) the start of the wait at B.
        lane.held = h.getLevel().getGameTime() - (b ? LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 1, true) : 0);
    }

    /**
     * The compass test reaches 22 blocks past its own template, into the grid slots other tests use. Game-test batches
     * reuse the same grid positions, run in hash order (so adding any test reshuffles them), and tests leave their
     * lanes in the level's lane registry; a leftover lane end beside the new dock reads as "taken". So this test runs
     * alone in its batch and starts from an empty registry.
     */
    @BeforeBatch(batch = "lith_mooring_far")
    public static void clearLeftoverLanes(ServerLevel level) {
        LithLanes lanes = LithLanes.get(level);
        for (LithLanes.Lane l : java.util.List.copyOf(lanes.all())) lanes.removeLane(l.id);
    }

    @GameTest(template = "empty5", batch = "lith_mooring_far")
    public static void aLodestoneCompassPointsADockedLithAtAMooring(GameTestHelper h) {
        // Above the test's barrier ceiling, so the way to the Mooring is open air.
        Vec3 a0 = h.absoluteVec(new Vec3(0.5, 8, 2.5)), b0 = h.absoluteVec(new Vec3(4.5, 8, 2.5));
        LithLanes.Lane lane = LithLanes.get(h.getLevel()).add(a0, b0, LithVariant.BARE, (float) EndOverhaulConfig.lithHealth(), h.getLevel().getGameTime() - Lith.GROW_TICKS);
        dockAt(h, lane, false);
        Lith lith = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        var m = h.absolutePos(new net.minecraft.core.BlockPos(22, 10, 2)); // far enough off for a real lane
        h.getLevel().setBlockAndUpdate(m, net.minecraft.world.level.block.Blocks.LODESTONE.defaultBlockState());
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
            h.getLevel().setBlockAndUpdate(m.relative(d), io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState());
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, compassTo(h, m));
        Vec3 keptA = lane.a;
        String said = io.github.rowena151.endoverhaul.lith.LithMoorings.retarget(h.getLevel(), lith, lane, m, p);
        h.assertTrue("retargeted".equals(said), "the compass was refused: " + said);
        h.assertTrue(lane.mooringB == m.asLong(), "the lane's far end was not moored at " + m.toShortString());
        h.assertTrue(lane.a.equals(keptA), "the end the Lith was docked at moved");
        h.assertTrue(new Vec3(lane.b.x, m.getY(), lane.b.z).distanceTo(Vec3.atCenterOf(m)) < 6, "the new dock is " + lane.b + ", far from the Mooring");
        h.assertTrue(Lith.state(lane, h.getLevel().getGameTime()).dock() == LithPath.Dock.A, "the Lith left its dock when redrawn");
        lith.discard();
        LithLanes.get(h.getLevel()).removeLane(lane.id);
        // Leave nothing outside the test area.
        h.getLevel().setBlockAndUpdate(m, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
            h.getLevel().setBlockAndUpdate(m.relative(d), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "lith_mooring")
    public static void aBellNearAMooringCallsItsLithFromTheFarEnd(GameTestHelper h) {
        LithLanes.Lane lane = lane(h);
        var m = mooring(h, 2, 2);
        lane.mooringB = m.asLong();
        dockAt(h, lane, false); // waiting at A, the far end from the bell
        var bell = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
        h.getLevel().setBlockAndUpdate(bell, net.minecraft.world.level.block.Blocks.BELL.defaultBlockState());
        // What ringing it posts (the game-event hook only listens in the End, so it is called here directly).
        io.github.rowena151.endoverhaul.lith.LithMoorings.call(h.getLevel(), bell);
        h.assertTrue(Boolean.TRUE.equals(lane.calledToB), "the bell did not call the Lith");
        io.github.rowena151.endoverhaul.lith.LithMoorings.tickLanes(h.getLevel());
        LithPath.At st = Lith.state(lane, h.getLevel().getGameTime());
        h.assertTrue(st.dock() == LithPath.Dock.NONE && st.towardB(), "a called Lith did not leave for the bell's end: " + st);
        lane.mooringB = 0;
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "lith_mooring")
    public static void aLithMustBeDockedToBeRetargeted(GameTestHelper h) {
        LithLanes.Lane lane = lane(h); // halfway across
        Lith lith = LithManager.spawn(h.getLevel(), lane, h.getLevel().getGameTime(), false);
        var m = mooring(h, 2, 2);
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, compassTo(h, m));
        Vec3 b = lane.b;
        String said = io.github.rowena151.endoverhaul.lith.LithMoorings.retarget(h.getLevel(), lith, lane, m, p);
        h.assertTrue("not_docked".equals(said), "a Lith mid-gap was not refused for being mid-gap: " + said);
        h.assertTrue(lane.b.equals(b) && lane.mooringB == 0, "a Lith mid-gap was retargeted");
        // Using the compass on it does not mount it either.
        p.interactOn(lith, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == null, "using a linked compass on a Lith mounted it");
        lith.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "lith_mooring")
    public static void aPoweredMooringHoldsItsLithAndItsFrameReadsDocked(GameTestHelper h) {
        LithLanes.Lane lane = lane(h);
        var m = mooring(h, 2, 2);
        lane.mooringA = m.asLong();
        dockAt(h, lane, false);
        var frame = m.relative(net.minecraft.core.Direction.NORTH);
        // (The frame's comparator output reads this, in the End only.)
        h.assertTrue(io.github.rowena151.endoverhaul.lith.LithMoorings.docked(h.getLevel(), m), "the Mooring does not read docked");
        h.assertTrue(io.github.rowena151.endoverhaul.lith.LithMoorings.lodestonesBeside(h.getLevel(), frame).contains(m), "the frame block does not find its Mooring");
        h.getLevel().setBlockAndUpdate(m.above(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
        long held = lane.held;
        io.github.rowena151.endoverhaul.lith.LithMoorings.tickLanes(h.getLevel());
        h.assertTrue(lane.held == held + 1, "a powered Mooring did not hold its Lith");
        h.getLevel().setBlockAndUpdate(m.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        io.github.rowena151.endoverhaul.lith.LithMoorings.tickLanes(h.getLevel());
        h.assertTrue(lane.held == held + 1, "an unpowered Mooring held its Lith");
        // Halfway across, the frame reads 0.
        lane.held = h.getLevel().getGameTime() - LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 0.5, true);
        h.assertFalse(io.github.rowena151.endoverhaul.lith.LithMoorings.docked(h.getLevel(), m), "the Mooring reads docked while the Lith is away");
        lane.mooringA = 0;
        h.succeed();
    }
}
