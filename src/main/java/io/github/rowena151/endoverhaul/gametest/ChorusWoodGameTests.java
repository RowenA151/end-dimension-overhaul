package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Chorus wood: the large chorus tree's trunk and geode, Chorus Pith, Chorus Litter and the Bale, and their recipes. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ChorusWoodGameTests {
    private ChorusWoodGameTests() {}

    @GameTest(template = "empty5", batch = "chorus_tree")
    public static void aChorusTreeIsAPithTrunkRoundAnAmethystGeode(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = new BlockPos(2, 1, 2);
        // End Stone under the footprint (the template's floor is air), and the barrier ceiling off the trunk's column.
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) h.setBlock(base.offset(dx, -1, dz), Blocks.END_STONE);
        BlockPos abs = h.absolutePos(base);
        int height = 12;
        try {
            for (BlockPos q : BlockPos.betweenClosed(abs.offset(-2, 0, -2), abs.offset(2, height + 2, 2)))
                if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            h.assertTrue(ChorusTreeFeature.grow(level, abs, level.random, height, false), "the tree did not grow in open air");
            int core = ChorusTreeFeature.coreHeight(height);
            // The geode up the middle: amethyst floor and roof, a cluster on the floor, a hollow.
            h.assertBlockPresent(Blocks.AMETHYST_BLOCK, base.above(1));
            h.assertBlockPresent(Blocks.AMETHYST_CLUSTER, base.above(2));
            h.assertBlockPresent(Blocks.AIR, base.above(3));
            h.assertBlockPresent(Blocks.AMETHYST_BLOCK, base.above(core));
            // Walled by the 3x3 trunk: Pith, or Budding Amethyst facing the hollow (at least one).
            int budding = 0;
            for (int dy = 1; dy <= core; dy++)
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    var s = h.getBlockState(base.above(dy).relative(d));
                    h.assertTrue(s.is(ModChorusWood.CHORUS_PITH.get()) || s.is(Blocks.BUDDING_AMETHYST), "the geode wall at " + d + " " + dy + " is " + s);
                    if (s.is(Blocks.BUDDING_AMETHYST)) budding++;
                    h.assertBlockPresent(ModChorusWood.CHORUS_PITH.get(), base.above(dy).relative(d).relative(d.getClockWise()));
                }
            h.assertTrue(budding >= 1, "no Budding Amethyst in the geode's wall");
            // Above the 3x3 the trunk is a one-wide leader up to the top.
            for (int dy = core + 2; dy < height; dy++) {
                h.assertBlockPresent(ModChorusWood.CHORUS_PITH.get(), base.above(dy));
                for (Direction d : Direction.Plane.HORIZONTAL) h.assertBlockPresent(Blocks.AIR, base.above(dy).relative(d));
            }
            h.assertBlockPresent(Blocks.AIR, base.above(height));
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(abs.offset(-2, 4, -2), abs.offset(2, height + 2, 2))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "chorus_tree")
    public static void anAxeStripsPithAndChorusGrowsOnIt(GameTestHelper h) {
        BlockPos log = new BlockPos(1, 1, 1);
        h.setBlock(log, ModChorusWood.CHORUS_PITH.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        BlockPos abs = h.absolutePos(log);
        Items.IRON_AXE.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
        var stripped = h.getBlockState(log);
        h.assertTrue(stripped.is(ModChorusWood.STRIPPED_CHORUS_PITH.get()) && stripped.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X,
                "the axe left " + stripped);
        // Chorus stands on Pith as on End Stone, connected downward.
        BlockPos soil = new BlockPos(3, 1, 3);
        h.setBlock(soil, ModChorusWood.CHORUS_PITH.get());
        var level = h.getLevel();
        BlockPos stem = h.absolutePos(soil.above());
        var plant = ChorusPlantBlock.getStateWithConnections(level, stem, Blocks.CHORUS_PLANT.defaultBlockState());
        h.assertTrue(plant.getValue(ChorusPlantBlock.DOWN), "a chorus stem does not root into Pith");
        h.assertTrue(plant.canSurvive(level, stem), "a chorus stem cannot stand on Pith");
        h.assertTrue(Blocks.CHORUS_FLOWER.defaultBlockState().canSurvive(level, stem), "a chorus flower cannot stand on Pith");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "chorus_litter")
    public static void brokenChorusDropsLitterAndLitterNeedsGround(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        int litter = 0, rolls = 300;
        for (int i = 0; i < rolls; i++)
            for (ItemStack s : Block.getDrops(Blocks.CHORUS_PLANT.defaultBlockState(), level, at, null))
                if (s.is(ModChorusWood.CHORUS_LITTER_ITEM.get())) litter += s.getCount();
        // Outside the End the plain chance applies (0.2 by default: about 60 of 300).
        double want = EndOverhaulConfig.litterDropChance() * rolls;
        h.assertTrue(litter >= want * 0.5 && litter <= want * 1.6 + 2, litter + " litter from " + rolls + " broken chorus stems, wanted about " + want);
        // A layer of litter lies on ground and not in the air.
        h.setBlock(new BlockPos(1, 1, 1), Blocks.END_STONE);
        h.assertTrue(ModChorusWood.CHORUS_LITTER.get().defaultBlockState().canSurvive(level, h.absolutePos(new BlockPos(1, 2, 1))), "litter cannot lie on End Stone");
        h.assertFalse(ModChorusWood.CHORUS_LITTER.get().defaultBlockState().canSurvive(level, h.absolutePos(new BlockPos(3, 3, 3))), "litter floats in the air");
        // Playtest: its cutout texture must not cull the top of the block it lies on (you saw through the ground).
        h.assertFalse(ModChorusWood.CHORUS_LITTER.get().defaultBlockState().canOcclude(), "litter hides the face of the block under it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chorus_litter")
    public static void litterBurnsCompostsAndPressesIntoABaleThatMakesPlanksAndCharcoal(GameTestHelper h) {
        var level = h.getLevel();
        Item litter = ModChorusWood.CHORUS_LITTER_ITEM.get(), bale = ModChorusWood.CHORUS_BALE_ITEM.get(), planks = ModChorusWood.CHORUS_PLANKS_ITEM.get();
        h.assertTrue(new ItemStack(litter).getBurnTime(RecipeType.SMELTING) == EndOverhaulConfig.litterBurnTicks(), "litter does not burn like a stick");
        var compost = litter.builtInRegistryHolder().getData(NeoForgeDataMaps.COMPOSTABLES);
        h.assertTrue(compost != null && compost.chance() > 0, "litter does not compost");
        ItemStack l = new ItemStack(litter);
        h.assertTrue(craft(h, 3, 3, l, l, l, l, l, l, l, l, l).is(bale), "nine litter make no Chorus Bale");
        ItemStack fromBale = craft(h, 1, 1, new ItemStack(bale));
        h.assertTrue(fromBale.is(planks) && fromBale.getCount() == 4, "a bale made " + fromBale + ", not four planks");
        var smelt = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(bale)), level);
        h.assertTrue(smelt.isPresent() && smelt.get().value().getResultItem(level.registryAccess()).is(Items.CHARCOAL), "a bale does not smelt into charcoal");
        h.assertTrue(new ItemStack(bale).getBurnTime(RecipeType.SMELTING) > 0, "a bale is no fuel");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chorus_litter")
    public static void pithMakesPlanksAndPlanksWorkInVanillaRecipes(GameTestHelper h) {
        ItemStack fromLog = craft(h, 1, 1, new ItemStack(ModChorusWood.CHORUS_PITH_ITEM.get()));
        h.assertTrue(fromLog.is(ModChorusWood.CHORUS_PLANKS_ITEM.get()) && fromLog.getCount() == 4, "Pith made " + fromLog);
        h.assertTrue(craft(h, 1, 1, new ItemStack(ModChorusWood.STRIPPED_CHORUS_PITH_ITEM.get())).is(ModChorusWood.CHORUS_PLANKS_ITEM.get()), "stripped Pith makes no planks");
        ItemStack p = new ItemStack(ModChorusWood.CHORUS_PLANKS_ITEM.get());
        h.assertTrue(craft(h, 1, 2, p, p).is(Items.STICK), "Chorus Planks make no sticks");
        h.assertTrue(craft(h, 2, 2, p, p, p, p).is(Items.CRAFTING_TABLE), "Chorus Planks make no crafting table");
        h.assertTrue(craft(h, 3, 3, p, p, p, p, ItemStack.EMPTY, p, p, p, p).is(Items.CHEST), "Chorus Planks make no chest");
        h.assertTrue(craft(h, 2, 3, p, p, p, p, p, p).is(ModChorusWood.CHORUS_DOOR_ITEM.get()), "Chorus Planks make no door");
        // The tags that make it wood everywhere else: logs that burn into charcoal, planks, and the wooden families.
        h.assertTrue(ModChorusWood.CHORUS_PITH.get().defaultBlockState().is(BlockTags.LOGS_THAT_BURN), "Pith is not a log that burns");
        h.assertTrue(ModChorusWood.CHORUS_PLANKS.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "Chorus Planks are not axe-mined");
        h.assertTrue(ModChorusWood.CHORUS_BALE.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "the bale is not axe-mined");
        h.assertTrue(new ItemStack(ModChorusWood.CHORUS_SLAB_ITEM.get()).is(ItemTags.WOODEN_SLABS) && new ItemStack(ModChorusWood.CHORUS_FENCE_GATE_ITEM.get()).is(ItemTags.FENCE_GATES)
                && new ItemStack(ModChorusWood.CHORUS_BUTTON_ITEM.get()).is(ItemTags.WOODEN_BUTTONS), "the wood set is missing its wooden tags");
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, int w, int ht, ItemStack... items) {
        var level = h.getLevel();
        var in = CraftingInput.of(w, ht, List.of(items));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level).map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
