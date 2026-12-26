package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.entity.VaulterLeap;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class VaulterGameTests {
    private VaulterGameTests() {}

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    /** Glass walls round the template up to {@code top} and no barrier ceiling: a shaft a Vaulter can leap straight up. */
    private static void shaft(GameTestHelper h, int top) {
        var level = h.getLevel();
        for (BlockPos q : BlockPos.betweenClosed(h.absolutePos(new BlockPos(-1, 1, -1)), h.absolutePos(new BlockPos(5, top + 1, 5))))
            if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        for (int y = 1; y <= top; y++)
            for (int x = 0; x < 5; x++)
                for (int z = 0; z < 5; z++)
                    if (x == 0 || z == 0 || x == 4 || z == 4) h.setBlock(new BlockPos(x, y, z), Blocks.GLASS);
    }

    /** A Vaulter at the template's centre, facing south (+z), its face toward relative z 4. */
    private static Vaulter vaulter(GameTestHelper h, double y, boolean noAi) {
        Vaulter v = ModVaulters.VAULTER.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, y, 2.5));
        v.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        v.setYBodyRot(0.0F);
        v.setYHeadRot(0.0F);
        v.setNoAi(noAi);
        v.setPersistenceRequired();
        h.getLevel().addFreshEntity(v);
        return v;
    }

    private static ServerPlayer survivor(GameTestHelper h, Vec3 rel) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(rel);
        p.teleportTo(at.x, at.y, at.z);
        return p;
    }

    private static void look(ServerPlayer p, Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
        p.setYHeadRot(p.getYRot()); // the view vector follows the head
    }

    @GameTest(template = "empty5", timeoutTicks = 300)
    public static void aVaulterRefusesDriftberriesUnderAStareAndTakesThemFromBehind(GameTestHelper h) {
        floor(h);
        Vaulter v = vaulter(h, 1.0, true);
        // In front of its face, looking it in the face: a stare. It will not eat.
        ServerPlayer p = survivor(h, new Vec3(2.5, 1.0, 4.6));
        look(p, v.facePosition());
        h.assertTrue(v.isStaredAtBy(p), "a player looking it in the face from in front is not staring at it");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModChorus.DRIFTBERRIES.get(), 64));
        for (int i = 0; i < 5; i++) p.interactOn(v, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 64, "it ate under a stare (" + (64 - p.getMainHandItem().getCount()) + " berries)");
        h.assertFalse(v.isTame(), "it was tamed under a stare");
        // From behind, looking at its body: no stare. Once it is over the fright it eats, and sooner or later a berry tames it.
        h.runAfterDelay(EndOverhaulConfig.vaulterSpookTicks() + 2, () -> fromBehind(h, v, p));
    }

    private static void fromBehind(GameTestHelper h, Vaulter v, ServerPlayer p) {
        Vec3 behind = h.absoluteVec(new Vec3(2.5, 1.0, 0.4));
        p.teleportTo(behind.x, behind.y, behind.z);
        look(p, v.position().add(0, 0.4, 0));
        h.assertFalse(v.isStaredAtBy(p), "a player behind it looking at its back counts as a stare");
        for (int i = 0; i < 60 && !v.isTame(); i++) p.interactOn(v, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount() < 64, "it took no berry from behind");
        h.assertTrue(v.isTame() && v.isOwnedBy(p), "60 Driftberries fed from behind did not tame it (tameChance " + EndOverhaulConfig.vaulterTameChance() + ")");
        var rider = h.getLevel().getServer().getAdvancements().get(io.github.rowena151.endoverhaul.EndOverhaul.id("a_patient_rider"));
        h.assertTrue(rider != null && p.getAdvancements().getOrStartProgress(rider).isDone(), "taming a Vaulter did not earn A Patient Rider");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aCarvedPumpkinIsNoStare(GameTestHelper h) {
        floor(h);
        Vaulter v = vaulter(h, 1.0, true);
        ServerPlayer p = survivor(h, new Vec3(2.5, 1.0, 4.6));
        look(p, v.facePosition());
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.CARVED_PUMPKIN));
        h.assertFalse(v.isStaredAtBy(p), "a player in a carved pumpkin stares it down");
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aFullChargeLeapsAboutFiveJumpsHighAndLandsUnhurt(GameTestHelper h) {
        floor(h);
        shaft(h, 14);
        Vaulter v = vaulter(h, 1.0, false);
        v.setTame(true, false);
        v.setOrderedToSit(true); // no wandering
        double[] start = {Double.NaN}, peak = {0};
        h.runAfterDelay(5, () -> {
            start[0] = v.getY();
            v.leap(1.0);
        });
        h.onEachTick(() -> {
            if (!Double.isNaN(start[0])) peak[0] = Math.max(peak[0], v.getY() - start[0]);
        });
        double expect = VaulterLeap.height(VaulterLeap.up(1.0, EndOverhaulConfig.vaulterLeapMultiple()));
        h.succeedWhen(() -> {
            h.assertTrue(!Double.isNaN(start[0]) && peak[0] > 0.5 && !v.isLeaping() && v.onGround(), "still in the air");
            h.assertTrue(peak[0] >= expect * 0.85, "a full leap rose " + peak[0] + " blocks, expected about " + expect);
            h.assertTrue(v.getHealth() >= v.getMaxHealth(), "it was hurt landing: " + v.getHealth());
            v.discard();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 100, batch = "vaulter_leap")
    public static void aTapLeapsOnlyAboutOneJump(GameTestHelper h) {
        floor(h);
        shaft(h, 8);
        Vaulter v = vaulter(h, 1.0, false);
        v.setTame(true, false);
        v.setOrderedToSit(true);
        double[] start = {Double.NaN}, peak = {0};
        h.runAfterDelay(5, () -> {
            start[0] = v.getY();
            v.leap(0.0);
        });
        h.onEachTick(() -> {
            if (!Double.isNaN(start[0])) peak[0] = Math.max(peak[0], v.getY() - start[0]);
        });
        h.succeedWhen(() -> {
            h.assertTrue(!Double.isNaN(start[0]) && peak[0] > 0.5 && !v.isLeaping() && v.onGround(), "still in the air");
            h.assertTrue(peak[0] < 2.0, "a tap rose " + peak[0] + " blocks");
            v.discard();
        });
    }

    /** In water over its rider's head it throws them off, as a horse does, and comes up: it used to sink and drown with them. */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aRiddenVaulterDoesNotDrownWithItsRider(GameTestHelper h) {
        floor(h);
        shaft(h, 8);
        for (BlockPos b : BlockPos.betweenClosed(1, 1, 1, 3, 5, 3)) h.setBlock(b, net.minecraft.world.level.block.Blocks.WATER);
        ServerPlayer p = survivor(h, new Vec3(2.5, 1.0, 2.5));
        Vaulter v = vaulter(h, 1.0, false);
        v.tame(p);
        p.startRiding(v, true);
        h.assertTrue(p.getVehicle() == v, "the player is not riding");
        h.succeedWhen(() -> {
            if (p.isPassenger()) p.doTick(); // a test's player on a mount isn't ticked in full, and doesn't notice the water
            h.assertTrue(p.getVehicle() == null, "it keeps its rider under water");
            h.assertTrue(v.getY() > h.absoluteVec(new Vec3(0, 4, 0)).y, "it stays down at " + (v.getY() - h.absoluteVec(Vec3.ZERO).y));
            v.discard();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aVaulterAndItsRiderFallUnhurt(GameTestHelper h) {
        floor(h);
        shaft(h, 16);
        // A wild one (its rider does not steer it, so the server moves it) dropped from 14 blocks with a rider on.
        Vaulter v = vaulter(h, 15.0, false);
        ServerPlayer p = survivor(h, new Vec3(2.5, 16.0, 2.5));
        p.startRiding(v, true);
        h.assertTrue(p.getVehicle() == v, "the player is not riding");
        h.succeedWhen(() -> {
            h.assertTrue(v.onGround() && v.getY() < h.absoluteVec(new Vec3(0, 2, 0)).y, "it has not come down");
            h.assertTrue(v.getHealth() >= v.getMaxHealth(), "the fall hurt it: " + v.getHealth());
            h.assertTrue(p.getHealth() >= p.getMaxHealth(), "the fall hurt its rider: " + p.getHealth());
            p.stopRiding();
            v.discard();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 120)
    public static void aRiderHoldingJumpLightsTheNubsAndLetsGoToLeap(GameTestHelper h) {
        floor(h);
        Vaulter v = vaulter(h, 1.0, false);
        ServerPlayer p = survivor(h, new Vec3(2.5, 1.0, 0.4));
        int full = EndOverhaulConfig.vaulterChargeTicks();
        h.runAfterDelay(5, () -> {
            v.tame(p);
            p.interactOn(v, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getVehicle() == v && v.getControllingPassenger() == p, "an empty hand did not mount the tamed Vaulter");
            p.setJumping(true);
        });
        int[] seen = {0};
        h.onEachTick(() -> seen[0] = Math.max(seen[0], v.litNubs()));
        h.runAfterDelay(5 + full / 2, () -> {
            int lit = v.litNubs();
            h.assertTrue(lit > 0 && lit < Vaulter.NUBS, "half a charge lit " + lit + " of " + Vaulter.NUBS + " nubs");
        });
        h.runAfterDelay(5 + full + 5, () -> {
            h.assertTrue(v.litNubs() == Vaulter.NUBS, "a full charge lit " + v.litNubs() + " nubs");
            p.setJumping(false);
        });
        h.runAfterDelay(5 + full + 7, () -> {
            h.assertTrue(v.charge() == 0, "the charge was not spent on letting go");
            h.assertTrue(v.phase() == Vaulter.RISING, "letting go did not leap (phase " + v.phase() + ")");
            p.stopRiding();
            v.discard();
            h.succeed();
        });
    }

    /** T22c (docs/19): inside a Drift field a leap goes out faster, so with the field's low gravity it carries about twice as far. */
    @GameTest(template = "empty5", timeoutTicks = 40)
    public static void aLeapInADriftFieldGoesOutFaster(GameTestHelper h) {
        floor(h);
        Vaulter plain = vaulter(h, 1.0, true), drift = vaulter(h, 1.0, true);
        var g = drift.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        g.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(io.github.rowena151.endoverhaul.shelf.DriftFields.MODIFIER,
                EndOverhaulConfig.shelfGravity() - 1.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        h.assertTrue(drift.inDriftField() && !plain.inDriftField(), "the field's gravity is not seen");
        plain.leap(1.0);
        drift.leap(1.0);
        double a = plain.getDeltaMovement().horizontalDistance(), b = drift.getDeltaMovement().horizontalDistance();
        h.assertTrue(Math.abs(b - a * EndOverhaulConfig.vaulterDriftLeapForward()) < 1.0E-3, "a leap in a field went out at " + b + ", a plain one at " + a);
        // With the field's gravity, the leap carries about twice as far as on plain ground.
        double up = VaulterLeap.up(1.0, EndOverhaulConfig.vaulterLeapMultiple());
        double far = flatDistance(up, b, EndOverhaulConfig.shelfGravity()), near = flatDistance(up, a, 1.0);
        h.assertTrue(far > near * 1.7 && far < near * 2.6, "a field leap carries " + far + " blocks, a plain one " + near);
        plain.discard();
        drift.discard();
        h.succeed();
    }

    /** A leap's distance over level ground at {@code gravity} times normal (the Vaulter's own drag and glide). */
    private static double flatDistance(double up, double forward, double gravity) {
        double y = 0, x = 0;
        for (int t = 0; t < 4000; t++) {
            if (up < 0 && y + up <= 0) break;
            y += up;
            x += forward;
            up = VaulterLeap.glide((up - VaulterLeap.GRAVITY * gravity) * VaulterLeap.VERTICAL_DRAG, EndOverhaulConfig.vaulterGlideFallSpeed());
            forward *= EndOverhaulConfig.vaulterAirDrag();
        }
        return x;
    }

    /** T22c (docs/19): a tamed Vaulter that falls into the void comes back, without its rider, to the last ground it stood on. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aTamedVaulterThatFallsIntoTheVoidComesBackToItsLastGround(GameTestHelper h) {
        floor(h);
        Vaulter v = vaulter(h, 1.0, false);
        v.setTame(true, false);
        v.setOrderedToSit(true);
        Vaulter wild = vaulter(h, 1.0, true);
        ServerPlayer p = survivor(h, new Vec3(2.5, 1, 2.5));
        h.runAfterDelay(25, () -> {
            BlockPos ground = v.blockPosition();
            p.startRiding(v, true);
            // Thrown off over the void and falling out of the world.
            Vec3 drop = h.absoluteVec(new Vec3(2.5, -40, 2.5));
            v.teleportTo(drop.x, drop.y, drop.z);
            h.assertFalse(v.hurt(v.damageSources().fellOutOfWorld(), 4.0F), "the void hurt a tamed Vaulter");
            int left = v.returningTicks();
            h.assertTrue(left == EndOverhaulConfig.vaulterReturnTicks(), "it is not on its way back: " + left);
            h.assertTrue(p.getVehicle() == null, "its rider went with it");
            h.assertTrue(v.isInvisible() && v.blockPosition().equals(ground), "it is not away on its last ground: " + v.blockPosition() + " vs " + ground);
            h.assertTrue(v.mobInteract(p, InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.PASS, "it can be used while away");
            for (int i = 0; i < left; i++) v.tick();
            h.assertTrue(v.returningTicks() == 0 && !v.isInvisible() && !v.isNoAi() && v.blockPosition().equals(ground), "it did not come back: " + v.blockPosition());
            // A wild one is not kept.
            float before = wild.getHealth();
            wild.invulnerableTime = 0;
            h.assertTrue(wild.hurt(wild.damageSources().fellOutOfWorld(), 4.0F) && wild.getHealth() < before && wild.returningTicks() == 0, "the void spared a wild Vaulter");
            v.discard();
            wild.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }
}
