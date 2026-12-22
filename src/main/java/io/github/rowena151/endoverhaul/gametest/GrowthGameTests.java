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
        int sprouts = 0, floating = 0;
        for (int seed = 0; seed < 6; seed++) {
            BlockPos foot = ground(h);
            DuskcapFeature.giant(level, RandomSource.create(seed), foot, 18);
            for (BlockPos p : BlockPos.betweenClosed(foot.offset(-7, 0, -7), foot.offset(7, 2, 7))) {
                if (!level.getBlockState(p).is(ModPatchBiomes.DUSKCAP_SPROUTS.get())) continue;
                sprouts++;
                if (!level.getBlockState(p).canSurvive(level, p)) floating++;
            }
        }
        h.assertTrue(sprouts >= 60, "only " + sprouts + " sprouts round six giants");
        h.assertTrue(floating == 0, floating + " sprouts stand on nothing");
        ground(h);
        h.succeed();
    }

    /** Bone Meal thickens a clump of Duskcap Sprouts, then grows a full one into a Duskcap; under a low roof it stays a clump. */
    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void duskcapSproutsGrowIntoADuskcap(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = ground(h);
        var one = ModPatchBiomes.DUSKCAP_SPROUTS.get().defaultBlockState();
        level.setBlockAndUpdate(at, one);
        RandomSource r = RandomSource.create(3);
        var block = ModPatchBiomes.DUSKCAP_SPROUTS.get();
        block.performBonemeal(level, r, at, level.getBlockState(at));
        block.performBonemeal(level, r, at, level.getBlockState(at));
        h.assertTrue(level.getBlockState(at).is(block) && level.getBlockState(at).getValue(io.github.rowena151.endoverhaul.patchbiome.DuskcapSproutBlock.SPROUTS) == 3, "two Bone Meals did not fill the clump");
        level.setBlockAndUpdate(at.above(4), Blocks.END_STONE.defaultBlockState());
        block.performBonemeal(level, r, at, level.getBlockState(at));
        h.assertTrue(level.getBlockState(at).is(block), "a Duskcap grew under a low roof");
        level.setBlockAndUpdate(at.above(4), Blocks.AIR.defaultBlockState());
        block.performBonemeal(level, r, at, level.getBlockState(at));
        h.assertTrue(level.getBlockState(at).is(ModPatchBiomes.DUSKCAP_STEM.get()), "no Duskcap grew");
        int caps = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, 3, -8), at.offset(8, 18, 8))) if (level.getBlockState(p).is(ModPatchBiomes.DUSKCAP.get())) caps++;
        h.assertTrue(caps > 20, "the grown Duskcap has only " + caps + " cap blocks");
        ground(h);
        h.succeed();
    }

    /** A small stalk grows down to the ground through sprouts at its foot. */
    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aStalkGrowsThroughSprouts(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos foot = ground(h);
        level.setBlockAndUpdate(foot, ModPatchBiomes.DUSKCAP_SPROUTS.get().defaultBlockState());
        DuskcapFeature.stalk(level, RandomSource.create(1), foot);
        h.assertTrue(level.getBlockState(foot).is(ModPatchBiomes.DUSKCAP_STEM.get()), "the stalk stands on sprouts");
        ground(h);
        h.succeed();
    }

    /** A Duskcap grown by hand never reaches past a wall taller than it may grow, and leaves mycelium outside the End alone. */
    @GameTest(template = "empty27", timeoutTicks = 40)
    public static void aGrownDuskcapKeepsToItsRoom(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = ground(h);
        var block = ModPatchBiomes.DUSKCAP_SPROUTS.get();
        var full = block.defaultBlockState().setValue(io.github.rowena151.endoverhaul.patchbiome.DuskcapSproutBlock.SPROUTS, 3);
        int top = io.github.rowena151.endoverhaul.config.DuskcapConfig.sproutHeightMax() + 4;
        for (int y = 0; y <= top; y++) for (int z = -11; z <= 11; z++) level.setBlockAndUpdate(at.offset(3, y, z), Blocks.STONE_BRICKS.defaultBlockState());
        for (int seed = 0; seed < 12; seed++) {
            level.setBlockAndUpdate(at, full);
            h.assertFalse(io.github.rowena151.endoverhaul.patchbiome.DuskcapSproutBlock.grow(level, RandomSource.create(seed), at, full), "a Duskcap grew against a wall");
            h.assertTrue(level.getBlockState(at).is(block), "the clump was lost with no Duskcap grown");
        }
        ground(h);
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, -1, 2))) level.setBlockAndUpdate(p, Blocks.MYCELIUM.defaultBlockState());
        level.setBlockAndUpdate(at, full);
        h.assertTrue(io.github.rowena151.endoverhaul.patchbiome.DuskcapSproutBlock.grow(level, RandomSource.create(1), at, full), "no Duskcap grew in the open");
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, -1, 2))) h.assertFalse(level.getBlockState(p).is(Blocks.END_STONE), "a player's mycelium turned to End Stone");
        ground(h);
        h.succeed();
    }
}
