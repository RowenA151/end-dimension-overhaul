package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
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
            p.setOnGround(true);
            run(h, p, 1);
            h.assertFalse(p.hasEffect(MobEffects.SLOW_FALLING), "still floating after landing");
            var next = new net.neoforged.neoforge.event.entity.living.LivingFallEvent(p, 80F, 1F);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(next);
            h.assertTrue(next.getDistance() == 80F, "the fall after landing was still guarded: " + next.getDistance());
            h.succeed();
        });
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
}
