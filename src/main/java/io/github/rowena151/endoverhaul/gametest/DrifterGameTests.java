package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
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
public class DrifterGameTests {
    /** A glass-walled pool of void tears, 3 by 3, from y 1 to 3: its surface is near relative y 3.9. Nothing spills. */
    private static void pool(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                for (int y = 1; y <= 4; y++) {
                    boolean wall = x == 0 || z == 0 || x == 4 || z == 4;
                    h.setBlock(new BlockPos(x, y, z), wall ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState()
                            : y <= 3 ? ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }
    }

    private static VoidDrifter drifter(GameTestHelper h, boolean large, double y) {
        VoidDrifter d = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        d.setLarge(large);
        Vec3 at = h.absoluteVec(new Vec3(2.5, y, 2.5));
        d.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    private static ServerPlayer survivor(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aDrifterFloatsAtTheTearsSurface(GameTestHelper h) {
        pool(h);
        // A small one: a large Drifter (4 blocks wide) does not fit this 3 by 3 pool. Same float code, its own draft.
        VoidDrifter d = drifter(h, false, 1.2); // with its AI: a NoAI mob does not move at all
        d.setPersistenceRequired(); // a wild one despawns at once when another test's mock player stands far off
        h.succeedWhen(() -> {
            double surface = d.tearsSurface();
            h.assertTrue(!Double.isNaN(surface), "the Drifter is off the tears");
            h.assertTrue(Math.abs(d.getY() - (surface - 1.2)) < 0.2, "a small Drifter sits at " + d.getY() + ", the surface is " + surface);
            d.discard();
        });
    }

    @GameTest(template = "empty5")
    public static void aLargeDrifterIsRiddenLikeAHorseAndUrgedOnWithChorusOnAStick(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, true, 3.5);
        d.setNoAi(true);
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 1, 0));
        p.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == d, "an empty hand did not mount the large Drifter");
        h.assertTrue(d.getControllingPassenger() == p, "the rider does not steer with an empty hand");
        h.assertTrue(d.canSprint(), "a rider cannot sprint on a large Drifter");
        h.assertTrue(d.canJump(), "a large Drifter in the tears cannot leap");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModDrifters.CHORUS_FRUIT_ON_A_STICK.get()));
        ItemStack stick = p.getMainHandItem();
        ModDrifters.CHORUS_FRUIT_ON_A_STICK.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(stick.getDamageValue() == 1, "urging it on cost " + stick.getDamageValue() + " durability, not 1");
        h.assertFalse(d.boost(), "a Drifter boosted while already boosting");
        p.stopRiding();
        h.assertTrue(d.isPersistenceRequired(), "a ridden Drifter is still ethereal");
        d.discard();
        h.succeed();
    }

    /** A floor of End Stone at relative y 1. */
    private static void slab(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState());
    }

    private static ServerPlayer rider(GameTestHelper h, VoidDrifter d) {
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 1, 0));
        p.startRiding(d, true);
        return p;
    }

    /** Rowen, 2026-12-22: stuck on blocks it moves off them very slowly, like a boat on land, with its rider still aboard. */
    @GameTest(template = "empty5")
    public static void aDrifterOnBlocksCreepsWithItsRiderAboard(GameTestHelper h) {
        slab(h);
        VoidDrifter d = drifter(h, true, 2.0);
        d.setNoAi(true);
        ServerPlayer p = rider(h, d);
        d.setSpeed(0.2F);
        double creep = io.github.rowena151.endoverhaul.config.GravityConfig.drifterCreepSpeed();
        for (int i = 0; i < 20; i++) d.steer(Vec3.ZERO);
        h.assertTrue(d.onGround(), "it is not resting on the blocks");
        double z0 = d.getZ();
        for (int i = 0; i < 20; i++) d.steer(new Vec3(0, 0, 1));
        double went = d.getZ() - z0;
        h.assertTrue(went > creep * 5 && went <= creep * 21, "in a second on blocks it went " + went);
        h.assertTrue(p.getVehicle() == d, "its rider was put off");
        p.stopRiding();
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "drifter_edge")
    public static void aDrifterLeftOnBlocksHeadsForTheNearestEdge(GameTestHelper h) {
        // A slab well off the ground, walled on every side but the west (the walls stand where the test's own barriers would).
        for (int x = -1; x <= 5; x++)
            for (int z = -1; z <= 5; z++) {
                boolean rim = x == -1 || z == -1 || x == 5 || z == 5, west = x == -1 && z > -1 && z < 5;
                if (!rim) h.setBlock(new BlockPos(x, 5, z), net.minecraft.world.level.block.Blocks.END_STONE);
                for (int y = west ? 1 : 6; y <= 8 && rim; y++)
                    h.setBlock(new BlockPos(x, y, z), west ? net.minecraft.world.level.block.Blocks.AIR : net.minecraft.world.level.block.Blocks.END_STONE);
            }
        for (int x = -7; x <= -2; x++) for (int z = 0; z < 5; z++) for (int y = 1; y <= 8; y++) h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(new BlockPos(2, 5, 3), net.minecraft.world.level.block.Blocks.AIR); // a hole too small for it, nearer than the edge
        VoidDrifter d = drifter(h, true, 6.0);
        d.setNoAi(true);
        d.setYRot(0.0F); // facing the wall
        float off = d.wayOff();
        h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(off - 90.0F)) < 1.0F, "it does not head for the open side: " + off);
        for (int x = -1; x <= 5; x++) for (int z = -1; z <= 5; z++) for (int y = 5; y <= 8; y++) h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR);
        d.discard();
        h.succeed();
    }

    /** The whole flight, tick by tick: up at least 120 blocks on a held-too-long jump bar, then a steered glide, not a drop. */
    @GameTest(template = "empty5")
    public static void aHeldLeapRisesOver120BlocksAndGlidesDown(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                boolean wall = x == 0 || z == 0 || x == 4 || z == 4;
                h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.GLASS);
                h.setBlock(new BlockPos(x, 1, z), wall ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState() : ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
            }
        VoidDrifter d = drifter(h, true, 1.5);
        d.setNoAi(true);
        d.noPhysics = true;
        ServerPlayer p = rider(h, d);
        d.setSpeed(0.2F);
        double y0 = d.getY(), peak = y0;
        d.onPlayerJump(82); // where vanilla's jump bar settles when jump is held on
        for (int i = 0; i < 200 && (i < 2 || d.getDeltaMovement().y > 0); i++) {
            d.steer(Vec3.ZERO);
            peak = Math.max(peak, d.getY());
        }
        h.assertTrue(peak - y0 >= 120, "a full leap rose only " + (peak - y0) + " blocks");
        p.setXRot(0.0F);
        for (int i = 0; i < 100; i++) d.steer(Vec3.ZERO);
        Vec3 level = d.getDeltaMovement();
        h.assertTrue(d.gliding() && level.y > -0.4 && level.horizontalDistance() > -level.y * 1.8, "it falls, not glides: " + level);
        p.setXRot(75.0F);
        for (int i = 0; i < 60; i++) d.steer(Vec3.ZERO);
        Vec3 dive = d.getDeltaMovement();
        h.assertTrue(dive.y < level.y * 2 && dive.horizontalDistance() > level.horizontalDistance() * 1.4, "looking down does not dive it: " + dive);
        p.stopRiding();
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "drifter_seats")
    public static void aDrifterSeatsTwoPlayersOrAPlayerAndACreature(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, true, 3.5);
        d.setNoAi(true);
        ServerPlayer a = survivor(h), b = survivor(h), c = survivor(h);
        for (ServerPlayer p : new ServerPlayer[] {a, b, c}) {
            p.moveTo(d.position().add(0, 1, 0));
            p.interactOn(d, InteractionHand.MAIN_HAND);
        }
        h.assertTrue(a.getVehicle() == d && b.getVehicle() == d, "two players do not fit");
        h.assertTrue(c.getVehicle() == null, "a third player got on");
        h.assertTrue(d.getControllingPassenger() == a, "the first player on does not steer");
        d.positionRider(a);
        d.positionRider(b);
        h.assertTrue(a.position().distanceTo(b.position()) > 1.0, "the two riders sit in one spot");
        a.stopRiding();
        h.assertTrue(d.getControllingPassenger() == b, "the one left does not take over");
        b.stopRiding();
        // A led creature goes on with one click, its leader with the next, in front.
        var pig = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(2, 4, 2));
        pig.setLeashedTo(a, true);
        a.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(pig.getVehicle() == d && a.getVehicle() == null, "the led pig was not put on its back");
        h.assertTrue(d.getControllingPassenger() == null, "a pig steers it");
        var second = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(2, 4, 2));
        h.assertFalse(second.startRiding(d), "two pigs fill both seats and lock the player out");
        second.discard();
        a.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(a.getVehicle() == d && d.getControllingPassenger() == a, "a player cannot steer with a pig aboard");
        b.setShiftKeyDown(true);
        b.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(pig.getVehicle() == null && a.getVehicle() == d, "sneaking with an empty hand did not set the pig down");
        a.stopRiding();
        pig.discard();
        d.discard();
        h.succeed();
    }

    /** A leap tears a Drifter-wide hole in hanging vines: those above it stay, the walls it brushes and vines off its path stand. */
    @GameTest(template = "empty5", batch = "drifter_vines", timeoutTicks = 60)
    public static void aLeapTearsOnlyTheVinesItsBodyPassesThrough(GameTestHelper h) {
        var tendril = io.github.rowena151.endoverhaul.registry.ModWorldgen.VOID_TENDRIL.get();
        // A strand far above the leap's end, one it goes through, and a plank beside it.
        for (int y = 12; y <= 20; y++) h.setBlock(new BlockPos(2, y, 2), net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(new BlockPos(2, 20, 2), net.minecraft.world.level.block.Blocks.END_STONE);
        for (int y = 19; y >= 8; y--) h.setBlock(new BlockPos(2, y, 2), tendril);
        h.setBlock(new BlockPos(3, 10, 2), net.minecraft.world.level.block.Blocks.OAK_PLANKS);
        VoidDrifter d = drifter(h, true, 6.0);
        d.setNoAi(true);
        d.setNoGravity(true);
        ServerPlayer p = rider(h, d);
        d.tick();
        Vec3 at = d.position();
        d.setPos(at.x, at.y + 6.0, at.z); // one tick of moving up: 6.0 to 12.0, its back at 13.4
        d.tick();
        h.runAfterDelay(5, () -> {
            for (int y = 8; y <= 13; y++) h.assertBlockNotPresent(tendril, new BlockPos(2, y, 2));
            for (int y = 14; y <= 19; y++) h.assertBlockPresent(tendril, new BlockPos(2, y, 2));
            h.assertBlockPresent(net.minecraft.world.level.block.Blocks.OAK_PLANKS, new BlockPos(3, 10, 2));
            for (int y = 8; y <= 20; y++) h.setBlock(new BlockPos(2, y, 2), net.minecraft.world.level.block.Blocks.AIR);
            h.setBlock(new BlockPos(3, 10, 2), net.minecraft.world.level.block.Blocks.AIR);
            p.stopRiding();
            d.discard();
            h.succeed();
        });
    }

    /** A full charge is a launch: about leapPower up and leapForward along the heading, and nothing that falls hurts. */
    @GameTest(template = "empty5")
    public static void aFullChargeLaunchesARiddenDrifterInATrueLeap(GameTestHelper h) {
        // One block of tears in a glass tray, so there is air above to leap into (the test has a ceiling).
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                boolean wall = x == 0 || z == 0 || x == 4 || z == 4;
                h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.GLASS);
                h.setBlock(new BlockPos(x, 1, z), wall ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState() : ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
            }
        VoidDrifter d = drifter(h, true, 1.5);
        d.setNoAi(true);
        d.noPhysics = true; // 4 blocks wide, it would sit wedged in the walls of any test template: the arc, not collisions, is tested
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 1, 0));
        p.startRiding(d, true);
        double power = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.drifterLeapPower(), forward = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.drifterLeapForward();
        double gravity = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.drifterLeapGravity();
        var arc = io.github.rowena151.endoverhaul.entity.DrifterLeap.arc(power, forward, gravity);
        // From the sea (far below) up onto the islands: a full charge must clear 120 blocks.
        h.assertTrue(arc.height() >= 120 && arc.distance() >= 40, "a full leap is only " + arc.height() + " up and " + arc.distance() + " along");
        var tap = io.github.rowena151.endoverhaul.entity.DrifterLeap.arc(power * 0.4, forward * 0.4, gravity);
        h.assertTrue(tap.height() < arc.height() / 3, "a tap leaps as high as a full charge");
        double y0 = d.getY();
        d.handleStartJump(100); // what the rider's client tells the server: the sound and the burst
        d.onPlayerJump(100);
        d.steer(Vec3.ZERO); // the rider's client drives a ridden Drifter; here by hand
        Vec3 v = d.getDeltaMovement();
        h.assertTrue(v.y > power - 0.1, "a full charge launched it up at only " + v.y);
        h.assertTrue(v.z > forward * 0.9 && Math.abs(v.x) < 0.01, "a full charge launched it along its heading at only " + v);
        h.assertTrue(d.getY() > y0 + 1.0, "the launch did not lift it: " + y0 + " to " + d.getY());
        h.assertFalse(d.canJump(), "a Drifter in the air can leap again");
        for (int i = 0; i < 3; i++) d.steer(Vec3.ZERO);
        h.assertTrue(d.fallDistance == 0 && !d.causeFallDamage(20, 1, h.getLevel().damageSources().fall()), "a leaping Drifter would take fall damage");
        p.stopRiding();
        d.discard();
        h.succeed();
    }

    /** A leap never slows it: the speed it left the tears at is kept the whole way up, on top of the launch's fading push. */
    @GameTest(template = "empty5")
    public static void aLeapKeepsTheSpeedARiddenDrifterTookOffAt(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                boolean wall = x == 0 || z == 0 || x == 4 || z == 4;
                h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.GLASS);
                h.setBlock(new BlockPos(x, 1, z), wall ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState() : ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
            }
        VoidDrifter d = drifter(h, true, 1.5);
        d.setNoAi(true);
        d.noPhysics = true;
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 1, 0));
        p.startRiding(d, true);
        d.setSpeed(0.2F); // what tickRidden sets from getRiddenSpeed on the rider's side: a top speed of 0.5 blocks a tick
        double cruise = 0.43;
        d.setDeltaMovement(0, 0, cruise);
        d.onPlayerJump(100);
        d.steer(Vec3.ZERO);
        double launched = d.getDeltaMovement().z;
        h.assertTrue(launched > cruise + 0.5, "the launch did not add to its speed: " + launched);
        double last = launched;
        for (int i = 0; i < 60; i++) {
            d.steer(Vec3.ZERO);
            double z = d.getDeltaMovement().z;
            h.assertTrue(z >= cruise - 1.0E-6, "tick " + i + " of the leap: down to " + z + " from the " + cruise + " it took off at");
            h.assertTrue(z <= last + 1.0E-6, "tick " + i + ": the launch's push grew");
            last = z;
        }
        // Chained leaps cannot bank speed: whatever it is going at, a leap keeps no more than its own top speed.
        p.stopRiding();
        d.discard();
        VoidDrifter fast = drifter(h, true, 1.5);
        fast.setNoAi(true);
        fast.noPhysics = true;
        ServerPlayer q = survivor(h);
        q.moveTo(fast.position().add(0, 1, 0));
        q.startRiding(fast, true);
        fast.setSpeed(0.2F);
        fast.setDeltaMovement(0, 0, 3.0);
        fast.onPlayerJump(100);
        fast.steer(Vec3.ZERO);
        // Off the tray and falling (no physics): after 400 ticks the launch's push has faded to almost nothing; what is left is the carry.
        for (int i = 0; i < 400; i++) fast.steer(Vec3.ZERO);
        double most = io.github.rowena151.endoverhaul.compat.AileronCompat.on() ? 0.65 : 0.51; // leant towards an elytra's, a level glide settles a little faster
        h.assertTrue(fast.getDeltaMovement().z <= most, "a leap taken at 3 blocks a tick kept " + fast.getDeltaMovement().z + ", over its top speed of 0.5");
        q.stopRiding();
        fast.discard();
        h.succeed();
    }

    /** It floats like a boat: pushed under, it comes straight back up, and the tears do not spare a rider it took under. */
    @GameTest(template = "empty5")
    public static void aRiddenDrifterNeverStaysUnderTheTearsAndASubmergedRiderIsNotSpared(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, true, 1.2); // at the bottom of the pool, far under its float line
        d.setNoAi(true);
        d.noPhysics = true; // 4 blocks wide, it is wedged under the pool's glass rim: the float, not collisions, is tested
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 0.2, 0));
        p.startRiding(d, true);
        double surface = d.tearsSurface();
        h.assertTrue(!Double.isNaN(surface) && surface > d.getY() + 2, "a Drifter under the tears does not find their surface: " + surface);
        p.setPos(d.getX(), d.getY() + 0.2, d.getZ());
        h.assertTrue(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.submerged(p), "a rider with their head under the tears does not count as submerged");
        for (int i = 0; i < 12; i++) d.steer(Vec3.ZERO);
        h.assertTrue(Math.abs(d.getY() - (surface - 0.35)) < 0.3, "after 12 ticks a Drifter pushed under sits at " + d.getY() + ", the surface is " + surface);
        // Diving is not a thing it does: no input takes it down from its float line.
        for (int i = 0; i < 10; i++) d.steer(new Vec3(0, -1, 1));
        h.assertTrue(d.getY() > surface - 0.7, "a steered Drifter dived to " + d.getY());
        p.setPos(d.getX(), d.getY() + 1.2, d.getZ());
        h.assertFalse(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.submerged(p), "a rider on a floating Drifter counts as submerged");
        p.stopRiding();
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "drifter_bucket")
    public static void aSmallDrifterIsCaughtInABucketOfVoidTears(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, false, 2.5);
        d.setNoAi(true);
        h.assertFalse(d.shouldBeSaved(), "a wild Drifter would be saved");
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModDrifters.VOID_TEARS_BUCKET.get()));
        p.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(ModDrifters.VOID_DRIFTER_BUCKET.get()), "the bucket holds " + p.getMainHandItem());
        h.assertTrue(d.isRemoved(), "the caught Drifter is still out");
        // Released, it is someone's: saved with its chunk.
        ModDrifters.VOID_DRIFTER_BUCKET.get().checkExtraContent(p, h.getLevel(), p.getMainHandItem(), h.absolutePos(new BlockPos(1, 2, 1)));
        var released = h.getLevel().getEntitiesOfClass(VoidDrifter.class, new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(6));
        h.assertTrue(released.size() == 1 && released.get(0).fromBucket() && released.get(0).shouldBeSaved(), "the released Drifter is not kept: " + released);
        h.assertFalse(released.get(0).isLarge(), "a bucketed Drifter came out large");
        released.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aLargeDrifterCannotBeBucketed(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, true, 3.5);
        d.setNoAi(true);
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModDrifters.VOID_TEARS_BUCKET.get()));
        p.setShiftKeyDown(true);
        p.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(ModDrifters.VOID_TEARS_BUCKET.get()) && d.isAlive(), "a large Drifter went into a bucket");
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 200, batch = "drifter_breeding")
    public static void chorusFruitBreedsDrifters(GameTestHelper h) {
        pool(h);
        VoidDrifter a = drifter(h, true, 3.5), b = drifter(h, true, 3.5);
        b.moveTo(a.getX() + 1.0, a.getY(), a.getZ());
        ServerPlayer p = survivor(h);
        for (VoidDrifter d : new VoidDrifter[] {a, b}) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FRUIT));
            p.interactOn(d, InteractionHand.MAIN_HAND);
            h.assertTrue(d.isInLove(), "Chorus Fruit did not put a Drifter in love");
        }
        var box = new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(12);
        h.succeedWhen(() -> {
            var all = h.getLevel().getEntitiesOfClass(VoidDrifter.class, box);
            h.assertTrue(all.size() == 3, "there are " + all.size() + " Drifters, not 3");
            for (VoidDrifter d : all) {
                h.assertTrue(d.shouldBeSaved(), "a bred or fed Drifter is ethereal");
                d.discard();
            }
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        });
    }

    @GameTest(template = "empty5")
    public static void chorusFruitOnAStickHasARecipe(GameTestHelper h) {
        // Alex's Mobs makes its own chorus stick of the same two items: with it, ours takes a second fruit.
        String id = net.neoforged.fml.ModList.get().isLoaded("alexsmobs") ? "compat/alexsmobs/chorus_fruit_on_a_stick" : "chorus_fruit_on_a_stick";
        var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, id));
        h.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(h.getLevel().registryAccess()).is(ModDrifters.CHORUS_FRUIT_ON_A_STICK.get()), "no recipe");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aSmallDrifterIsSmall(GameTestHelper h) {
        VoidDrifter small = ModDrifters.VOID_DRIFTER.get().create(h.getLevel()), large = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        large.setLarge(true);
        h.assertTrue(small.getBbWidth() < 2.0F, "a small Drifter is " + small.getBbWidth() + " wide");
        h.assertTrue(large.getBbWidth() > 3.0F, "a large Drifter is " + large.getBbWidth() + " wide");
        // Loaded from a save, too.
        var tag = new net.minecraft.nbt.CompoundTag();
        small.saveWithoutId(tag);
        VoidDrifter loaded = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        loaded.load(tag);
        h.assertTrue(loaded.getBbWidth() < 2.0F, "a reloaded small Drifter is " + loaded.getBbWidth() + " wide");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void onlyAGrownLargeDrifterKeepsItsRider(GameTestHelper h) {
        VoidDrifter small = ModDrifters.VOID_DRIFTER.get().create(h.getLevel()), large = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        large.setLarge(true);
        VoidDrifter calf = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        calf.setLarge(true);
        calf.setBaby(true);
        h.assertTrue(VoidDrifter.carries(large), "a large Drifter does not carry");
        h.assertFalse(VoidDrifter.carries(small), "a small Drifter carries");
        h.assertFalse(VoidDrifter.carries(calf), "a baby Drifter carries");
        h.succeed();
    }

    /** Drifters gather under a Lith's shadow: one above steers a wild Drifter toward the point beneath it. */
    @GameTest(template = "empty5", batch = "drifterlith")
    public static void aDrifterSteersUnderAPassingLith(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, false, 1.5);
        d.setNoAi(true);
        h.assertFalse(d.followLithShadow(), "a Drifter followed a shadow with no Lith about");
        var lith = io.github.rowena151.endoverhaul.registry.ModLith.LITH.get().create(h.getLevel());
        // The Lith hangs past the template: hold its chunk, or on the edge of the test grid it is never there to be seen.
        net.minecraft.core.BlockPos above = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        lith.moveTo(above.getX() + 20.5, above.getY() + 30, above.getZ() + 0.5); // 20 blocks east, high over the void
        var chunk = new net.minecraft.world.level.ChunkPos(lith.blockPosition());
        h.getLevel().setChunkForced(chunk.x, chunk.z, true);
        h.runAfterDelay(20, () -> {
            lith.setNoAi(true);
            h.getLevel().addFreshEntity(lith);
            boolean follows = d.followLithShadow();
            float yaw = d.driftYaw();
            lith.discard();
            h.getLevel().setChunkForced(chunk.x, chunk.z, false);
            h.assertTrue(follows, "a Drifter ignored a Lith 20 blocks off");
            // East is +x: yaw -90 in Minecraft's convention.
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw + 90.0F)) < 15.0F, "the Drifter turned to " + yaw + ", not east toward the Lith");
            d.discard();
            h.succeed();
        });
    }

    /** The loot table rolled with fixed seeds: a small Drifter gives one raw fillet, a large one one or two, a burning one cooked. */
    @GameTest(template = "empty5")
    public static void aDrifterDropsFilletsCookedIfItBurned(GameTestHelper h) {
        var table = h.getLevel().getServer().reloadableRegistries().getLootTable(ModDrifters.VOID_DRIFTER.get().getDefaultLootTable());
        VoidDrifter small = ModDrifters.VOID_DRIFTER.get().create(h.getLevel()), large = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        large.setLarge(true);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        small.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        large.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        java.util.function.Function<VoidDrifter, net.minecraft.world.level.storage.loot.LootParams> params = d -> new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, d)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, d.position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().generic())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        boolean sawTwo = false;
        for (long seed = 0; seed < 200; seed++) {
            var drops = meat(table.getRandomItems(params.apply(small), CreatureDropGameTests.mix(seed)));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(ModDrifters.DRIFTER_FILLET.get()) && drops.get(0).getCount() == 1, "a small Drifter dropped " + drops);
            drops = meat(table.getRandomItems(params.apply(large), CreatureDropGameTests.mix(seed)));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(ModDrifters.DRIFTER_FILLET.get()) && drops.get(0).getCount() <= 2, "a large Drifter dropped " + drops);
            sawTwo |= drops.get(0).getCount() == 2;
        }
        h.assertTrue(sawTwo, "a large Drifter never dropped two fillets in 200 kills");
        small.setRemainingFireTicks(100);
        var burnt = meat(table.getRandomItems(params.apply(small), CreatureDropGameTests.mix(7)));
        h.assertTrue(burnt.size() == 1 && burnt.get(0).is(ModDrifters.COOKED_DRIFTER_FILLET.get()), "a burning Drifter dropped " + burnt);
        h.assertTrue(new ItemStack(ModDrifters.DRIFTER_FILLET.get()).getFoodProperties(null).nutrition() == 2, "a raw fillet is not cod's food");
        h.assertTrue(new ItemStack(ModDrifters.COOKED_DRIFTER_FILLET.get()).getFoodProperties(null).nutrition() == 6, "a cooked fillet is not cooked salmon's food");
        var cook = h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(ModDrifters.DRIFTER_FILLET.get())), h.getLevel());
        h.assertTrue(cook.isPresent() && cook.get().value().getResultItem(h.getLevel().registryAccess()).is(ModDrifters.COOKED_DRIFTER_FILLET.get()), "a fillet does not cook");
        small.discard();
        large.discard();
        h.succeed();
    }

    // ---- water (Rowen 2026-12-22): it swims as anything aquatic does ----

    /** A glass tank of water, 5 by 5 and {@code deep} deep, from relative y 1. */
    private static void tank(GameTestHelper h, int deep) {
        for (int x = -1; x <= 5; x++)
            for (int z = -1; z <= 5; z++)
                for (int y = 0; y <= deep + 6; y++) {
                    boolean wall = x == -1 || z == -1 || x == 5 || z == 5 || y == 0;
                    h.setBlock(new BlockPos(x, y, z), wall && y <= deep + 1 ? net.minecraft.world.level.block.Blocks.GLASS : !wall && y <= deep ? net.minecraft.world.level.block.Blocks.WATER
                            : net.minecraft.world.level.block.Blocks.AIR);
                }
    }

    private static void drain(GameTestHelper h, int deep) {
        for (int y = deep + 6; y >= 0; y--) for (int x = -1; x <= 5; x++) for (int z = -1; z <= 5; z++) h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR);
    }

    @GameTest(template = "empty5", batch = "drifter_water")
    public static void aRiddenDrifterSwimsWhereItsRiderLooks(GameTestHelper h) {
        tank(h, 12);
        VoidDrifter d = drifter(h, true, 12.2);
        d.setNoAi(true);
        d.noPhysics = true; // 4 blocks wide in a tank of 5: the swimming is tested, not the glass
        ServerPlayer p = rider(h, d);
        d.setSpeed(0.17F);
        double surface = d.waterSurface();
        h.assertTrue(d.inWater() && !Double.isNaN(surface), "it is not in the water");
        p.setXRot(5.0F); // level enough
        for (int i = 0; i < 60; i++) d.steer(Vec3.ZERO);
        h.assertTrue(Math.abs(d.getY() - (surface - 0.35)) < 0.25, "let go, it does not float at the top: " + d.getY() + " of " + surface);
        p.setXRot(85.0F);
        for (int i = 0; i < 22; i++) d.steer(new Vec3(0, 0, 1));
        double deep = d.getY();
        h.assertTrue(deep < surface - 3.0, "looking down does not take it down: " + deep + " of " + surface);
        for (int i = 0; i < 40; i++) d.steer(Vec3.ZERO);
        double rest = d.getY();
        for (int i = 0; i < 40; i++) d.steer(Vec3.ZERO);
        h.assertTrue(Math.abs(d.getY() - rest) < 0.1, "let go under water it drifts from " + rest + " to " + d.getY());
        d.setPos(h.absoluteVec(new Vec3(2.5, 0, 2.5)).x, rest, h.absoluteVec(new Vec3(2.5, 0, 2.5)).z); // the dive took it towards the glass
        p.setXRot(-85.0F); // any flatter and it swims out through the side of the tank
        for (int i = 0; i < 40 && d.getY() < surface - 0.6; i++) d.steer(new Vec3(0, 0, 1));
        h.assertTrue(d.getY() > rest + 2.0, "looking up does not bring it up: " + d.getY() + " from " + rest + " under " + surface + ", moving " + d.getDeltaMovement() + ", look " + p.getXRot());
        // Its rider's breath stands still.
        var breath = new net.neoforged.neoforge.event.entity.living.LivingBreatheEvent(p, false, 1, 4);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(breath);
        h.assertTrue(breath.getConsumeAirAmount() == 0, "its rider runs out of breath");
        h.assertTrue(d.canBreatheUnderwater(), "it drowns");
        // From the top of the water the same jump is the great leap.
        for (int i = 0; i < 60; i++) { p.setXRot(0.0F); d.steer(Vec3.ZERO); }
        h.assertTrue(d.canJump(), "it cannot leap from water");
        d.onPlayerJump(100);
        for (int i = 0; i < 10; i++) d.steer(Vec3.ZERO);
        h.assertTrue(d.getY() > surface + 15.0, "a full leap from water reached " + (d.getY() - surface));
        p.stopRiding();
        d.discard();
        drain(h, 12);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "drifter_water_wild", timeoutTicks = 260)
    public static void aDrifterLeftInWaterKeepsSwimming(GameTestHelper h) {
        tank(h, 8);
        VoidDrifter d = drifter(h, false, 5.0);
        d.setPersistenceRequired();
        double z = d.getZ(), x = d.getX();
        double[] went = {0};
        h.onEachTick(() -> went[0] = Math.max(went[0], Math.hypot(d.getX() - x, d.getZ() - z)));
        h.runAfterDelay(200, () -> {
            h.assertTrue(d.isAlive() && d.getHealth() == d.getMaxHealth(), "it came to harm in water");
            h.assertTrue(d.inWater() && d.getY() > h.absolutePos(new BlockPos(0, 1, 0)).getY() - 0.1, "it left the water: " + d.position());
            h.assertTrue(went[0] > 0.8, "it lies still in water: " + went[0]);
            d.discard();
            drain(h, 8);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "drifter_saddle")
    public static void aSaddledDrifterAnswersCloserInTheAir(GameTestHelper h) {
        double[] turned = new double[2];
        for (int i = 0; i < 2; i++) {
            VoidDrifter d = drifter(h, true, 60.0);
            d.setNoAi(true);
            d.noPhysics = true;
            d.setChorusSaddled(i == 1);
            ServerPlayer p = rider(h, d);
            d.setSpeed(0.17F);
            for (int t = 0; t < 60; t++) d.steer(Vec3.ZERO); // off nothing: it drops and glides, facing south
            h.assertTrue(d.gliding(), "it is not gliding");
            d.setYRot(-90.0F);
            for (int t = 0; t < 8; t++) d.steer(Vec3.ZERO);
            turned[i] = d.getDeltaMovement().x;
            p.stopRiding();
            d.discard();
        }
        // Leant towards an elytra's, a glide swings its speed round rather than building it anew, so a saddle has a little less to add.
        double more = io.github.rowena151.endoverhaul.compat.AileronCompat.on() ? 1.2 : 1.3;
        h.assertTrue(turned[1] > turned[0] * more, "a saddle turns a glide no faster: " + turned[0] + " to " + turned[1]);
        h.succeed();
    }

    /** With Aileron (-PwithAileron) a lit campfire lifts a gliding Drifter as it does an elytra; without it nothing does. */
    @GameTest(template = "empty5")
    public static void aCampfireLiftsADrifterOnlyWithAileron(GameTestHelper h) {
        BlockPos fire = new BlockPos(2, 1, 2), over = h.absolutePos(fire.above(3));
        double none = io.github.rowena151.endoverhaul.compat.AileronCompat.updraft(h.getLevel(), over);
        h.setBlock(fire, net.minecraft.world.level.block.Blocks.CAMPFIRE);
        double lit = io.github.rowena151.endoverhaul.compat.AileronCompat.updraft(h.getLevel(), over);
        h.setBlock(fire, net.minecraft.world.level.block.Blocks.AIR);
        boolean aileron = net.neoforged.fml.ModList.get().isLoaded("aileron");
        h.assertTrue(none == 0 && (aileron ? lit > 0.3 && lit <= 1 : lit == 0), "a campfire lifts it by " + lit + ", no campfire by " + none + ", Aileron " + aileron);
        h.succeed();
    }

    /** A creature's drops without the Bone Meal it leaves now and then. */
    private static java.util.List<ItemStack> meat(java.util.List<ItemStack> drops) {
        return drops.stream().filter(s -> !s.is(net.minecraft.world.item.Items.BONE_MEAL)).toList();
    }
}
