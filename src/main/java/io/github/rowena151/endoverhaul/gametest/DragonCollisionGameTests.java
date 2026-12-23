package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DragonCollisionConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonCollision;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Change plan Dec 21 (dragon track, PR 1): the dragon's solid body. Rowen's notes 8 and 11: it "can't go through walls
 * and blocks so easily". Its hull stops at obsidian and every other wall, it never breaks a block, it climbs over a wall
 * in its way, and a charge into one staggers it. Eyrie and wild dragons alike. Walls are built high over the test
 * (away from the templates) and taken down after.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DragonCollisionGameTests {
    private DragonCollisionGameTests() {}

    /** Height over the template the dragons fly at, clear of every other test. */
    private static final int UP = 60;
    /** How far ahead of the dragon's centre the walls stand. */
    private static final int AHEAD = 12;

    /** A dragon with no AI of its own, facing +x (yaw 90), high over the template. */
    private static ClusterDragon dragon(GameTestHelper h) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), new BlockPos(2, UP, 2));
        d.setNoAi(true);
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 1, 2)));
        d.setYRot(90.0F);
        d.setHullYaw(90.0F);
        d.setDeltaMovement(Vec3.ZERO);
        return d;
    }

    /** A wall across +x, {@code AHEAD} blocks in front of the dragon: x one block thick, z -8..8, y -3..8 round its feet. */
    private static List<BlockPos> wall(GameTestHelper h, ClusterDragon d, Block block) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos at = d.blockPosition();
        for (int z = -8; z <= 8; z++)
            for (int y = -3; y <= 8; y++) {
                BlockPos p = at.offset(AHEAD, y, z);
                h.getLevel().setBlockAndUpdate(p, block.defaultBlockState());
                out.add(p);
            }
        return out;
    }

    private static void takeDown(GameTestHelper h, List<BlockPos> wall) {
        for (BlockPos p : wall) h.getLevel().setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
    }

    private static boolean intact(GameTestHelper h, List<BlockPos> wall, Block block) {
        for (BlockPos p : wall)
            if (!h.getLevel().getBlockState(p).is(block)) return false;
        return true;
    }

    /** The front of its hull (it may have turned while its probes steered it). */
    private static double front(ClusterDragon d) {
        double x = -Double.MAX_VALUE;
        for (var b : DragonCollision.hull(d)) x = Math.max(x, b.maxX);
        return x;
    }

    /** The face of the wall the dragon flies at. */
    private static double face(ClusterDragon d) {
        return d.blockPosition().getX() + AHEAD;
    }

    @GameTest(template = "empty5")
    public static void itCannotFlyThroughObsidian(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        List<BlockPos> wall = wall(h, d, Blocks.OBSIDIAN);
        double face = face(d);
        try {
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(1.5, 0, 0));
            h.assertTrue(front(d) <= face + 1.0E-3, "its nose went " + (front(d) - face) + " into the obsidian");
            h.assertTrue(front(d) > face - 1.0, "it stopped short of the wall, at " + (face - front(d)));
            h.assertFalse(DragonCollision.embedded(d), "its hull is in the wall");
            h.assertTrue(intact(h, wall, Blocks.OBSIDIAN), "the wall was broken");
        } finally {
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }

    /** Playtest, 2026-12-22: a wall took its speed each tick, so it never looked wedged and hung beside its nest for good. */
    @GameTest(template = "empty5")
    public static void heldByAWallShortOfWhereItFliesItIsWedged(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        List<BlockPos> wall = wall(h, d, Blocks.OBSIDIAN);
        try {
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(1.5, 0, 0));
            var phases = d.getPhaseManager();
            var charge = net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER;
            phases.setPhase(charge);
            phases.getPhase(charge).setTarget(d.position().add(40, 0, 0));
            d.setStuckTicks(0);
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(0.05, 0, 0));
            h.assertTrue(d.stuckTicks() >= 14, "held for 15 ticks, it counts " + d.stuckTicks());
            phases.getPhase(charge).setTarget(d.position().add(2, 0, 0));
            d.setStuckTicks(0);
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(0.05, 0, 0));
            h.assertTrue(d.stuckTicks() == 0, "where it was flying, it counts as wedged");
        } finally {
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }

    /** Smoke seed 77, 2026-12-22: under a floating islet it could only climb, so it hung there up to 13 s with open air beside it. */
    @GameTest(template = "empty5")
    public static void wedgedUnderAnIsletItBacksOffIntoOpenAir(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        List<BlockPos> rock = wall(h, d, Blocks.END_STONE);
        BlockPos at = d.blockPosition();
        for (int x = -10; x <= AHEAD; x++)
            for (int z = -8; z <= 8; z++) {
                BlockPos p = at.offset(x, 5, z);
                h.getLevel().setBlockAndUpdate(p, Blocks.END_STONE.defaultBlockState());
                rock.add(p);
            }
        try {
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(1.5, 0.5, 0));
            Vec3 held = d.position();
            var phases = d.getPhaseManager();
            var charge = net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER;
            phases.setPhase(charge);
            phases.getPhase(charge).setTarget(held.add(40, 0, 0));
            d.setStuckTicks(0);
            double away = 0;
            for (int i = 0; i < 40; i++) {
                d.move(MoverType.SELF, new Vec3(0.05, 0, 0)); // slower than what staggers it
                h.assertFalse(d.slippingThrough(), "it slips through the rock with open air beside it");
                h.assertFalse(DragonCollision.embedded(d), "it backed off into the rock");
                away = Math.max(away, d.position().distanceTo(held));
            }
            h.assertTrue(away > 4, "after 40 ticks it had only got " + away + " blocks off");
            // a corner it keeps coming back to: after a few tries it slips free, so it is never trapped for good
            for (int i = d.backOffsLately(); i < io.github.rowena151.endoverhaul.config.DragonCollisionConfig.backOffTries(); i++) d.backOff(new Vec3(0, -0.5, 0), 1);
            d.backOff(Vec3.ZERO, 0);
            d.setPos(held);
            d.setHullYaw(90.0F);
            d.setYRot(90.0F);
            d.setStuckTicks(0);
            for (int i = 0; i < 100 && !d.slippingThrough(); i++) {
                d.move(MoverType.SELF, new Vec3(0.05, 0, 0));
                h.assertTrue(d.backingOff() == null, "it backs off the same corner for ever");
            }
            h.assertTrue(d.slippingThrough(), "after backing off a corner as often as it may, it never slips free of it");
        } finally {
            takeDown(h, rock);
            d.discard();
        }
        h.succeed();
    }

    /** Smoke seed 9001, 2026-12-23: it rose under its nest's ribs, turned, and with every straight way shut pushed at the bone until it slipped through. */
    @GameTest(template = "empty5")
    public static void shutInEveryWayItGoesBackTheWayItCame(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        BlockPos at = d.blockPosition();
        Vec3 pocket = d.position(), start = pocket.add(-6, 6, 0);
        List<BlockPos> rock = new ArrayList<>();
        try {
            d.setPos(start);
            d.setHullYaw(90.0F);
            for (int i = 0; i < 30; i++) d.move(MoverType.SELF, new Vec3(0.2, -0.2, 0));
            h.assertTrue(d.position().distanceTo(pocket) < 0.1, "nothing in its way, it stopped at " + d.position());
            // a floor, walls round it, and a rib over its nose: up, down and level it gets no 3 blocks, but aslant it came in
            for (int x = -10; x <= 11; x++)
                for (int z = -8; z <= 8; z++)
                    for (int y = -2; y <= 6; y++) {
                        boolean floor = y == -2, side = Math.abs(z) >= 4 && y <= 3, front = x >= 9 && y <= 3, back = x <= -7 && y == 0;
                        boolean rib = x == 7 && y == 5 && Math.abs(z) <= 5;
                        if (!floor && !side && !front && !back && !rib) continue;
                        BlockPos p = at.offset(x, y, z);
                        h.getLevel().setBlockAndUpdate(p, Blocks.END_STONE.defaultBlockState());
                        rock.add(p);
                    }
            h.assertFalse(DragonCollision.embedded(d), "the pocket is too small for it");
            var phases = d.getPhaseManager();
            var charge = net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER;
            phases.setPhase(charge);
            phases.getPhase(charge).setTarget(pocket.add(40, 0, 0));
            boolean back = false;
            for (int i = 0; i < 120 && (!back || d.retracing()); i++) {
                d.move(MoverType.SELF, new Vec3(0.05, 0, 0)); // slower than what staggers it
                back |= d.retracing();
                h.assertFalse(d.slippingThrough(), "it slips through the rock though the way it came is open");
                h.assertFalse(DragonCollision.embedded(d), "it backed out into the rock");
            }
            h.assertTrue(back, "shut in, it never went back the way it came: held " + d.stuckTicks() + " ticks, backed off " + d.backOffsLately() + " times, " + d.position().subtract(pocket) + " off");
            h.assertTrue(d.position().distanceTo(start) < 1.5, "it is not out where it came in, but " + d.position().distanceTo(start) + " blocks off");
        } finally {
            takeDown(h, rock);
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void itNeverBreaksAWallItCouldOnceFlyThrough(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        List<BlockPos> wall = wall(h, d, Blocks.END_STONE);
        double face = face(d);
        try {
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(1.5, 0.05, 0));
            h.assertTrue(front(d) <= face + 1.0E-3, "it went through End Stone");
            h.assertTrue(intact(h, wall, Blocks.END_STONE), "it broke the End Stone (dragonCollision.breakBlocks is off)");
        } finally {
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aWildDragonIsSolidAtItsOwnSize(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        d.setWild(1);
        List<BlockPos> wall = wall(h, d, Blocks.OBSIDIAN);
        double face = face(d), nose = DragonCollision.dims(d).nose();
        try {
            h.assertTrue(nose < DragonCollisionConfig.hullNose(), "a wild dragon's hull is not scaled down");
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(1.5, 0, 0));
            h.assertTrue(front(d) <= face + 1.0E-3, "a wild dragon went through obsidian");
            h.assertTrue(front(d) > face - 1.0, "a wild dragon stopped short (its full-size hull?)");
        } finally {
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aTurnThatWouldSwingItsBodyIntoAWallIsRefused(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        // a wall running along x, 4 blocks to its +z side: clear of its 4.6-wide body facing +x, in the way facing +z
        List<BlockPos> wall = new ArrayList<>();
        BlockPos at = d.blockPosition();
        for (int x = -8; x <= 8; x++)
            for (int y = -2; y <= 6; y++) {
                BlockPos p = at.offset(x, y, 4);
                h.getLevel().setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
                wall.add(p);
            }
        try {
            d.move(MoverType.SELF, Vec3.ZERO);
            h.assertFalse(DragonCollision.embedded(d), "it starts inside the wall");
            d.setYRot(180.0F); // to face +z, into the wall
            d.move(MoverType.SELF, Vec3.ZERO);
            h.assertTrue(Math.abs(d.getYRot() - 90.0F) < 1.0E-3, "it turned its body into the wall (yaw " + d.getYRot() + ")");
            h.assertFalse(DragonCollision.embedded(d), "its hull is in the wall");
        } finally {
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aChargeIntoAWallStaggersItAndItTakesMoreDamage(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        List<BlockPos> wall = wall(h, d, Blocks.OBSIDIAN);
        try {
            d.getPhaseManager().setPhase(EnderDragonPhase.CHARGING_PLAYER);
            h.assertTrue(d.isRamming(), "a charge is not ramming");
            for (int i = 0; i < 20 && !d.isStaggered(); i++) d.move(MoverType.SELF, new Vec3(1.2, 0, 0));
            h.assertTrue(d.isStaggered(), "a charge into obsidian did not stagger it");
            h.assertTrue(d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOVERING, "a staggered dragon is not hanging dazed");
            h.assertTrue(d.staggerLeft() == DragonCollisionConfig.staggerTicks(), "stagger lasts " + d.staggerLeft());
            h.assertFalse(d.isRamming(), "it rams on while staggered");
            var p = h.makeMockServerPlayerInLevel();
            float before = d.getHealth();
            d.hurt(d.head, h.getLevel().damageSources().playerAttack(p), 4.0F);
            float lost = before - d.getHealth();
            float want = 4.0F * (float) DragonCollisionConfig.staggerDamageMultiplier();
            h.assertTrue(Math.abs(lost - want) < 0.01F, "a staggered dragon lost " + lost + " to a 4 hit, not " + want);
            p.discard();
        } finally {
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aSlowBumpOutsideAChargeNeverStaggers(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        List<BlockPos> wall = wall(h, d, Blocks.OBSIDIAN);
        try {
            d.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(1.2, 0, 0));
            h.assertFalse(d.isStaggered(), "flying its circle into a wall staggered it");
        } finally {
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void itsProbesSeeAWallAhead(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        var dims = DragonCollision.dims(d);
        double[] clear = DragonCollision.probe(d, dims);
        h.assertTrue(clear[0] == 1.0 && clear[1] == 1.0 && clear[2] == 1.0, "probes hit something in an empty sky");
        List<BlockPos> wall = wall(h, d, Blocks.OBSIDIAN);
        try {
            clear = DragonCollision.probe(d, dims);
            h.assertTrue(clear[0] < 1.0, "the nose probe missed a wall " + (AHEAD - dims.nose()) + " ahead");
            h.assertTrue(clear[1] < 1.0 && clear[2] < 1.0, "a wing probe missed a wall across its whole span");
        } finally {
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }

    /** With its own AI flying at a point past a wall, it climbs over (or stops at) the wall: never through it. */
    @GameTest(template = "empty5", timeoutTicks = 140)
    public static void flyingAtAWallItPullsUpAndNeverPassesThrough(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        List<BlockPos> wall = wall(h, d, Blocks.END_STONE);
        d.setNoAi(false);
        d.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        Vec3 past = d.position().add(AHEAD + 20, 0, 0);
        if (d.getPhaseManager().getCurrentPhase() instanceof io.github.rowena151.endoverhaul.mixin.DragonHoverAccessor hover) hover.endoverhaul$setTargetLocation(past);
        double startY = d.getY();
        boolean[] climbed = {false};
        h.onEachTick(() -> {
            if (d.isRemoved()) return;
            if (DragonCollision.embedded(d)) {
                takeDown(h, wall);
                d.discard();
                h.fail("its hull went into the wall at " + d.position());
            }
            if (d.getY() > startY + 1.0) climbed[0] = true;
        });
        h.runAfterDelay(90, () -> {
            boolean whole = intact(h, wall, Blocks.END_STONE);
            takeDown(h, wall);
            d.discard();
            h.assertTrue(whole, "it broke the wall");
            h.assertTrue(climbed[0], "it never pulled up before the wall");
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void withTheSwitchOffItIsAGhostAsBefore(GameTestHelper h) {
        ClusterDragon d = dragon(h);
        List<BlockPos> wall = wall(h, d, Blocks.OBSIDIAN);
        double face = face(d);
        DragonCollisionConfig.enabledOverride = false;
        try {
            for (int i = 0; i < 15; i++) d.move(MoverType.SELF, new Vec3(1.5, 0, 0));
            h.assertTrue(front(d) > face + 1.0, "with dragonCollision.enabled off it still stopped at the wall");
        } finally {
            DragonCollisionConfig.enabledOverride = null;
            takeDown(h, wall);
            d.discard();
        }
        h.succeed();
    }
}
