package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import io.github.rowena151.endoverhaul.shelf.ShelfCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.ShelfCrystalBudBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Shelf Crystal Buds and Suspended End Stone in a grown Drift Crystal's field (placed fields: HomeFieldGameTests). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class ShelfBudGameTests {
    private static final BlockPos CRYSTAL = new BlockPos(0, 2, 0);

    private static void naturalCrystal(GameTestHelper h) {
        h.setBlock(CRYSTAL.below(), Blocks.END_STONE);
        h.setBlock(CRYSTAL, ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(DriftCrystalBlock.NATURAL, true));
    }

    private static void tick(GameTestHelper h, BlockPos rel, int times) {
        for (int i = 0; i < times; i++) {
            BlockState s = h.getBlockState(rel);
            s.randomTick(h.getLevel(), h.absolutePos(rel), h.getLevel().random);
        }
    }

    @GameTest(template = "empty5", batch = "shelf_buds")
    public static void aBudGrowsOnlyInsideANaturalDriftField(GameTestHelper h) {
        BlockPos base = new BlockPos(3, 1, 3), bud = base.above();
        h.setBlock(base, ModShelf.SHELF_CRYSTAL.get());
        h.setBlock(bud, ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState().setValue(ShelfCrystalBudBlock.FACING, Direction.UP));
        h.assertFalse(DriftFields.inNaturalField(h.getLevel(), h.absolutePos(bud)), "a field is already here");
        tick(h, bud, 60);
        h.assertBlockPresent(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), bud);
        naturalCrystal(h);
        try {
            h.assertTrue(DriftFields.inNaturalField(h.getLevel(), h.absolutePos(bud)), "no natural field from a grown Drift Crystal");
            tick(h, bud, 400);
            h.assertBlockPresent(ModShelf.SHELF_CRYSTAL_CLUSTER.get(), bud);
            h.assertTrue(h.getBlockState(bud).getValue(ShelfCrystalBudBlock.FACING) == Direction.UP, "growing turned the bud");
        } finally {
            h.destroyBlock(CRYSTAL);
        }
        // A placed crystal is a lamp: no growth from it.
        h.setBlock(CRYSTAL, ModShelf.DRIFT_CRYSTAL.get());
        h.assertFalse(DriftFields.inNaturalField(h.getLevel(), h.absolutePos(bud)), "a placed crystal counted as a natural field");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aClusterDropsShelfCrystalAndSmallBudsDropNothing(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        var cluster = Block.getDrops(ModShelf.SHELF_CRYSTAL_CLUSTER.get().defaultBlockState(), h.getLevel(), at, null);
        int n = cluster.stream().filter(s -> s.is(ModShelf.SHELF_CRYSTAL_ITEM.get())).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(n == EndOverhaulConfig.shelfClusterDrops(), "a cluster dropped " + cluster);
        var small = Block.getDrops(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get().defaultBlockState(), h.getLevel(), at, null);
        h.assertTrue(small.isEmpty(), "a small bud without Silk Touch dropped " + small);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "shelf_suspended", timeoutTicks = 40)
    public static void suspendedEndStoneHangsInAFieldAndFallsOutsideOne(GameTestHelper h) {
        BlockPos loose = new BlockPos(4, 4, 4);
        h.setBlock(loose, ModShelf.SUSPENDED_END_STONE.get());
        h.runAfterDelay(6, () -> {
            h.assertBlockNotPresent(ModShelf.SUSPENDED_END_STONE.get(), loose);
            naturalCrystal(h);
            h.setBlock(new BlockPos(1, 4, 1), ModShelf.SUSPENDED_END_STONE.get());
        });
        h.runAfterDelay(14, () -> {
            try {
                h.assertBlockPresent(ModShelf.SUSPENDED_END_STONE.get(), new BlockPos(1, 4, 1));
            } finally {
                h.destroyBlock(CRYSTAL);
            }
            h.killAllEntities();
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void eightEndStoneAroundAShelfCrystalMakeEightSuspended(GameTestHelper h) {
        ItemStack e = new ItemStack(Items.END_STONE), c = new ItemStack(ModShelf.SHELF_CRYSTAL_ITEM.get());
        var input = CraftingInput.of(3, 3, java.util.List.of(e, e.copy(), e.copy(), e.copy(), c, e.copy(), e.copy(), e.copy(), e.copy()));
        var r = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
        h.assertTrue(r.isPresent(), "no recipe for Suspended End Stone");
        ItemStack out = r.get().value().assemble(input, h.getLevel().registryAccess());
        h.assertTrue(out.is(ModShelf.SUSPENDED_END_STONE_ITEM.get()) && out.getCount() == 8, "the recipe makes " + out);
        h.succeed();
    }

    /** Shelf Crystal stood on end is one crystal, foot to tip, and stays so as it is built on or broken; a leaning one's shoulder is no tip. */
    @GameTest(template = "empty5")
    public static void stackedShelfCrystalIsOneCrystal(GameTestHelper h) {
        var crystal = ModShelf.SHELF_CRYSTAL.get();
        BlockPos foot = new BlockPos(2, 1, 2);
        h.setBlock(foot.below(), net.minecraft.world.level.block.Blocks.END_STONE);
        h.setBlock(foot, crystal);
        parts(h, foot, ShelfCrystalBlock.Part.ROUGH);
        h.setBlock(foot.above(), crystal);
        h.setBlock(foot.above(2), crystal);
        parts(h, foot, ShelfCrystalBlock.Part.FOOT, ShelfCrystalBlock.Part.SHAFT, ShelfCrystalBlock.Part.TIP);
        if (h.getBlockState(foot.above(2)).getLightEmission() <= h.getBlockState(foot).getLightEmission()) h.fail("the tip is no brighter than the foot");
        h.setBlock(foot.above(2), net.minecraft.world.level.block.Blocks.AIR);
        parts(h, foot, ShelfCrystalBlock.Part.FOOT, ShelfCrystalBlock.Part.TIP);
        h.setBlock(foot.below(), net.minecraft.world.level.block.Blocks.AIR);
        parts(h, foot, ShelfCrystalBlock.Part.DROP, ShelfCrystalBlock.Part.TIP);
        h.setBlock(foot.above(2).east(), crystal);
        if (crystal.fit(h.getLevel(), h.absolutePos(foot.above())).getValue(ShelfCrystalBlock.PART) != ShelfCrystalBlock.Part.SHAFT) h.fail("a shoulder is a tip", foot.above());
        h.succeed();
    }

    private static void parts(GameTestHelper h, BlockPos foot, ShelfCrystalBlock.Part... want) {
        for (int k = 0; k < want.length; k++) h.assertBlockProperty(foot.above(k), ShelfCrystalBlock.PART, want[k]);
    }
}
