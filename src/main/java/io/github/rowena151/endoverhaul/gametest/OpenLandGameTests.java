package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.worldgen.MarginCairnFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The open biomes' built things (Dec 22). */
@GameTestHolder("endoverhaul")
@PrefixGameTestTemplate(false)
public class OpenLandGameTests {
    /** A First Margin cairn's capstone juts toward the well it was given, whichever way that lies, and nothing in it falls apart. */
    @GameTest(template = "empty5")
    public static void aCairnPointsAtItsWell(GameTestHelper h) {
        for (Direction to : Direction.Plane.HORIZONTAL) {
            for (int seed = 0; seed < 6; seed++) {
                for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 4, 8, 4)) h.setBlock(p, p.getY() == 1 ? Blocks.END_STONE : Blocks.AIR);
                BlockPos foot = new BlockPos(2, 2, 2);
                MarginCairnFeature.build(h.getLevel(), RandomSource.create(seed), h.absolutePos(foot), 3, h.getTestRotation().rotate(to), false);
                h.assertBlockPresent(ModEndStone.CHISELED_END_STONE_BRICKS.get(), foot.above(3));
                h.assertBlockPresent(Blocks.END_STONE_BRICK_STAIRS, foot.above(3).relative(to));
                h.assertBlockPresent(Blocks.AIR, foot.above(3).relative(to.getOpposite()));
                for (BlockPos p : BlockPos.betweenClosed(0, 2, 0, 4, 7, 4)) {
                    BlockState s = h.getBlockState(p);
                    if (!s.isAir() && !s.canSurvive(h.getLevel(), h.absolutePos(p))) h.fail("nothing holds " + s, p);
                }
            }
        }
        h.succeed();
    }
}
