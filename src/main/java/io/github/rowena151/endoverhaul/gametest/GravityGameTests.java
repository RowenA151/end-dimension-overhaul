package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gravity.Push;
import io.github.rowena151.endoverhaul.gravity.Shaft;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.lift.LiftPadBlock;
import io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModLift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The gravity set (change plan 2026-12-20): Upfall flip fields, the Gravity Crystal, turned Lift Pads. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class GravityGameTests {
    private GravityGameTests() {}

    private static final BlockPos ROOF = new BlockPos(2, 4, 2);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    /** A stone roof block with a placed cluster hanging from it. */
    private static BlockPos hangCluster(GameTestHelper h) {
        h.setBlock(ROOF, Blocks.STONE);
        h.setBlock(ROOF.below(), ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.DOWN));
        return ROOF.below();
    }

    private static void run(GameTestHelper h, net.minecraft.world.entity.Entity e, int ticks) {
        for (int i = 0; i < ticks; i++) Upfall.update(h.getLevel(), e);
    }

    @GameTest(template = "empty5", batch = "aHangingClus")
    public static void aHangingClusterFlipsAPlayerUnderItAndBreakingItGivesSlowFalling(GameTestHelper h) {
        floor(h);
        BlockPos c = hangCluster(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2))));
        h.assertTrue(Upfall.inField(h.getLevel(), p.position()), "the player under the cluster is not in its field");
        run(h, p, 3);
        h.assertTrue(p.getGravity() > 0 && p.getGravity() < 0.08, "gravity did not ease (no snap): " + p.getGravity());
        run(h, p, 10);
        h.assertTrue(p.getGravity() < 0, "the player under the cluster did not flip: " + p.getGravity());
        h.assertTrue(p.getEyeHeight() < p.getBbHeight() / 2, "a flipped player's eye did not drop to its head: " + p.getEyeHeight());
        h.destroyBlock(c);
        h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "breaking the cluster gave no Slow Falling");
        Upfall.forget(p);
        run(h, p, 12);
        h.assertTrue(p.getGravity() > 0, "the player did not turn back after the cluster broke: " + p.getGravity());
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "aMobNeverFli")
    public static void aMobNeverFlipsOnItsOwn(GameTestHelper h) {
        floor(h);
        hangCluster(h);
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(2, 1, 2));
        run(h, pig, 12);
        h.assertTrue(pig.getGravity() > 0, "a mob flipped on its own");
        h.destroyBlock(ROOF.below());
        h.succeed();
    }

    /** A field runs the way its crystal points, and there is nothing beside or behind it. */
    @GameTest(template = "empty5", batch = "gravityWays")
    public static void aFieldRunsTheWayItsCrystalPoints(GameTestHelper h) {
        floor(h);
        double len = io.github.rowena151.endoverhaul.config.GravityConfig.placedFieldLength(), r = io.github.rowena151.endoverhaul.config.GravityConfig.placedFieldWidth();
        BlockPos at = new BlockPos(2, 2, 2);
        for (Direction way : Direction.values()) {
            h.setBlock(at.relative(way.getOpposite()), Blocks.STONE);
            h.setBlock(at, ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, way));
            Vec3 c = Vec3.atCenterOf(h.absolutePos(at)), step = Vec3.atLowerCornerOf(way.getNormal());
            Vec3 side = Vec3.atLowerCornerOf((way.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST).getNormal());
            h.assertTrue(Upfall.inField(h.getLevel(), c.add(step.scale(len - 1))), way + ": the field does not run the way the crystal points");
            h.assertTrue(Upfall.inField(h.getLevel(), c.add(step.scale(2)).add(side.scale(r - 1))), way + ": the field is narrower than its width");
            h.assertFalse(Upfall.inField(h.getLevel(), c.add(step.scale(-2))), way + ": the field reaches behind the crystal");
            h.assertFalse(Upfall.inField(h.getLevel(), c.add(step.scale(2)).add(side.scale(r + 1))), way + ": the field reaches past its width");
            h.assertFalse(Upfall.inField(h.getLevel(), c.add(step.scale(len + 1))), way + ": the field runs on past its length");
            h.setBlock(at, Blocks.AIR);
            h.setBlock(at.relative(way.getOpposite()), Blocks.AIR);
        }
        h.succeed();
    }

    /** World gen's beam (a crystal with a span): as thin as {@code beamFieldWidth} and as long as its span says. */
    @GameTest(template = "empty5", batch = "gravityBeam")
    public static void aBeamIsThinAndAsLongAsItsSpan(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.UP).setValue(UpfallClusterBlock.SPAN, 15));
        Vec3 c = Vec3.atCenterOf(h.absolutePos(at));
        double len = 15 * UpfallClusterBlock.SPAN_STEP, r = io.github.rowena151.endoverhaul.config.GravityConfig.beamFieldWidth();
        h.assertTrue(Upfall.inField(h.getLevel(), c.add(0, len - 1, 0)), "the beam ends before its span");
        h.assertFalse(Upfall.inField(h.getLevel(), c.add(0, len + 1, 0)), "the beam runs past its span");
        h.assertFalse(Upfall.inField(h.getLevel(), c.add(r + 0.5, 2, 0)), "the beam is wider than its width");
        h.setBlock(at, Blocks.AIR);
        h.succeed();
    }

    /** Flung out of a field and down a long way: Slow Falling, a landing that never kills, and no floating afterwards. */
    @GameTest(template = "empty5", batch = "gravityGuard", timeoutTicks = 60)
    public static void leavingAFieldGivesAGuardedFallUntilYouLand(GameTestHelper h) {
        floor(h);
        BlockPos c = hangCluster(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(false);
        Vec3 under = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2)));
        p.moveTo(under);
        run(h, p, 10);
        h.assertTrue(p.getGravity() < 0, "the player did not flip");
        double w = io.github.rowena151.endoverhaul.config.GravityConfig.placedFieldWidth();
        p.moveTo(under.add(w + 3, 0, 0));
        run(h, p, 1);
        h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "leaving the field gave no Slow Falling");
        var fall = new net.neoforged.neoforge.event.entity.living.LivingFallEvent(p, 80F, 1F);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(fall);
        h.assertTrue(fall.getDistance() <= io.github.rowena151.endoverhaul.config.GravityConfig.guardFallCap(), "a guarded fall counted for " + fall.getDistance());
        h.destroyBlock(c);
        p.moveTo(under);
        h.runAfterDelay(20, () -> {
            run(h, p, 10);
            int stay = io.github.rowena151.endoverhaul.config.GravityConfig.landTicks();
            p.setOnGround(true);
            run(h, p, stay - 1);
            p.setOnGround(false); // off a ledge it only brushed
            run(h, p, 5);
            h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "brushing a ledge ended the Slow Falling");
            var brushed = new net.neoforged.neoforge.event.entity.living.LivingFallEvent(p, 80F, 1F);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(brushed);
            h.assertTrue(brushed.getDistance() <= io.github.rowena151.endoverhaul.config.GravityConfig.guardFallCap(), "brushing a ledge ended the guarded fall: " + brushed.getDistance());
            p.setOnGround(true);
            run(h, p, 1);
            h.assertFalse(p.hasEffect(MobEffects.SLOW_FALLING), "still floating after landing");
            var next = new net.neoforged.neoforge.event.entity.living.LivingFallEvent(p, 80F, 1F);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(next);
            h.assertTrue(next.getDistance() == 80F, "the fall after landing was still guarded: " + next.getDistance());
            h.succeed();
        });
    }

    /** Near the crystals the field's Slow Falling starts over at half its time; with none near it runs down. */
    @GameTest(template = "empty5", batch = "gravityRenew", timeoutTicks = 60)
    public static void slowFallingStartsOverAtHalfItsTimeNearTheCrystals(GameTestHelper h) {
        BlockPos c = hangCluster(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 under = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2)));
        Vec3 beside = under.add(io.github.rowena151.endoverhaul.config.GravityConfig.placedFieldWidth() + 3, 0, 0);
        p.moveTo(under);
        run(h, p, 10);
        p.moveTo(beside);
        // 20 ticks of it, so half its time passes within the test
        Upfall.soften(h.getLevel(), p, 20);
        Upfall.forget(p);
        h.runAfterDelay(8, () -> {
            left(p, 8);
            h.assertTrue(p.getEffect(MobEffects.SLOW_FALLING).getDuration() == 12, "it started over before half its time");
        });
        h.runAfterDelay(12, () -> {
            run(h, p, 1); // a mock player far from the rest may not tick by itself
            h.assertTrue(p.getEffect(MobEffects.SLOW_FALLING).getDuration() == 20, "it did not start over at half its time: " + p.getEffect(MobEffects.SLOW_FALLING));
            h.setBlock(c, Blocks.AIR);
            left(p, 12);
        });
        h.runAfterDelay(26, () -> {
            run(h, p, 1);
            h.assertTrue(p.getEffect(MobEffects.SLOW_FALLING).getDuration() == 8, "it started over with no crystal near");
            h.getLevel().getServer().getPlayerList().remove(p); // or it stands by the orbs of a later test
            h.succeed();
        });
    }

    /** Counts a mock player's effects down {@code ticks}, which nothing else does. */
    private static void left(ServerPlayer p, int ticks) {
        var has = p.getEffect(MobEffects.SLOW_FALLING);
        int n = has.getDuration() - ticks;
        p.removeEffect(MobEffects.SLOW_FALLING);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING, n, 0, false, true));
    }

    /** A placed cluster veins the End Stone it hangs from, which widens its field; without the crystal the veins fade. */
    @GameTest(template = "empty5", batch = "gravityVeins", timeoutTicks = 300)
    public static void aClusterVeinsItsRockReachesFurtherAndTheVeinsFadeWithoutIt(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 4, z), Blocks.END_STONE);
        BlockPos rel = ROOF.below(), c = h.absolutePos(rel);
        var s = ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.DOWN);
        h.setBlock(rel, s);
        double bare = Upfall.size(h.getLevel(), c, s)[0];
        int full = io.github.rowena151.endoverhaul.config.GravityConfig.veinsFull();
        for (int i = 0; i < full + 5; i++) io.github.rowena151.endoverhaul.gravity.UpfallVeins.spread(h.getLevel(), c, Direction.DOWN, h.getLevel().random);
        int veins = io.github.rowena151.endoverhaul.gravity.UpfallVeins.count(h.getLevel(), c, Direction.DOWN);
        h.assertTrue(veins == full, "it grew " + veins + " veins, not " + full);
        h.assertTrue(h.getBlockState(ROOF).is(ModGravity.VEINED_END_STONE.get()), "the veins did not start at the crystal's foot");
        h.runAfterDelay(101, () -> {
            double wide = Upfall.size(h.getLevel(), c, s)[0];
            h.assertTrue(wide > bare * 1.3, "the veins did not widen the field: " + bare + " to " + wide);
            h.assertTrue(Upfall.inField(h.getLevel(), Vec3.atCenterOf(c).add(bare + 1, -3, 0)), "the field does not hold past its bare width");
            h.setBlock(rel, Blocks.AIR);
            h.succeedWhen(() -> {
                for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.assertBlockPresent(Blocks.END_STONE, new BlockPos(x, 4, z));
            });
        });
    }

    /** An Elytra in either hand does not stop a crystal from being used, and stays in the hand. */
    @GameTest(template = "empty5")
    public static void anElytraInHandDoesNotBlockACrystal(GameTestHelper h) {
        floor(h);
        BlockPos rel = new BlockPos(2, 1, 2), at = h.absolutePos(rel);
        h.setBlock(rel, io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL.get());
        var be = (io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity) h.getBlockEntity(rel);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(Vec3.atBottomCenterOf(at.east()));
        p.giveExperienceLevels(20);
        p.setShiftKeyDown(true);
        var hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.EAST, at, false);
        for (var wings : new net.minecraft.world.item.Item[] {net.minecraft.world.item.Items.ELYTRA, io.github.rowena151.endoverhaul.registry.ModItems.DRAGONWING_ELYTRA.get()})
            for (InteractionHand hand : InteractionHand.values()) {
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                p.setItemInHand(hand, new ItemStack(wings));
                int had = be.storedXp();
                p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                h.assertTrue(be.storedXp() > had, wings + " in the " + hand + " kept the crystal from being fed");
                h.assertTrue(p.getItemInHand(hand).is(wings), wings + " left the hand");
            }
        // the Gravity Crystal in the off hand, wings in the other, gliding
        p.setShiftKeyDown(false);
        h.setBlock(ROOF, Blocks.STONE);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 2))));
        p.startFallFlying();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.ELYTRA));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModGravity.GRAVITY_CRYSTAL.get()));
        var first = p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(!first.consumesAction() && p.getMainHandItem().is(net.minecraft.world.item.Items.ELYTRA), "the wings took the click: " + first);
        p.gameMode.useItem(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        h.assertTrue(Upfall.crystalOn(p), "the crystal did not work while gliding");
        run(h, p, 10);
        h.assertTrue(p.getGravity() < 0, "the crystal did not flip a glider");
        io.github.rowena151.endoverhaul.gravity.GravityCrystalItem.release(h.getLevel(), p);
        h.succeed();
    }

    /** Gliding into a field pulls the glider up at the speed they had, upright; flying out gives no Slow Falling. */
    @GameTest(template = "empty5", batch = "gravityGlide")
    public static void aGliderIsPulledUpKeepsTheirSpeedAndFliesOut(GameTestHelper h) {
        BlockPos c = hangCluster(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 under = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2)));
        p.moveTo(under.x, under.y, under.z, 0F, 0F);
        p.noPhysics = true; // the arc, not the template's walls
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING, 2000));
        p.startFallFlying();
        p.setPose(net.minecraft.world.entity.Pose.FALL_FLYING);
        run(h, p, 10);
        h.assertTrue(p.getGravity() < 0 && Upfall.flipped(p) && !Upfall.headDown(p), "the glider's gravity did not turn over: " + p.getGravity());
        h.assertTrue(p.getEyeHeight() > p.getBbHeight() / 2, "a glider's eye dropped as if head-down: " + p.getEyeHeight());
        h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "a glider lost a potion of their own");
        p.removeEffect(MobEffects.SLOW_FALLING);
        double y = p.getY();
        p.setDeltaMovement(0, 0, 1);
        for (int i = 0; i < 4; i++) p.travel(Vec3.ZERO);
        h.assertTrue(p.getDeltaMovement().y > 0.05 && p.getY() > y, "the field did not lift the glider: " + p.getDeltaMovement());
        h.assertTrue(p.getDeltaMovement().horizontalDistance() > 0.9, "the glider lost their speed: " + p.getDeltaMovement());
        p.moveTo(under.add(io.github.rowena151.endoverhaul.config.GravityConfig.placedFieldWidth() + 3, 0, 0));
        run(h, p, 10);
        h.assertTrue(p.getGravity() > 0, "gravity stayed over past the field: " + p.getGravity());
        h.assertFalse(p.hasEffect(MobEffects.SLOW_FALLING), "a glider flying out got Slow Falling");
        h.setBlock(c, Blocks.AIR);
        h.succeed();
    }

    /** A client's step to {@code to}, as the server hears of it, with how it left the player: true if it was let through. */
    private static boolean step(ServerPlayer p, Vec3 to) {
        p.connection.handleMovePlayer(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(to.x, to.y, to.z, true));
        return p.position().distanceToSqr(to) < 1.0E-6;
    }

    /** One server tick of {@code p}, which leaves it where its client last said. */
    private static void serverTick(ServerPlayer p) {
        Vec3 at = p.position();
        p.setOldPosAndRot();
        p.doTick();
        p.moveTo(at);
        p.connection.resetPosition();
    }

    /** Landing a glide on the ceiling, standing up and crouching there: the server never puts the box in the rock or refuses a step. */
    @GameTest(template = "empty5", batch = "gravityLand")
    public static void theServerFollowsALandingOnTheCeiling(GameTestHelper h) throws ReflectiveOperationException {
        BlockPos c = hangCluster(h);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (x != 2 || z != 2) h.setBlock(new BlockPos(x, 4, z), Blocks.STONE);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var waiting = net.minecraft.server.network.ServerGamePacketListenerImpl.class.getDeclaredField("awaitingPositionFromClient");
        waiting.setAccessible(true);
        waiting.set(p.connection, null);
        double roof = h.absoluteVec(new Vec3(0, 4, 0)).y;
        Vec3 at = h.absoluteVec(new Vec3(0.8, 0, 0.8));
        p.moveTo(at.x, roof - 0.6, at.z, 0F, 0F);
        p.startFallFlying();
        p.setPose(net.minecraft.world.entity.Pose.FALL_FLYING);
        run(h, p, 10);
        p.connection.resetPosition();
        h.assertTrue(step(p, new Vec3(at.x, roof - 0.6, at.z + 0.4)), "the server refused the landing");
        p.stopFallFlying();
        serverTick(p);
        h.assertTrue(Upfall.headDown(p) && p.getBoundingBox().maxY <= roof + 0.01, "the server stood the player up into the rock: " + (p.getBoundingBox().maxY - roof));
        // the client, late, still slides flat along the ceiling
        for (int i = 2; i < 5; i++) h.assertTrue(step(p, new Vec3(at.x, roof - 0.6, at.z + 0.4 * i)), "the server refused a slide along the ceiling");
        double sink = Upfall.sink(p, 1.8F);
        h.assertTrue(Math.abs(sink - 1.2) < 0.01, "the client would sink " + sink + " to stand up, not 1.2");
        h.assertTrue(step(p, new Vec3(at.x, roof - 0.6 - sink, p.getZ())), "the server refused standing up");
        serverTick(p);
        h.assertTrue(p.getPose() == net.minecraft.world.entity.Pose.STANDING, "the server did not stand the player up: " + p.getPose());
        h.assertTrue(Upfall.sink(p, 1.8F) == 0, "standing, the client would sink again");
        // crouch, and the first higher step in the same breath
        p.setShiftKeyDown(true);
        h.assertTrue(step(p, p.position().add(0, 0.15, 0)), "the server refused a crouch on the ceiling");
        h.setBlock(c, Blocks.AIR);
        h.succeed();
    }

    /** The Gravity Crystal used inside a crystal's own field. */
    @GameTest(template = "empty5", batch = "gravityBoth")
    public static void theGravityCrystalWorksInsideAField(GameTestHelper h) {
        floor(h);
        BlockPos c = hangCluster(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.giveExperienceLevels(3);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2))));
        run(h, p, 10);
        ItemStack crystal = new ItemStack(ModGravity.GRAVITY_CRYSTAL.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, crystal);
        crystal.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        run(h, p, 3);
        crystal.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        run(h, p, 3);
        h.assertTrue(p.getGravity() < 0, "the field let go with the crystal");
        h.setBlock(c, Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theGravityCrystalFlipsForALevelAndLetsGoWithSlowFalling(GameTestHelper h) {
        floor(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 1, 2))));
        ItemStack crystal = new ItemStack(ModGravity.GRAVITY_CRYSTAL.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, crystal);
        crystal.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertFalse(Upfall.crystalOn(p), "the crystal flipped a player with no levels");
        p.giveExperienceLevels(3);
        crystal.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(Upfall.crystalOn(p) && p.experienceLevel == 2, "the crystal did not take a level and flip: " + p.experienceLevel);
        run(h, p, 10);
        h.assertTrue(p.getGravity() < 0, "the crystal's holder did not flip");
        crystal.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(!Upfall.crystalOn(p) && p.hasEffect(MobEffects.SLOW_FALLING), "using it again did not let go with Slow Falling");
        run(h, p, 10);
        h.assertTrue(p.getGravity() > 0, "the player stayed flipped after letting go");
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void anUpfallShardTurnsALiftPadAndItsBeamCarriesSideways(GameTestHelper h) {
        floor(h);
        BlockPos pad = new BlockPos(0, 1, 2);
        h.setBlock(pad, ModLift.LIFT_PAD.get());
        LiftPadBlockEntity be = (LiftPadBlockEntity) h.getBlockEntity(pad);
        be.store(1000);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        ItemStack shard = new ItemStack(ModGravity.UPFALL_SHARD.get(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, shard);
        var hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pad)).add(0.5, 0, 0), Direction.EAST, h.absolutePos(pad), false);
        p.gameMode.useItemOn(p, h.getLevel(), shard, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getBlockState(pad).getValue(LiftPadBlock.FACING) == Direction.EAST, "the shard did not turn the pad east");
        h.assertTrue(shard.getCount() == 1, "turning the pad did not use the shard");
        be.rescan(h.getLevel());
        h.assertTrue(be.height() >= 4, "the turned column is " + be.height() + " long");
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(1, 1, 2));
        double x0 = pig.getX();
        h.succeedWhen(() -> h.assertTrue(pig.getX() > x0 + 1.5, "the sideways beam did not carry the pig east: " + (pig.getX() - x0)));
    }

    private static io.github.rowena151.endoverhaul.entity.VoidDrifter drifter(GameTestHelper h, boolean large, Vec3 rel) {
        var d = io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        d.setLarge(large);
        Vec3 at = h.absoluteVec(rel);
        d.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        d.setNoAi(true);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    @GameTest(template = "empty5")
    public static void aDrifterTakesFedPipsFromBerriesByHandAndGrazesRipeDriftvine(GameTestHelper h) {
        floor(h);
        var d = drifter(h, false, new Vec3(2.5, 1, 2.5));
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        ItemStack berries = new ItemStack(io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTBERRIES.get(), 8);
        p.setItemInHand(InteractionHand.MAIN_HAND, berries);
        d.mobInteract(p, InteractionHand.MAIN_HAND);
        h.assertTrue(d.fed() == 1 && berries.getCount() == 7, "a hand-fed berry gave no pip: " + d.fed());
        int max = io.github.rowena151.endoverhaul.config.GravityConfig.drifterMaxFed();
        for (int i = 0; i < max + 2; i++) d.mobInteract(p, InteractionHand.MAIN_HAND);
        h.assertTrue(d.fed() == max, "pips past the most: " + d.fed());
        d.setFed(0);
        h.setBlock(new BlockPos(2, 4, 2), Blocks.STONE);
        BlockPos vine = new BlockPos(2, 3, 2);
        h.setBlock(vine, io.github.rowena151.endoverhaul.registry.ModChorus.DRIFTVINE.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.chorus.Driftvine.BERRIES, true));
        d.graze();
        h.assertTrue(d.fed() == 1, "the Drifter did not graze the ripe vine");
        h.assertFalse(h.getBlockState(vine).getValue(io.github.rowena151.endoverhaul.chorus.Driftvine.BERRIES), "the grazed berry is still on the vine");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aFedFullChargeSpendsAPipLeapsHigherAndGlidesAtTheTop(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                boolean wall = x == 0 || z == 0 || x == 4 || z == 4;
                h.setBlock(new BlockPos(x, 0, z), Blocks.GLASS);
                h.setBlock(new BlockPos(x, 1, z), wall ? Blocks.GLASS.defaultBlockState()
                        : io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
            }
        var d = drifter(h, true, new Vec3(2.5, 1.5, 2.5));
        d.noPhysics = true; // the arc, not the template's walls
        d.setFed(2);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(d.position().add(0, 1, 0));
        p.startRiding(d, true);
        d.handleStartJump(100);
        h.assertTrue(d.fed() == 1, "a full-charge breach did not spend a pip on the server: " + d.fed());
        d.onPlayerJump(100);
        d.steer(Vec3.ZERO);
        double power = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.drifterLeapPower();
        h.assertTrue(d.getDeltaMovement().y > power * 1.05, "a pip leap is no higher: " + d.getDeltaMovement().y);
        boolean glided = false;
        for (int i = 0; i < 400 && !glided; i++) {
            d.steer(Vec3.ZERO);
            Vec3 v = d.getDeltaMovement();
            if (v.y < 0) {
                double ratio = io.github.rowena151.endoverhaul.config.GravityConfig.drifterGlideRatio();
                h.assertTrue(Math.abs(v.y) <= v.horizontalDistance() / ratio + 1e-6, "past the top it falls, not glides: " + v);
                glided = true;
            }
        }
        h.assertTrue(glided, "it never came over the top");
        p.stopRiding();
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "aDrifterNeve")
    public static void aDrifterNeverFlipsAndItsRiderKeepsItsGravity(GameTestHelper h) {
        floor(h);
        hangCluster(h);
        var d = drifter(h, true, new Vec3(2.5, 1, 2.5));
        d.noPhysics = true;
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.startRiding(d, true);
        run(h, d, 12);
        h.assertTrue(p.getGravity() > 0, "a Drifter's rider flipped in a field");
        p.stopRiding();
        d.discard();
        h.destroyBlock(ROOF.below());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aRiderHangsUnderAMountOnTheCeiling(GameTestHelper h) {
        var pig = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(2, 2, 2));
        var rider = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        rider.startRiding(pig, true);
        pig.positionRider(rider);
        double seat = rider.getY() - pig.getY();
        h.assertTrue(seat > 0, "on the ground it sits on the back, not " + seat);
        pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY).setBaseValue(-0.08);
        pig.positionRider(rider);
        double fromCeiling = pig.getBoundingBox().maxY - rider.getBoundingBox().maxY;
        h.assertTrue(Math.abs(fromCeiling - seat) < 1e-6, "on a ceiling it sits " + fromCeiling + " off it, on the ground " + seat);
        h.assertTrue(Upfall.headDown(rider), "the rider does not hang with its mount");
        double ceiling = pig.getBoundingBox().maxY;
        rider.stopRiding();
        h.assertTrue(rider.getBoundingBox().maxY <= ceiling + 1e-6, "it got off " + (rider.getBoundingBox().maxY - ceiling) + " into the ceiling");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aRiderStaysUprightOnAMountThatDoesNotFlip(GameTestHelper h) {
        var boat = h.spawn(net.minecraft.world.entity.EntityType.BOAT, new BlockPos(2, 2, 2));
        var rider = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        rider.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY).setBaseValue(-0.08);
        h.assertTrue(Upfall.headDown(rider), "on foot it should hang");
        rider.startRiding(boat, true);
        h.assertTrue(!Upfall.headDown(rider), "it hangs head-down in an upright boat");
        h.succeed();
    }

    /** A beam on its side (an End City's lift to its ship) brings you to its end, in its middle, whichever way you came in. */
    @GameTest(template = "empty5")
    public static void aBeamOnItsSideSetsYouDownWhereItEnds(GameTestHelper h) {
        for (Direction way : Direction.Plane.HORIZONTAL) {
            var beam = new Push.Beam(BlockPos.ZERO, way, 2.5F, 40);
            Vec3 out = Vec3.atLowerCornerOf(way.getNormal()), side = Vec3.atLowerCornerOf(way.getClockWise().getNormal());
            Vec3 at = Vec3.atCenterOf(BlockPos.ZERO).add(out.scale(3)).add(side.scale(1.5)).add(0, -1.2, 0), v = side.scale(0.5).add(0, 0.9, 0);
            int ticks = 0;
            for (; ticks < 200 && at.subtract(Vec3.atCenterOf(BlockPos.ZERO)).dot(out) < 40; ticks++) at = at.add(v = Push.motion(beam, at, v));
            Vec3 off = at.subtract(Vec3.atCenterOf(BlockPos.ZERO).add(out.scale(40)));
            h.assertTrue(ticks < 150 && off.length() < 0.3 && v.length() < 0.2, "going " + way + " it let go " + off + " off its end after " + ticks + " ticks at " + v);
        }
        h.succeed();
    }

    /** A shaft with floors at 5 and 10 over its crystal, each a ring round an opening of one block. */
    private static BlockPos shaft(GameTestHelper h) {
        BlockPos foot = new BlockPos(2, 2, 2);
        h.setBlock(foot.below(), ModGravity.UPFALL_CRYSTAL.get());
        h.setBlock(foot, ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.UP).setValue(UpfallClusterBlock.NATURAL, true)
                .setValue(UpfallClusterBlock.SPAN, 3).setValue(UpfallClusterBlock.SHAFT, true));
        for (int up : new int[] {4, 9})
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) h.setBlock(foot.offset(x, up, z), Blocks.PURPUR_BLOCK);
        h.setBlock(foot.offset(1, 7, 0), Blocks.PURPUR_BLOCK); // one step on the wall is no floor
        return h.absolutePos(foot);
    }

    @GameTest(template = "empty27")
    public static void aShaftsBeamStopsAtItsFloors(GameTestHelper h) {
        BlockPos foot = shaft(h);
        int y = foot.getY();
        double[] stops = Shaft.stops(h.getLevel(), foot, 12);
        h.assertTrue(java.util.Arrays.equals(stops, new double[] {y, y + 5, y + 10}), "stops at " + java.util.Arrays.toString(stops) + ", the crystal at " + y);
        h.setBlock(new BlockPos(2, 9, 2), Blocks.PURPUR_BLOCK);
        stops = Shaft.stops(h.getLevel(), foot, 12);
        h.assertTrue(stops.length == 2, "a floor over a block in the beam's way still counts: " + java.util.Arrays.toString(stops) + ", the crystal at " + y);
        h.succeed();
    }

    /** Lets a rider's speed alone move them, as in an open shaft; {@code keys}: 1 Jump, -1 Sneak. */
    private static Vec3 ride(Shaft.Rider r, Vec3 at, int keys, int ticks) {
        Vec3 v = Vec3.ZERO;
        for (int i = 0; i < ticks; i++) {
            Vec3 w = r.step(at.x, at.y, at.z, v, keys > 0 && i == 0, keys < 0 && i == 0);
            if (w == null) return at;
            v = w;
            at = at.add(v);
        }
        return at;
    }

    @GameTest(template = "empty5")
    public static void aShaftsBeamSetsYouDownAtEachFloor(GameTestHelper h) {
        Shaft.Rider r = new Shaft.Rider(BlockPos.ZERO, 12);
        r.stops = new double[] {0, 5, 10};
        Vec3 at = ride(r, new Vec3(0.6, 0, 0), 0, 60);
        h.assertTrue(Math.abs(at.y - 5) < 0.1 && at.horizontalDistance() < 0.2 && r.stands(), "stepping in brings one to " + at);
        at = ride(r, at, 0, 40);
        h.assertTrue(Math.abs(at.y - 5) < 0.1, "it does not hold one at the floor: " + at);
        at = ride(r, at, 1, 60);
        h.assertTrue(Math.abs(at.y - 10) < 0.1, "Jump brings one to " + at);
        at = ride(r, at, 1, 60);
        h.assertTrue(Math.abs(at.y - 10) < 0.1, "Jump at the last floor brings one to " + at);
        at = ride(r, at, -1, 60);
        h.assertTrue(Math.abs(at.y - 5) < 0.1, "Sneak brings one to " + at);
        at = ride(r, at, -1, 60);
        h.assertTrue(at.y < 0.9 && !r.stands(), "Sneak at the first floor brings one to " + at);
        h.assertTrue(ride(r, at, 0, 40).y < 0.9, "come down, one is lifted again at once");
        Shaft.Rider falling = new Shaft.Rider(BlockPos.ZERO, 12);
        falling.stops = r.stops;
        at = ride(falling, new Vec3(0.3, 8, 0.3), 0, 60);
        h.assertTrue(Math.abs(at.y - 5) < 0.1, "falling in brings one to " + at);
        h.succeed();
    }

    @GameTest(template = "empty27")
    public static void aShaftsBeamGuardsWhoRidesAndFlipsNobody(GameTestHelper h) {
        BlockPos foot = shaft(h);
        var p = TestPlayers.survivor(h, h.relativeVec(Vec3.atBottomCenterOf(foot).add(0, 7, 0)));
        h.runAfterDelay(10, () -> {
            h.assertFalse(Upfall.flipped(p), "it flips gravity");
            h.assertTrue(Upfall.carried(p), "the server does not know they are carried");
            h.assertFalse(p.hasEffect(MobEffects.SLOW_FALLING), "Slow Falling in the beam");
            var told = TestPlayers.sent(p, Push.Near.class);
            h.assertTrue(!told.isEmpty() && told.get(told.size() - 1).beams().stream().anyMatch(b -> b.shaft() && b.pos().equals(foot)), "their client was not told of the beam: " + told);
            p.moveTo(foot.getX() + 3.5, p.getY(), foot.getZ() + 0.5);
        });
        h.runAfterDelay(14, () -> {
            h.assertFalse(p.hasEffect(MobEffects.SLOW_FALLING), "Slow Falling on stepping off");
            h.succeed();
        });
    }
}
