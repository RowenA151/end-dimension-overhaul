package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock;
import io.github.rowena151.endoverhaul.chorus.GroveWither;
import io.github.rowena151.endoverhaul.chorus.ParasolTree;
import io.github.rowena151.endoverhaul.chorus.WyrmClutches;
import io.github.rowena151.endoverhaul.entity.WyrmEggBlock;
import io.github.rowena151.endoverhaul.entity.WyrmNests;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Chorus Grove rework (change plan Dec 20): the Elder Pith, brood eggs and Wyrm Clutches, slain groves withering, eggs as food. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class GroveGameTests {
    private GroveGameTests() {}

    /** An End Stone floor round (13, 0, 13) and the barrier ceiling and walls taken away above it. */
    private static BlockPos ground(GameTestHelper h, int r, int up) {
        var level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(13, 1, 13));
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r, -1, -r), base.offset(r, -1, r))) level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r - 2, 0, -r - 2), base.offset(r + 2, up, r + 2)))
            if (!level.getBlockState(q).isAir()) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        return base;
    }

    private static void clear(GameTestHelper h, BlockPos base, int r, int up) {
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r - 2, -1, -r - 2), base.offset(r + 2, up, r + 2)))
            if (!h.getLevel().getBlockState(q).isAir()) h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), 2);
    }

    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void anElderPithStandsTallOverItsGeodeAndItsCrownIsAnElderCrown(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = ground(h, 13, 40);
        int height = 31;
        h.assertTrue(ParasolTree.elder(level, base, level.random, height, ChorusType.PLAIN), "the Elder did not grow");
        // The geode: amethyst floor and roof up the middle, a budding wall.
        h.assertTrue(level.getBlockState(base.above(1)).is(Blocks.AMETHYST_BLOCK), "no amethyst floor in the Elder's foot");
        int budding = 0;
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-1, 1, -1), base.offset(1, 8, 1))) if (level.getBlockState(q).is(Blocks.BUDDING_AMETHYST)) budding++;
        h.assertTrue(budding > 0, "no Budding Amethyst in the Elder's geode");
        // The flared 5x5 foot.
        h.assertTrue(level.getBlockState(base.offset(2, 0, 1)).is(ModChorusWood.CHORUS_PITH.get()), "no flared foot");
        BlockPos top = base.above(height - 1);
        h.assertTrue(WyrmNests.isCrown(level, top), "the Elder's top is not a crown Wyrms nest in");
        h.assertTrue(WyrmNests.isElderCrown(level, top), "the Elder's crown is not told from a plain tree's");
        // Its limbs: Pith standing high off the trunk's line on some side.
        int armWood = 0;
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-6, 14, -6), base.offset(6, height, 6)))
            if ((Math.abs(q.getX() - base.getX()) >= 3 || Math.abs(q.getZ() - base.getZ()) >= 3) && level.getBlockState(q).is(ModChorusWood.CHORUS_PITH.get())) armWood++;
        h.assertTrue(armWood >= 15, "the Elder has no limbs (" + armWood + " limb blocks)");
        // A Wyrm lays on the trunk's top, showing through the highest crown.
        h.assertTrue(top.above().equals(WyrmNests.nestSpot(level, top)), "the Elder's top is no place to lay: " + WyrmNests.nestSpot(level, top));
        h.assertTrue(level.getBlockState(top.offset(-1, 0, 0)).getBlock() instanceof ChorusFrondsBlock, "no crown round the Elder's top");
        // Its crown withers with the grove, keeping its blooms.
        BlockPos frond = top.offset(-1, 0, 0);
        boolean bloom = level.getBlockState(frond).getValue(ChorusFrondsBlock.BLOOM);
        h.assertTrue(GroveWither.wither(level, frond) > 40, "the Elder's crown did not wither");
        BlockState now = level.getBlockState(frond);
        h.assertTrue(now.getValue(ChorusFrondsBlock.TYPE) == ChorusType.UNSTABLE && now.getValue(ChorusFrondsBlock.BLOOM) == bloom, "a withered frond is " + now);
        clear(h, base, 13, 40);
        h.succeed();
    }

    /** The Wyrm that laid a clutch lay round it: her bed is dug into its ground, with a bank beside it, and keeps off built ground. */
    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aClutchLiesInItsWyrmsBed(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = ground(h, 11, 6);
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-11, -2, -11), base.offset(11, -2, 11))) level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
        h.assertTrue(WyrmClutches.build(level, base, level.random), "no clutch was built");
        var hall = new net.minecraft.world.level.levelgen.structure.BoundingBox(base.getX() + 7, base.getY(), base.getZ() - 11, base.getX() + 11, base.getY() + 5, base.getZ() + 11);
        WyrmClutches.bed(level, base, level.random, 0, java.util.List.of(hall));
        int dug = 0, heaped = 0;
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-11, 0, -11), base.offset(11, 0, 11))) {
            boolean deep = level.getBlockState(q.below()).isAir(), high = q.distManhattan(base) > 5 && level.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND);
            if (deep) dug++;
            if (high) heaped++;
            h.assertFalse((deep || high) && q.getX() >= base.getX() + 5, "her bed runs into a building at " + q);
            if (deep) h.assertFalse(level.getBlockState(q.below(2)).isAir(), "a hole through the ground at " + q);
        }
        h.assertTrue(dug > 40 && heaped > 15, "the bed is " + dug + " blocks dug and " + heaped + " heaped");
        clear(h, base, 11, 6);
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-11, -2, -11), base.offset(11, -2, 11))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aClutchLaysBroodEggsThatNeverHatchAndAreGoodFood(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = ground(h, 6, 6);
        h.assertTrue(WyrmClutches.build(level, base, level.random), "no clutch was built");
        int brood = 0;
        BlockPos egg = null;
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 0, 1))) {
            BlockState s = level.getBlockState(q);
            if (s.getBlock() instanceof WyrmEggBlock && s.getValue(WyrmEggBlock.BROOD)) {
                brood++;
                egg = q.immutable();
            }
        }
        h.assertTrue(brood >= 3, "the clutch holds " + brood + " brood eggs");
        // A brood egg never cracks on, even where it could (the barrier-free game-test world stands in for warm only near a Heart: test the rule itself).
        BlockState before = level.getBlockState(egg);
        h.assertFalse(WyrmEggBlock.advance(level, egg), "a brood egg grew");
        h.assertTrue(level.getBlockState(egg) == before, "a brood egg changed");
        h.assertFalse(WyrmClutches.build(level, base, level.random), "a clutch was built twice on one spot");
        ItemStack food = new ItemStack(ModWyrms.WYRM_EGG_ITEM.get());
        h.assertTrue(food.getFoodProperties(null) != null && food.getFoodProperties(null).nutrition() >= 8, "a Wyrm Egg is not a good food");
        clear(h, base, 6, 6);
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aWitheringTurnsTheWholeChorusPlantUnstable(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = ground(h, 4, 8);
        BlockState stem = Blocks.CHORUS_PLANT.defaultBlockState().setValue(ChorusPlantBlock.DOWN, true).setValue(ChorusPlantBlock.UP, true);
        for (int i = 0; i < 4; i++) level.setBlock(base.above(i), stem, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(base.above(3).east(), Blocks.CHORUS_PLANT.defaultBlockState().setValue(ChorusPlantBlock.WEST, true).setValue(ChorusPlantBlock.UP, true),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(base.above(4).east(), Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(base.above(4), Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        int n = GroveWither.wither(level, base.above(1));
        h.assertTrue(n == 7, "withered " + n + " of 7 chorus blocks");
        h.assertTrue(level.getBlockState(base).is(ChorusType.UNSTABLE.plant()), "the stem's foot did not turn");
        h.assertTrue(level.getBlockState(base.above(4).east()).is(ChorusType.UNSTABLE.flower()), "the side flower did not turn");
        h.assertTrue(level.getBlockState(base.above(4).east()).getValue(ChorusFlowerBlock.AGE) == 5, "the flower lost its age");
        h.assertTrue(level.getBlockState(base.above(3).east()).getValue(ChorusPlantBlock.WEST), "the stem lost its joins");
        h.assertTrue(GroveWither.wither(level, base) == 0, "an Unstable plant withered again");
        clear(h, base, 4, 8);
        h.succeed();
    }
}
