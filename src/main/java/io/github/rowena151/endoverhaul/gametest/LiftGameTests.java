package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lift.EndRodColumns;
import io.github.rowena151.endoverhaul.lift.LiftPadBlock;
import io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModLift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T15: the Lift Pad (Gravity lift) and End Rod light columns. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class LiftGameTests {
    private LiftGameTests() {}

    private static final BlockPos PAD = new BlockPos(2, 1, 2);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static void clearCeiling(GameTestHelper h, int fromY, int toY) {
        var level = h.getLevel();
        for (BlockPos q : BlockPos.betweenClosed(h.absolutePos(new BlockPos(-1, fromY, -1)), h.absolutePos(new BlockPos(5, toY, 5))))
            if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
    }

    /** Glass round the column so a mob can't wander out of it. */
    private static void shaft(GameTestHelper h, int fromY, int toY) {
        for (int y = fromY; y <= toY; y++)
            for (Direction d : Direction.Plane.HORIZONTAL) h.setBlock(PAD.atY(y).relative(d), Blocks.GLASS);
    }

    private static LiftPadBlockEntity pad(GameTestHelper h, BlockPos rel) {
        h.setBlock(rel, ModLift.LIFT_PAD.get());
        return (LiftPadBlockEntity) h.getBlockEntity(rel);
    }

    @GameTest(template = "empty5")
    public static void crouchUseFeedsOneLevel(GameTestHelper h) {
        floor(h);
        LiftPadBlockEntity pad = pad(h, PAD);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setShiftKeyDown(true);
        var hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(PAD)).add(0, 0.5, 0), Direction.UP, h.absolutePos(PAD), false);
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(pad.storedXp() == 0, "a player with no levels fed the pad");
        p.giveExperienceLevels(5);
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(p.experienceLevel == 4, "one level was not taken: " + p.experienceLevel);
        h.assertTrue(pad.storedXp() == p.getXpNeededForNextLevel(), "the pad holds " + pad.storedXp() + ", not one level's points");
        h.succeedWhen(() -> h.assertTrue(h.getBlockState(PAD).getValue(LiftPadBlock.POWERED), "a fed pad is not powered"));
    }

    @GameTest(template = "empty5")
    public static void columnStopsAtBlocksAndPadsAndRodsExtendIt(GameTestHelper h) {
        floor(h);
        LiftPadBlockEntity pad = pad(h, PAD);
        h.setBlock(PAD.above(3), Blocks.STONE);
        pad.rescan(h.getLevel());
        h.assertTrue(pad.height() == 2 && !pad.endsAtPad(), "column under a block is " + pad.height());
        h.setBlock(PAD.above(3), ModLift.LIFT_PAD.get());
        pad.rescan(h.getLevel());
        h.assertTrue(pad.height() == 2 && pad.endsAtPad(), "column under a pad: " + pad.height() + " " + pad.endsAtPad());
        int base = LiftPadBlockEntity.reach(h.getLevel(), h.absolutePos(PAD));
        h.setBlock(PAD.east(), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.EAST));
        h.setBlock(PAD.west(), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.WEST));
        h.setBlock(PAD.north(), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        int with = LiftPadBlockEntity.reach(h.getLevel(), h.absolutePos(PAD));
        h.assertTrue(base == EndOverhaulConfig.liftReach(), "base reach " + base);
        h.assertTrue(with == Math.min(EndOverhaulConfig.liftMaxReach(), base + 2 * EndOverhaulConfig.liftReachPerRod()),
                "two outward rods give " + with + " (a rod pointing up does not count)");
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 300)
    public static void aFedColumnCarriesAMobUpFreeAndLetsItDownWhenSpent(GameTestHelper h) {
        floor(h);
        clearCeiling(h, 5, 9);
        shaft(h, 2, 7);
        h.setBlock(PAD.above(7), Blocks.STONE);
        LiftPadBlockEntity pad = pad(h, PAD);
        pad.setStoredXp(100);
        Pig pig = h.spawn(EntityType.PIG, PAD.above());
        pig.setPersistenceRequired();
        double start = pig.getY();
        h.runAfterDelay(60, () -> {
            h.assertTrue(pig.getY() > start + 3.0, "the pig is at " + (pig.getY() - start) + " above the pad");
            h.assertTrue(pig.fallDistance == 0.0F, "the column did not cancel the fall");
            h.assertTrue(pad.storedXp() == 100, "a mob's ride used XP: " + pad.storedXp());
            pad.setStoredXp(0);
            h.runAfterDelay(3, () -> {
                h.assertTrue(h.getBlockState(PAD).getValue(LiftPadBlock.POWERED) && h.getBlockState(PAD).getValue(LiftPadBlock.SINKING),
                        "a spent pad with a rider aloft went straight out");
                h.succeedWhen(() -> {
                    h.assertTrue(pig.onGround() && pig.getY() < start + 0.5, "the pig was not let down: " + (pig.getY() - start));
                    h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the pig was hurt coming down");
                    h.assertFalse(h.getBlockState(PAD).getValue(LiftPadBlock.POWERED), "the spent pad stayed lit with nobody aloft");
                });
            });
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aPlayerRidingDrainsThePad(GameTestHelper h) {
        floor(h);
        LiftPadBlockEntity pad = pad(h, PAD);
        pad.setStoredXp(100);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(PAD.above()));
        p.teleportTo(at.x, at.y, at.z);
        h.succeedWhen(() -> h.assertTrue(pad.storedXp() < 100, "a player's ride used no XP"));
    }

    @GameTest(template = "empty5")
    public static void aNearlyFullPadGivesBackWhatDoesNotFit(GameTestHelper h) {
        floor(h);
        LiftPadBlockEntity pad = pad(h, PAD);
        int max = EndOverhaulConfig.liftMaxStoredXp();
        pad.setStoredXp(max - 3);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.giveExperienceLevels(20);
        LiftPadBlock.feed(h.getLevel(), h.absolutePos(PAD), p, pad);
        h.assertTrue(pad.storedXp() == max, "the pad holds " + pad.storedXp());
        h.assertTrue(p.experienceLevel == 19 && p.experienceProgress > 0.5F, "the rest of the level was not given back: level "
                + p.experienceLevel + " + " + p.experienceProgress);
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void anUnpoweredPadCarriesNothing(GameTestHelper h) {
        floor(h);
        shaft(h, 2, 3);
        pad(h, PAD);
        Pig pig = h.spawn(EntityType.PIG, PAD.above());
        double start = pig.getY();
        h.runAfterDelay(40, () -> {
            h.assertFalse(h.getBlockState(PAD).getValue(LiftPadBlock.POWERED), "an empty pad outside a domain is powered");
            h.assertTrue(pig.getY() < start + 0.6, "an unpowered pad lifted the pig");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aColumnEndingAtAPadHopsOntoIt(GameTestHelper h) {
        floor(h);
        clearCeiling(h, 5, 10);
        shaft(h, 2, 4);
        BlockPos top = PAD.above(4);
        pad(h, top);
        shaft(h, 6, 7);
        LiftPadBlockEntity pad = pad(h, PAD);
        pad.setStoredXp(100);
        Pig pig = h.spawn(EntityType.PIG, PAD.above());
        pig.setPersistenceRequired();
        h.succeedWhen(() -> h.assertTrue(Math.abs(pig.getY() - (h.absolutePos(top).getY() + 1)) < 0.05 && pig.onGround(),
                "the pig was not lifted onto the upper pad: y " + (pig.getY() - h.absolutePos(PAD).getY())));
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void crouchingOnTheUpperPadDropsYouDown(GameTestHelper h) {
        floor(h);
        clearCeiling(h, 5, 10);
        BlockPos top = PAD.above(4);
        pad(h, top);
        LiftPadBlockEntity pad = pad(h, PAD);
        pad.setStoredXp(100);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 on = Vec3.atBottomCenterOf(h.absolutePos(top.above()));
        p.teleportTo(on.x, on.y, on.z);
        p.setShiftKeyDown(true);
        h.succeedWhen(() -> h.assertTrue(p.getY() < h.absolutePos(top).getY() && p.getY() >= h.absolutePos(PAD).getY() + 1,
                "the crouching player did not drop into the column: y " + (p.getY() - h.absolutePos(PAD).getY())));
    }

    @GameTest(template = "empty5", timeoutTicks = 240)
    public static void endRodLightColumnSoftensAFall(GameTestHelper h) {
        floor(h);
        clearCeiling(h, 5, 30);
        for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(2, y, 2), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        h.assertTrue(EndRodColumns.lineLength(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2))) == 3, "the rod line is not 3 long");
        Pig soft = h.spawn(EntityType.PIG, new Vec3(1.5, 26, 2.5));
        Pig hard = h.spawn(EntityType.PIG, new Vec3(4.5, 26, 4.5));
        soft.setPersistenceRequired();
        hard.setPersistenceRequired();
        h.succeedWhen(() -> {
            h.assertTrue(soft.onGround() && soft.getY() < h.absolutePos(new BlockPos(0, 2, 0)).getY(), "the pig beside the rods has not landed");
            h.assertTrue(!hard.isAlive() || hard.getHealth() < hard.getMaxHealth(), "the control pig was not hurt: the drop is too short");
            h.assertTrue(soft.isAlive() && soft.getHealth() == soft.getMaxHealth(), "the light column did not soften the fall: " + soft.getHealth());
        });
    }
}
