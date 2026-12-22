package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.FenWillow;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapFeature;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The growing biomes' new growth (2026-12-22): fen willows, and what stands round a giant Duskcap. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class GrowthGameTests {
    private GrowthGameTests() {}

    private static BlockPos ground(GameTestHelper h) {
        BlockPos base = h.absolutePos(new BlockPos(13, 1, 13));
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-12, 0, -12), base.offset(12, 24, 12)))
            h.getLevel().setBlock(p, p.getY() == base.getY() ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        return base.above();
    }

    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aFenWillowStaysInReachAndItsWoodIsJoined(GameTestHelper h) {
        var level = h.getLevel();
        for (int seed = 0; seed < 8; seed++) {
            BlockPos foot = ground(h);
            Direction toward = Direction.from2DDataValue(seed);
            boolean alive = seed % 2 == 0;
            h.assertTrue(FenWillow.grow(level, foot, RandomSource.create(seed), toward, alive), "no willow grew on open ground");
            int fronds = 0, vines = 0;
            java.util.Set<BlockPos> wood = new java.util.HashSet<>();
            for (BlockPos p : BlockPos.betweenClosed(foot.offset(-12, 0, -12), foot.offset(12, 20, 12))) {
                var s = level.getBlockState(p);
                if (s.isAir()) continue;
                h.assertTrue(Math.max(Math.abs(p.getX() - foot.getX()), Math.abs(p.getZ() - foot.getZ())) <= FenWillow.REACH, "a willow reached past " + FenWillow.REACH);
                if (s.is(ModChorusWood.CHORUS_PITH.get())) wood.add(p.immutable());
                if (s.is(ModChorusWood.CHORUS_FRONDS.get())) {
                    fronds++;
                    h.assertTrue(s.getValue(ChorusFrondsBlock.TYPE) == (alive ? ChorusType.STABLE : ChorusType.UNSTABLE), "a crown of the wrong kind");
                }
                if (s.is(ModChorus.DRIFTVINE.get()) || s.is(ModChorus.DRIFTVINE_PLANT.get())) vines++;
            }
            h.assertTrue(fronds > 20, "a crown of only " + fronds);
            h.assertTrue(alive ? vines > 5 : vines == 0, (alive ? "a living" : "a dead") + " willow trails " + vines + " vines");
            java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>(java.util.List.of(foot));
            wood.remove(foot);
            while (!todo.isEmpty()) {
                BlockPos p = todo.poll();
                for (Direction d : Direction.values()) if (wood.remove(p.relative(d))) todo.add(p.relative(d));
            }
            h.assertTrue(wood.isEmpty(), "wood not joined to the trunk: " + wood);
        }
        h.assertFalse(FenWillow.grow(level, ground(h).above(3), RandomSource.create(1), Direction.NORTH, true), "a willow grew on air");
        h.assertTrue(FenConfig.willowMax() <= 12, "a willow taller than its config allows");
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aGiantDuskcapStandsAmongLittleOnes(GameTestHelper h) {
        var level = h.getLevel();
        int little = 0, floating = 0;
        for (int seed = 0; seed < 6; seed++) {
            BlockPos foot = ground(h);
            DuskcapFeature.giant(level, RandomSource.create(seed), foot, 18);
            for (BlockPos p : BlockPos.betweenClosed(foot.offset(-7, 1, -7), foot.offset(7, 2, 7))) {
                if (!level.getBlockState(p).is(ModPatchBiomes.DUSKCAP.get())) continue;
                little++;
                if (!level.getBlockState(p.below()).is(Blocks.MUSHROOM_STEM)) floating++;
            }
        }
        h.assertTrue(little >= 6, "only " + little + " little Duskcaps round six giants");
        h.assertTrue(floating == 0, floating + " little caps have no stem");
        ground(h);
        h.succeed();
    }
}
