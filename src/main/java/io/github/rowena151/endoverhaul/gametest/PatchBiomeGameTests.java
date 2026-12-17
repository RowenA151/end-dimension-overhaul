package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapFeature;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapGlow;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Duskcap Forest's mushrooms and the Duskcap's glow (docs/11, V1-I). End terrain itself is the smoke test's. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class PatchBiomeGameTests {
    private PatchBiomeGameTests() {}

    /** A lit cap cluster where no dragon gives life (the Overworld has none) goes dim all at once when settled; a dim one stays dim. */
    @GameTest(template = "empty5")
    public static void aDuskcapGoesDimWhereNoDragonGivesLife(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        var lit = ModPatchBiomes.DUSKCAP.get().defaultBlockState().setValue(DuskcapBlock.LIT, true);
        h.setBlock(at, lit);
        h.setBlock(at.east(), lit);
        h.setBlock(at.east().above(), lit); // joined by an edge
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(at);
        h.assertTrue(level.getBlockState(abs).getLightEmission(level, abs) > 0, "a lit Duskcap gives no light");
        h.assertFalse(level.getBlockState(abs).isRandomlyTicking(), "a Duskcap still random ticks (it would flicker block by block)");
        var cluster = DuskcapGlow.settle(level, abs);
        h.assertTrue(cluster.size() == 3, "the cluster holds " + cluster.size() + " caps, not 3");
        for (BlockPos q : cluster) h.assertFalse(level.getBlockState(q).getValue(DuskcapBlock.LIT), "a Duskcap stayed lit with no life");
        h.assertTrue(level.getBlockState(abs).getLightEmission(level, abs) == 0, "a dim Duskcap still gives light");
        h.assertFalse(DuskcapBlock.glows(0), "a cap would glow at life 0");
        h.assertTrue(DuskcapBlock.glows(1), "a cap would not glow at full life");
        h.succeed();
    }

    /** A small Duskcap stalk is a pale stem under a cap, and leaves no mycelium under its foot (built over the plot's ceiling, then cleared). */
    @GameTest(template = "empty5")
    public static void aSmallDuskcapIsAStemUnderACap(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos foot = h.absolutePos(new BlockPos(2, 20, 2));
        level.setBlock(foot.below(), Blocks.MYCELIUM.defaultBlockState(), 3);
        try {
            h.assertTrue(DuskcapFeature.stalk(level, RandomSource.create(4), foot), "no stalk grew");
            h.assertTrue(level.getBlockState(foot).is(Blocks.MUSHROOM_STEM), "no stem at the foot");
            h.assertTrue(level.getBlockState(foot.below()).is(Blocks.END_STONE), "mycelium left under the stalk");
            int caps = 0;
            for (int y = 0; y <= 9; y++) {
                var s = level.getBlockState(foot.above(y));
                if (s.is(ModPatchBiomes.DUSKCAP.get())) {
                    caps++;
                    h.assertFalse(s.getValue(DuskcapBlock.LIT), "a cap grew lit (world gen grows them dim)");
                }
            }
            h.assertTrue(caps == 1, caps + " caps on the stalk's column");
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(foot.offset(-2, -1, -2), foot.offset(2, 10, 2))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    /** A giant Duskcap: a stalk as tall as asked and a broad cap over it, all joined; built high over the test plot, then cleared. */
    @GameTest(template = "empty5", timeoutTicks = 40)
    public static void aGiantDuskcapStandsTallUnderABroadCap(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(2, 60, 2));
        level.setBlock(base.below(), Blocks.END_STONE.defaultBlockState(), 3);
        try {
            int height = 18;
            h.assertTrue(DuskcapFeature.giant(level, RandomSource.create(7), base, height), "no giant grew");
            h.assertTrue(level.getBlockState(base).is(Blocks.MUSHROOM_STEM), "no stem at the foot");
            int stem = 0, caps = 0, minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, topCap = Integer.MIN_VALUE;
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-12, -1, -12), base.offset(12, height + 6, 12))) {
                var s = level.getBlockState(q);
                if (s.is(Blocks.MUSHROOM_STEM)) stem++;
                else if (s.is(ModPatchBiomes.DUSKCAP.get())) {
                    caps++;
                    h.assertFalse(s.getValue(DuskcapBlock.LIT), "a cap grown dim is lit");
                    minX = Math.min(minX, q.getX());
                    maxX = Math.max(maxX, q.getX());
                    topCap = Math.max(topCap, q.getY());
                }
            }
            h.assertTrue(stem >= height * 4, "only " + stem + " stem blocks for a " + height + "-high 2x2 stalk");
            h.assertTrue(caps >= 60, "only " + caps + " cap blocks");
            h.assertTrue(maxX - minX >= 8, "the cap is only " + (maxX - minX + 1) + " wide");
            h.assertTrue(topCap >= base.getY() + height, "the cap sits below the stalk's top");
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-12, -1, -12), base.offset(12, 30, 12))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }
}
