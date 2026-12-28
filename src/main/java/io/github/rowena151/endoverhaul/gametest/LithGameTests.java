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

    /** The Lith goes on without who leaves the game, so they are saved on the shore: two riders, and one standing on its back. */
    @GameTest(template = "empty5", batch = "lith_mooring")
    public static void whoLeavesTheGameOnALithWaitsOnTheShore(GameTestHelper h) {
        LithLanes.Lane lane = lane(h); // halfway across
        long now = h.getLevel().getGameTime();
        Lith lith = LithManager.spawn(h.getLevel(), lane, now, false);
        ServerPlayer one = survivor(h), two = survivor(h), stands = survivor(h);
        one.startRiding(lith, true);
        LithManager.ashore(one);
        h.assertTrue(one.getVehicle() == lith, "a lone rider is saved with the Lith");
        two.startRiding(lith, true);
        stands.moveTo(lith.getX(), lith.getY() + lith.getBbHeight(), lith.getZ());
        Vec3 shore = Lith.shoreNearer(lane, lith.position(), now);
        for (ServerPlayer p : java.util.List.of(two, stands)) {
            LithManager.ashore(p);
            h.assertTrue(p.getVehicle() == null && p.position().distanceTo(shore) < 0.1, (p == two ? "the second rider" : "the one standing") + " is saved at " + p.position() + ", the shore is " + shore);
        }
        h.assertTrue(one.getVehicle() == lith, "the other rider fell off");
        lith.discard();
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

    // ---- a Lith of one's own ----

    private static void mooringAt(ServerLevel level, net.minecraft.core.BlockPos m, boolean build) {
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        level.setBlockAndUpdate(m, build ? net.minecraft.world.level.block.Blocks.LODESTONE.defaultBlockState() : air);
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL)
            level.setBlockAndUpdate(m.relative(d), build ? io.github.rowena151.endoverhaul.registry.ModLith.WORN_END_STONE.get().defaultBlockState() : air);
        level.setBlockAndUpdate(m.below(), build ? net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK.defaultBlockState() : air);
        if (build) LithLanes.get(level).addMooring(m, null);
        else LithLanes.get(level).removeMooring(m);
    }

    @BeforeBatch(batch = "lith_mooring_grown")
    public static void clearLeftoverLanesForTheGrown(ServerLevel level) {
        clearLeftoverLanes(level);
    }

    /** Dragon's Breath on a Mooring outside the End: a small Lith on a lane to the other one, that breath makes grow and a brush cleans once. */
    @GameTest(template = "empty5", batch = "lith_mooring_grown")
    public static void dragonsBreathOnAMooringGrowsALithToTheNextOne(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        LithLanes lanes = LithLanes.get(level);
        var m = h.absolutePos(new net.minecraft.core.BlockPos(2, 14, 2)); // over its own plot: only there are the chunks sure to stay loaded, and the Lith found by its id
        var far = m.offset(28, 2, 0);
        // It stands outside the test's structure: in a chunk still hidden from searches the crumbling Lith was not found.
        TestChunks.force(h, new net.minecraft.world.phys.AABB(m).minmax(new net.minecraft.world.phys.AABB(far)).inflate(8));
        mooringAt(level, m, true);
        ServerPlayer p = survivor(h), q = survivor(h), r = survivor(h);
        LithLanes.Lane lane = null;
        Lith lith = null;
        try {
            String said = io.github.rowena151.endoverhaul.lith.LithMoorings.wake(level, m, p);
            h.assertTrue("alone".equals(said), "one Mooring alone: " + said);
            mooringAt(level, far, true);
            // A ford two blocks deep all the way across: it says so, and not that the two are too near or too far.
            ServerPlayer wader = survivor(h);
            for (int i = 2; i <= 25; i++) for (int y = -2; y <= 0; y++)
                level.setBlock(m.offset(i, y, 0), (y == -2 ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.WATER).defaultBlockState(), 2);
            said = io.github.rowena151.endoverhaul.lith.LithMoorings.wake(level, m, wader);
            level.getServer().getPlayerList().remove(wader);
            for (int i = 2; i <= 25; i++) for (int y = -2; y <= 0; y++)
                level.setBlock(m.offset(i, y, 0), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            h.assertTrue("too_shallow".equals(said), "over a ford: " + said);
            level.setBlockAndUpdate(m.offset(14, 0, 0), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            said = io.github.rowena151.endoverhaul.lith.LithMoorings.wake(level, m, q);
            level.setBlockAndUpdate(m.offset(14, 0, 0), net.minecraft.world.level.block.Blocks.ICE.defaultBlockState()); // the frost on a lake is no rock
            h.assertTrue("blocked".equals(said), "with a rock in the way: " + said);
            said = io.github.rowena151.endoverhaul.lith.LithMoorings.wake(level, m, r);
            level.setBlockAndUpdate(m.offset(14, 0, 0), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            h.assertTrue("woken".equals(said), "no Lith grew: " + said);
            lane = lanes.all().stream().filter(l -> l.mooringA == m.asLong()).findFirst().orElse(null);
            h.assertTrue(lane != null && lane.mooringB == far.asLong() && lane.placed && lane.variant == LithVariant.SHELF, "its lane is wrong");
            h.assertTrue(Lith.state(lane, level.getGameTime()).dock() == LithPath.Dock.A && lane.a.x < lane.b.x && lane.length() > 8, "it is not docked at the Mooring that was fed");
            h.assertTrue("taken".equals(io.github.rowena151.endoverhaul.lith.LithMoorings.wake(level, far, p)), "a second Lith grew at the same Mooring");
            lith = LithManager.spawn(level, lane, level.getGameTime(), false);
            h.assertTrue(lith != null && lith.growth() < 0.4F, "it did not start small");
            double back = lith.getY() + lith.getBbHeight(), shore = lane.shore(false, 2).y;
            h.assertTrue(Math.abs(back - shore) < 0.05, "a small one's back is " + (shore - back) + " under the shore");
            for (int i = 0; i < 5 && lith.growth() < 1; i++) {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DRAGON_BREATH));
                p.interactOn(lith, InteractionHand.MAIN_HAND);
                h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "it took no breath");
            }
            h.assertTrue(lith.growth() == 1, "four bottles of breath did not grow it up");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BRUSH));
            p.interactOn(lith, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getVehicle() == null && p.getMainHandItem().getDamageValue() > 0 && lane.brushAt > level.getGameTime(), "the brush did nothing");
            h.assertFalse(lith.brush(level, lane), "it could be brushed twice");
            lith.kill();
            said = io.github.rowena151.endoverhaul.lith.LithMoorings.wake(level, m, p);
            h.assertTrue("dying".equals(said), "breath was spent on a Lith still crumbling: " + said + ", in the world: " + (level.getEntity(lith.getUUID()) == lith) + ", removed: " + lith.isRemoved() + ", its lane's: " + lane.entity);
            lith.discard();
            h.assertTrue("woken".equals(io.github.rowena151.endoverhaul.lith.LithMoorings.wake(level, m, p)) && lane.alive(), "breath did not bring it back");
            // A roof over the shore and a tree on it are not the shore.
            lanes.removeLane(lane.id);
            for (int i = 3; i <= 6; i++) level.setBlockAndUpdate(m.offset(i, 2, 0), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
            for (int i = 2; i <= 6; i++) level.setBlockAndUpdate(m.offset(i, 0, 0), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            ServerPlayer roofer = survivor(h);
            said = io.github.rowena151.endoverhaul.lith.LithMoorings.wake(level, m, roofer);
            level.getServer().getPlayerList().remove(roofer);
            for (int i = 2; i <= 6; i++) for (int y = 0; y <= 2; y += 2) level.setBlockAndUpdate(m.offset(i, y, 0), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            lane = lanes.all().stream().filter(l -> l.mooringA == m.asLong()).findFirst().orElse(null);
            h.assertTrue("woken".equals(said) && lane.a.y < m.getY(), "under a roof it docks at " + (lane == null ? said : lane.a));
        } finally {
            if (lith != null) lith.discard();
            if (lane != null) lanes.removeLane(lane.id);
            mooringAt(level, m, false);
            mooringAt(level, far, false);
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(m).inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
            for (ServerPlayer x : new ServerPlayer[] {p, q, r}) level.getServer().getPlayerList().remove(x);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "lith_mooring")
    public static void everyLithHasSomethingToBrushOff(GameTestHelper h) {
        for (LithVariant v : LithVariant.values()) {
            var table = h.getLevel().getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    EndOverhaul.id("gameplay/lith_brushing/" + v.id())));
            h.assertTrue(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "nothing to brush off a " + v.id() + " Lith");
        }
        h.succeed();
    }
}
