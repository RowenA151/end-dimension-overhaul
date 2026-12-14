package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class StabilisedChorusGameTests {
    private static BlockPos heart(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 0, 2));
        HeartRegistry.get(h.getLevel().getServer()).add(h.getLevel().dimension().location().toString(), at);
        return at;
    }

    private static void unheart(GameTestHelper h, BlockPos at) {
        HeartRegistry.get(h.getLevel().getServer()).remove(h.getLevel().dimension().location().toString(), at);
    }

    private static final BlockPos ROOT = new BlockPos(2, 1, 2);

    /** End Stone under the root, and the test's barrier ceiling lifted off the column: the plant is taller than the template. */
    private static void soil(GameTestHelper h) {
        h.setBlock(ROOT.below(), Blocks.END_STONE);
        for (BlockPos q : BlockPos.betweenClosed(h.absolutePos(new BlockPos(0, 4, 0)), h.absolutePos(new BlockPos(4, 12, 4))))
            if (h.getLevel().getBlockState(q).is(Blocks.BARRIER)) h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), 2);
    }

    @GameTest(template = "empty5", batch = "stab_shape")
    public static void aFedFlowerGrowsTheSymmetricCandelabra(GameTestHelper h) {
        BlockPos heart = heart(h);
        try {
            soil(h);
            h.setBlock(ROOT, ModChorus.STABILISED_CHORUS_FLOWER.get());
            var level = h.getLevel();
            BlockPos abs = h.absolutePos(ROOT);
            // Random ticks until every flower has ripened (growChance makes each tick a coin toss).
            for (int i = 0; i < 400; i++)
                for (BlockPos q : BlockPos.betweenClosed(abs.offset(-1, 0, -1), abs.offset(1, EndOverhaulConfig.stabilisedTrunk() + 4, 1))) {
                    BlockState s = level.getBlockState(q);
                    if (s.is(ModChorus.STABILISED_CHORUS_FLOWER.get()) && s.getValue(ChorusFlowerBlock.AGE) < 5) s.randomTick(level, q.immutable(), level.random);
                }
            int trunk = EndOverhaulConfig.stabilisedTrunk();
            for (int y = 0; y <= trunk; y++) h.assertBlockPresent(ModChorus.STABILISED_CHORUS_PLANT.get(), ROOT.above(y));
            BlockPos crown = ROOT.above(trunk);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                h.assertBlockPresent(ModChorus.STABILISED_CHORUS_PLANT.get(), crown.relative(d));
                h.assertBlockPresent(ModChorus.STABILISED_CHORUS_PLANT.get(), crown.relative(d).above());
                BlockPos tip = crown.relative(d).above(2);
                h.assertTrue(h.getBlockState(tip).is(ModChorus.STABILISED_CHORUS_FLOWER.get()) && h.getBlockState(tip).getValue(ChorusFlowerBlock.AGE) == 5,
                        "no ripe flower atop the " + d + " arm");
            }
            h.assertBlockNotPresent(ModChorus.STABILISED_CHORUS_PLANT.get(), crown.above());
        } finally {
            unheart(h, heart);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "stab_outside")
    public static void outsideADomainItIsOnlyChorus(GameTestHelper h) {
        soil(h);
        h.setBlock(ROOT, ModChorus.STABILISED_CHORUS_FLOWER.get());
        h.getBlockState(ROOT).randomTick(h.getLevel(), h.absolutePos(ROOT), h.getLevel().random);
        h.assertBlockPresent(Blocks.CHORUS_FLOWER, ROOT);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "stab_inside")
    public static void ordinaryChorusGrowingInADomainGrowsStabilised(GameTestHelper h) {
        BlockPos heart = heart(h);
        try {
            soil(h);
            h.setBlock(ROOT, Blocks.CHORUS_FLOWER);
            h.getBlockState(ROOT).randomTick(h.getLevel(), h.absolutePos(ROOT), h.getLevel().random);
            h.assertBlockPresent(ModChorus.STABILISED_CHORUS_FLOWER.get(), ROOT);
            h.assertBlockNotPresent(Blocks.CHORUS_PLANT, ROOT);
        } finally {
            unheart(h, heart);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "stab_break", timeoutTicks = 200)
    public static void aGrownPlantFallsWhenItsRootIsCut(GameTestHelper h) {
        soil(h);
        h.assertTrue(StabilisedChorusFlowerBlock.generate(h.getLevel(), h.absolutePos(ROOT.below())), "no room to grow");
        BlockPos crown = ROOT.above(EndOverhaulConfig.stabilisedTrunk());
        h.assertBlockPresent(ModChorus.STABILISED_CHORUS_PLANT.get(), crown.north());
        h.getLevel().destroyBlock(h.absolutePos(ROOT), true);
        h.succeedWhen(() -> {
            for (Direction d : Direction.Plane.HORIZONTAL) h.assertBlockNotPresent(ModChorus.STABILISED_CHORUS_PLANT.get(), crown.relative(d));
            h.assertBlockNotPresent(ModChorus.STABILISED_CHORUS_PLANT.get(), crown);
        });
    }
}
