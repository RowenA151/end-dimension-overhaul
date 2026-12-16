package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.mote.MoteSpawner;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.registry.ModTear;
import io.github.rowena151.endoverhaul.tear.DimensionalTearBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class TearGameTests {
    private static final BlockPos TEAR = new BlockPos(2, 1, 2);

    private static void tear(GameTestHelper h) {
        for (int i = 0; i < 3; i++) h.setBlock(TEAR.above(i), ModTear.DIMENSIONAL_TEAR.get());
    }

    @GameTest(template = "empty5", batch = "tear")
    public static void walkingThroughATearShiftsAPlayerThenPutsThemRight(GameTestHelper h) {
        tear(h);
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(TEAR));
        p.teleportTo(at.x, at.y, at.z);
        // Through the block's own hook, as walking in does.
        var state = h.getBlockState(TEAR);
        state.entityInside(h.getLevel(), h.absolutePos(TEAR), p);
        h.assertFalse(p.position().closerThan(at, 0.4), "the player was not shifted");
        h.assertTrue(Math.abs(p.getZ() - at.z) < 1.0E-6, "an X tear shifted the player across its face");
        h.assertTrue(DimensionalTearBlock.shifted(p), "the shift is not waiting to be put right");
        h.runAfterDelay(EndOverhaulConfig.tearCorrectTicks() + 2, () -> {
            h.assertFalse(DimensionalTearBlock.shifted(p), "the player was never put right");
            h.assertTrue(p.position().closerThan(at, 0.01), "the player was put back at " + p.position() + " not " + at);
            // Standing in the tear after being put right: no second shift for a while.
            state.entityInside(h.getLevel(), h.absolutePos(TEAR), p);
            h.assertFalse(DimensionalTearBlock.shifted(p), "the player was shifted again at once");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "tear")
    public static void aShiftNeverPassesThroughAWall(GameTestHelper h) {
        tear(h);
        // Walls a block away on both sides along the tear's face.
        for (int y = 1; y <= 3; y++) {
            h.setBlock(new BlockPos(1, y, 2), net.minecraft.world.level.block.Blocks.STONE);
            h.setBlock(new BlockPos(3, y, 2), net.minecraft.world.level.block.Blocks.STONE);
        }
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(TEAR));
        p.teleportTo(at.x, at.y, at.z);
        for (int i = 0; i < 20; i++)
            h.assertFalse(DimensionalTearBlock.skip(h.getLevel(), p, net.minecraft.core.Direction.Axis.X), "a shift went through a wall");
        h.assertTrue(p.position().closerThan(at, 0.01), "the player moved");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tear")
    public static void aTearCannotBeBrokenOrWalkedInto(GameTestHelper h) {
        tear(h);
        var s = h.getBlockState(TEAR);
        h.assertTrue(s.getDestroySpeed(h.getLevel(), h.absolutePos(TEAR)) < 0, "a tear can be mined");
        h.assertTrue(s.getCollisionShape(h.getLevel(), h.absolutePos(TEAR)).isEmpty(), "a tear has a body");
        h.getLevel().explode(null, h.absoluteVec(Vec3.atCenterOf(TEAR)).x, h.absoluteVec(Vec3.atCenterOf(TEAR)).y,
                h.absoluteVec(Vec3.atCenterOf(TEAR)).z, 4F, net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);
        h.assertBlockPresent(ModTear.DIMENSIONAL_TEAR.get(), TEAR);
        h.succeed();
    }

    // Alone: motes from the other mote tests' wells would count.
    @GameTest(template = "empty5", batch = "tear_motes")
    public static void motesGatherByATear(GameTestHelper h) {
        tear(h);
        BlockPos near = h.absolutePos(TEAR);
        int made = 0;
        for (int i = 0; i < 20 && made == 0; i++) made += MoteSpawner.trySpawn(h.getLevel(), near, false).size();
        h.assertTrue(made > 0, "no mote gathered by the tear");
        h.getLevel().getEntitiesOfClass(VoidMote.class, new AABB(near).inflate(40)).forEach(VoidMote::discard);
        h.succeed();
    }

    /** A 2-tall tear framed in Crying Obsidian (an X tear: frame to its east and west, and under and over it). */
    private static void framedTear(GameTestHelper h, boolean leaveGap) {
        for (int y = 2; y <= 3; y++) {
            h.setBlock(new BlockPos(2, y, 2), ModTear.DIMENSIONAL_TEAR.get());
            h.setBlock(new BlockPos(1, y, 2), net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
            if (!(leaveGap && y == 3)) h.setBlock(new BlockPos(3, y, 2), net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
        }
        for (int x = 1; x <= 3; x++) {
            h.setBlock(new BlockPos(x, 1, 2), net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
            h.setBlock(new BlockPos(x, 4, 2), net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
        }
    }

    @GameTest(template = "empty5", batch = "tear")
    public static void aFramedTearGivenARiftGateOpensIntoAPocketPortal(GameTestHelper h) {
        framedTear(h, false);
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.RIFT_GATE.get()));
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.NORTH, at, false);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        for (int y = 2; y <= 3; y++)
            h.assertBlockPresent(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get(), new BlockPos(2, y, 2));
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 2)).getValue(io.github.rowena151.endoverhaul.block.DeadPortalBlock.AXIS) == net.minecraft.core.Direction.Axis.X,
                "the portal turned across the tear");
        h.assertTrue(p.getMainHandItem().isEmpty(), "opening did not take the gate");
        h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(6)).isEmpty()
                && h.getBlockState(new BlockPos(2, 1, 1)).isAir(), "the gate placed itself as well");
        h.succeed();
    }

    /** Playtest: a tear says what it is waiting for (a frame, then a Rift Gate), and an empty hand on it changes nothing. */
    @GameTest(template = "empty5", batch = "tear")
    public static void aTearTellsAnEmptyHandWhatItNeeds(GameTestHelper h) {
        framedTear(h, true);
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        h.assertTrue(io.github.rowena151.endoverhaul.tear.DimensionalTearBlock.hintKey(h.getLevel(), at).endsWith("hint.bare"), "a tear with a gap in its frame does not ask for a frame");
        h.setBlock(new BlockPos(3, 3, 2), net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
        h.assertTrue(io.github.rowena151.endoverhaul.tear.DimensionalTearBlock.hintKey(h.getLevel(), at).endsWith("hint.framed"), "a framed tear does not ask for a Rift Gate");
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.NORTH, at, false);
        var result = p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        h.assertTrue(result.consumesAction(), "an empty hand on a tear did nothing: " + result);
        h.assertBlockPresent(ModTear.DIMENSIONAL_TEAR.get(), new BlockPos(2, 2, 2));
        // A block in hand is still set against it (the frame is built round the tear).
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN));
        var side = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.NORTH, at, false);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, side);
        h.assertBlockPresent(net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN, new BlockPos(2, 2, 1));
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "tear")
    public static void aTearWithAGapInItsFrameStaysATear(GameTestHelper h) {
        framedTear(h, true);
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.RIFT_GATE.get()));
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.NORTH, at, false);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        h.assertBlockPresent(ModTear.DIMENSIONAL_TEAR.get(), new BlockPos(2, 2, 2));
        h.assertTrue(p.getMainHandItem().getCount() == 1, "a failed opening took the gate");
        // A Broken gate is half of a live pair: refused even with a whole frame.
        h.setBlock(new BlockPos(3, 3, 2), net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.BROKEN_RIFT_GATE.get()));
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        h.assertBlockPresent(ModTear.DIMENSIONAL_TEAR.get(), new BlockPos(2, 2, 2));
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "first_tear")
    public static void theFirstAreDrawnToATear(GameTestHelper h) {
        tear(h);
        // Ground on both sides of the tear's face, where a First would stand.
        h.setBlock(new BlockPos(2, 0, 0), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(new BlockPos(2, 0, 4), net.minecraft.world.level.block.Blocks.STONE);
        var f = h.spawn(io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        f.setNoAi(true);
        Vec3 to = f.towardTear(h.getLevel());
        h.assertTrue(to != null, "the First noticed no tear");
        Vec3 t = h.absoluteVec(Vec3.atBottomCenterOf(TEAR));
        h.assertTrue(Math.abs(to.x - t.x) < 0.01 && Math.abs(Math.abs(to.z - t.z) - 2) < 0.01, "the First would stand at " + to + ", not beside the tear's face at " + t);
        // Raised beside the tear's top block, it still heads for the ground by the tear's foot.
        h.setBlock(new BlockPos(0, 1, 2), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(new BlockPos(0, 2, 2), net.minecraft.world.level.block.Blocks.STONE);
        Vec3 high = h.absoluteVec(new Vec3(0.5, 3, 2.5));
        f.moveTo(high.x, high.y, high.z);
        Vec3 again = f.towardTear(h.getLevel());
        h.assertTrue(again != null && Math.abs(again.y - t.y) < 0.01, "a raised First would stand at " + again + ", not at the tear's foot " + t.y);
        // No ground there: no spot.
        h.setBlock(new BlockPos(2, 0, 0), net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(new BlockPos(2, 0, 4), net.minecraft.world.level.block.Blocks.AIR);
        h.assertTrue(f.towardTear(h.getLevel()) == null, "a First would stand over nothing beside the tear");
        f.discard();
        h.succeed();
    }
}
