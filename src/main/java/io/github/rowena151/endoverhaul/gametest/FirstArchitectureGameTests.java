package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityDecayProcessor;
import io.github.rowena151.endoverhaul.city.FirstGrowth;
import io.github.rowena151.endoverhaul.registry.ModCities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** First architecture growing over a Decaying City's purpur (docs/10). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FirstArchitectureGameTests {
    private static boolean firstStone(BlockState s) {
        return s.is(Blocks.END_STONE_BRICKS) || s.is(io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get()) || s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN);
    }

    @GameTest(template = "empty5")
    public static void firstStoneworkReplacesPurpurInGrownPatchesKeepingShapes(GameTestHelper h) {
        long seed = 42L;
        // Every patch grown, nothing else decays: purpur becomes First stonework, never a hole.
        var full = new CityDecayProcessor(seed, 1f, 0f, 0f, 0f, 0f, 0f, false, 1f);
        var settings = new StructurePlaceSettings();
        int obsidian = 0, crying = 0, bricks = 0;
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                BlockPos at = new BlockPos(x, 70, z);
                var info = new StructureBlockInfo(at, Blocks.PURPUR_BLOCK.defaultBlockState(), null);
                BlockState out = full.processBlock(h.getLevel(), BlockPos.ZERO, BlockPos.ZERO, info, info, settings).state();
                h.assertTrue(firstStone(out), "a grown purpur block became " + out);
                if (out.is(Blocks.OBSIDIAN)) obsidian++;
                else if (out.is(Blocks.CRYING_OBSIDIAN)) crying++;
                else bricks++;
            }
        h.assertTrue(obsidian > 0 && crying > 0 && bricks > obsidian && obsidian > crying,
                "the mix is " + bricks + " bricks, " + obsidian + " obsidian, " + crying + " crying");
        BlockState stair = Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        var si = new StructureBlockInfo(new BlockPos(1, 70, 1), stair, null);
        BlockState grownStair = full.processBlock(h.getLevel(), BlockPos.ZERO, BlockPos.ZERO, si, si, settings).state();
        h.assertTrue(grownStair.is(Blocks.END_STONE_BRICK_STAIRS) && grownStair.getValue(StairBlock.FACING) == Direction.EAST, "a purpur stair became " + grownStair);
        h.assertTrue(FirstGrowth.over(ModCities.CRUMBLED_PURPUR.get().defaultBlockState(), seed, 0, 0, 0, 0.3, 0.05) != null, "Crumbled Purpur isn't grown over");
        h.assertTrue(FirstGrowth.over(Blocks.END_ROD.defaultBlockState(), seed, 0, 0, 0, 0.3, 0.05) == null, "an end rod was grown over");
        // No growth at all: the old decay rules run as before (everything crumbles at crumble 1).
        var none = new CityDecayProcessor(seed, 1f, 0f, 0f, 0f, 0f, 0f, false, 0f);
        var pi = new StructureBlockInfo(new BlockPos(3, 70, 3), Blocks.PURPUR_BLOCK.defaultBlockState(), null);
        h.assertTrue(none.processBlock(h.getLevel(), BlockPos.ZERO, BlockPos.ZERO, pi, pi, settings).state().is(ModCities.CRUMBLED_PURPUR.get()),
                "with no First growth purpur didn't crumble");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void sculkVeinsRunAlongFirstFloors(GameTestHelper h) {
        BlockState v = FirstGrowth.vein(1L, 0, 0, 0, 1.0);
        h.assertTrue(v != null && v.is(Blocks.SCULK_VEIN) && v.getValue(MultifaceBlock.getFaceProperty(Direction.DOWN)), "the vein is " + v);
        h.assertTrue(FirstGrowth.vein(1L, 0, 0, 0, 0.0) == null, "a vein at chance 0");
        // A floor of First stonework with air over it: with every patch grown, the processor lays veins on some of it.
        var p = new CityDecayProcessor(7L, 0f, 0f, 0f, 0f, 0f, 0f, false, 1f);
        List<StructureBlockInfo> list = new ArrayList<>();
        for (int x = 0; x < 8; x++)
            for (int z = 0; z < 8; z++) {
                list.add(new StructureBlockInfo(new BlockPos(x, 64, z), Blocks.END_STONE_BRICKS.defaultBlockState(), null));
                list.add(new StructureBlockInfo(new BlockPos(x, 65, z), Blocks.AIR.defaultBlockState(), null));
            }
        var out = p.finalizeProcessing(h.getLevel(), BlockPos.ZERO, BlockPos.ZERO, list, list, new StructurePlaceSettings());
        long veins = out.stream().filter(b -> b.state().is(Blocks.SCULK_VEIN)).count();
        h.assertTrue(veins > 0 && veins < 64, veins + " of 64 floor spots got veins");
        h.assertTrue(out.stream().filter(b -> b.state().is(Blocks.SCULK_VEIN)).allMatch(b -> b.pos().getY() == 65), "a vein off the floor");
        h.succeed();
    }
}
