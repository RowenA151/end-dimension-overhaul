package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.gravity.Lightness;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.gravity.UpfallCrystalBlock;
import io.github.rowena151.endoverhaul.gravity.UpfallCrystalBlock.Part;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The low gravity round Upfall and Shelf Crystal blocks (Rowen, 2026-12-28), in the game tests' own dimension: the Overworld. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class LightnessGameTests {
    private LightnessGameTests() {}

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static void part(GameTestHelper h, BlockPos at, Part is) {
        h.assertBlockProperty(at, UpfallCrystalBlock.PART, is);
    }

    @GameTest(template = "empty5", batch = "lightNear")
    public static void eitherCrystalLightensWhoeverIsNearItAndNoLonger(GameTestHelper h) {
        floor(h);
        BlockPos at = new BlockPos(0, 1, 2);
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 1, 2));
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, 1, 3.5));
        double whole = pig.getGravity(), wait = GravityConfig.lightCheckTicksCreatures() + 2;
        h.assertTrue(!Lightness.on(pig) && !Lightness.on(p), "light with no crystal about");
        h.setBlock(at, ModGravity.UPFALL_CRYSTAL.get());
        h.startSequence().thenIdle((int) wait).thenExecute(() -> {
            h.assertTrue(Math.abs(pig.getGravity() - whole * GravityConfig.lightGravity()) < 1e-6, "a pig by the crystal weighs " + pig.getGravity());
            h.assertTrue(Math.abs(p.getGravity() - whole * GravityConfig.lightGravity()) < 1e-6, "a player by the crystal weighs " + p.getGravity());
            h.setBlock(at, Blocks.AIR);
        }).thenIdle((int) wait).thenExecute(() -> {
            h.assertTrue(pig.getGravity() == whole && p.getGravity() == whole, "still light with the crystal gone");
            h.setBlock(at, ModShelf.SHELF_CRYSTAL.get());
        }).thenIdle((int) wait).thenExecute(() -> h.assertTrue(Lightness.on(pig) && Lightness.on(p), "Shelf Crystal lightens nobody")).thenSucceed();
    }

    @GameTest(template = "empty5", batch = "lightReach")
    public static void moreCrystalReachesFurtherUpToItsMost(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        var level = h.getLevel();
        h.setBlock(at, ModGravity.UPFALL_CRYSTAL.get());
        Vec3 top = Vec3.atCenterOf(h.absolutePos(at)).add(0, 0.5, 0);
        double one = GravityConfig.lightReach(), most = GravityConfig.lightReachMost();
        h.assertTrue(Lightness.at(level, top.add(0, one - 0.1, 0)), "one crystal reaches less than its reach");
        h.assertFalse(Lightness.at(level, top.add(0, one + 0.1, 0)), "one crystal reaches further than its reach");
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                for (int y = 0; y < 2; y++) h.setBlock(new BlockPos(x, y, z), ModGravity.UPFALL_CRYSTAL.get());
        h.assertTrue(Math.abs(Lightness.reachOf(level, h.absolutePos(at)) - most) < 1e-6, "fifty of them reach " + Lightness.reachOf(level, h.absolutePos(at)));
        h.assertTrue(Lightness.at(level, top.add(0, one + 1, 0)), "many crystals reach no further than one");
        h.assertFalse(Lightness.at(level, top.add(0, most + 0.1, 0)), "many crystals reach past the most");
        h.succeed();
    }

    /** From high enough to kill it three times over, straight into the field at full speed. */
    @GameTest(template = "empty5", batch = "lightFall", timeoutTicks = 200, skyAccess = true)
    public static void aLongFallBesideACrystalHurtsNobody(GameTestHelper h) {
        floor(h);
        h.setBlock(new BlockPos(0, 1, 2), ModGravity.UPFALL_CRYSTAL.get());
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, new Vec3(2.5, 36, 2.5));
        h.succeedWhen(() -> {
            h.assertTrue(pig.isAlive(), "the fall killed it");
            h.assertTrue(pig.onGround(), "it has not landed");
            h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the fall hurt it: " + pig.getHealth());
        });
    }

    @GameTest(template = "empty5", batch = "lightRider")
    public static void aRiderIsLightAsItsMountIs(GameTestHelper h) {
        floor(h);
        h.setBlock(new BlockPos(0, 1, 2), ModGravity.UPFALL_CRYSTAL.get());
        var cart = h.spawn(EntityType.MINECART, new BlockPos(2, 1, 2));
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 1, 2));
        pig.startRiding(cart, true);
        h.runAfterDelay(GravityConfig.lightCheckTicksCreatures() + 2, () -> {
            h.assertTrue(pig.isPassenger() && Lightness.on(pig), "a rider by the crystal is not light");
            h.succeed();
        });
    }

    /** A flip goes before it: they never add up. */
    @GameTest(template = "empty5", batch = "lightFlip")
    public static void aFlipGoesBeforeIt(GameTestHelper h) {
        floor(h);
        h.setBlock(new BlockPos(2, 4, 2), Blocks.STONE);
        h.setBlock(new BlockPos(2, 3, 2), ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.DOWN));
        h.setBlock(new BlockPos(0, 1, 2), ModGravity.UPFALL_CRYSTAL.get());
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, 1, 2.5));
        h.runAfterDelay(20, () -> {
            h.assertTrue(p.getGravity() < 0, "the player under the cluster did not flip: " + p.getGravity());
            h.assertFalse(Lightness.on(p), "the crystal lightens someone who is flipped");
            h.destroyBlock(new BlockPos(2, 3, 2));
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "lightParts")
    public static void stackedCrystalIsOneCrystal(GameTestHelper h) {
        floor(h);
        Block crystal = ModGravity.UPFALL_CRYSTAL.get();
        BlockPos a = new BlockPos(2, 1, 2);
        h.setBlock(a, ModGravity.UPFALL_CRYSTAL.get().fit(h.getLevel(), h.absolutePos(a))); // as a player sets it down
        part(h, a, Part.STUB);
        h.setBlock(a.above(), crystal);
        h.setBlock(a.above(2), crystal);
        part(h, a, Part.FOOT);
        part(h, a.above(), Part.SHAFT);
        part(h, a.above(2), Part.TIP);
        h.setBlock(a.above(3), ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.UP));
        part(h, a.above(2), Part.BROKEN);
        h.assertBlockPresent(ModGravity.UPFALL_CLUSTER.get(), a.above(3));
        h.setBlock(a.above(3), Blocks.AIR);
        h.setBlock(a.above(2), Blocks.AIR);
        part(h, a.above(), Part.TIP);
        // as world gen sets it: nobody is told, then all of it is fitted
        List<BlockPos> hung = List.of(new BlockPos(0, 3, 0), new BlockPos(0, 2, 0), new BlockPos(0, 1, 0)).stream().map(h::absolutePos).toList();
        h.setBlock(new BlockPos(0, 4, 0), Blocks.STONE);
        h.setBlock(new BlockPos(0, 0, 0), Blocks.AIR);
        for (BlockPos p : hung) h.getLevel().setBlock(p, crystal.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        UpfallCrystalBlock.fit(h.getLevel(), hung);
        part(h, new BlockPos(0, 3, 0), Part.HEAD);
        part(h, new BlockPos(0, 2, 0), Part.SHAFT);
        part(h, new BlockPos(0, 1, 0), Part.DROP);
        h.succeed();
    }
}
