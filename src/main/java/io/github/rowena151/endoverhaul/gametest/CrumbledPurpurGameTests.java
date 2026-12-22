package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityDecayProcessor;
import io.github.rowena151.endoverhaul.city.FirstGrowth;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Playtest: Crumbled Purpur has the purpur family's shapes (stairs, slab, pillar), and a decaying city wears into them. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CrumbledPurpurGameTests {
    private CrumbledPurpurGameTests() {}

    private static ItemStack craft(GameTestHelper h, int w, int ht, ItemStack... grid) {
        var in = CraftingInput.of(w, ht, List.of(grid));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel())
                .map(r -> r.value().assemble(in, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty")
    public static void crumbledPurpurCraftsCutsAndDropsLikePurpur(GameTestHelper h) {
        var level = h.getLevel();
        ItemStack c = new ItemStack(ModItems.CRUMBLED_PURPUR.get()), e = ItemStack.EMPTY, slab = new ItemStack(ModItems.CRUMBLED_PURPUR_SLAB.get());
        ItemStack slabs = craft(h, 3, 1, c, c, c);
        h.assertTrue(slabs.is(ModItems.CRUMBLED_PURPUR_SLAB.get()) && slabs.getCount() == 6, "three Crumbled Purpur made " + slabs);
        ItemStack stairs = craft(h, 3, 3, c, e, e, c, c, e, c, c, c);
        h.assertTrue(stairs.is(ModItems.CRUMBLED_PURPUR_STAIRS.get()) && stairs.getCount() == 4, "six Crumbled Purpur in a stair made " + stairs);
        ItemStack pillar = craft(h, 1, 2, slab, slab);
        h.assertTrue(pillar.is(ModItems.CRUMBLED_PURPUR_PILLAR.get()) && pillar.getCount() == 1, "two Crumbled Purpur Slabs made " + pillar);
        // The stonecutter offers all three, the slab two at a time.
        var in = new SingleRecipeInput(c);
        List<ItemStack> cut = new ArrayList<>();
        for (var r : level.getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, in, level)) cut.add(r.value().assemble(in, level.registryAccess()));
        for (Item want : new Item[] {ModItems.CRUMBLED_PURPUR_SLAB.get(), ModItems.CRUMBLED_PURPUR_STAIRS.get(), ModItems.CRUMBLED_PURPUR_PILLAR.get()})
            h.assertTrue(cut.stream().anyMatch(s -> s.is(want) && s.getCount() == (want == ModItems.CRUMBLED_PURPUR_SLAB.get() ? 2 : 1)), "the stonecutter makes no " + want + ": " + cut);
        // Each drops itself to a pickaxe (a double slab, two), and nothing to a bare hand.
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        ItemStack pick = new ItemStack(Items.WOODEN_PICKAXE);
        BlockState doubled = ModCities.CRUMBLED_PURPUR_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
        for (BlockState s : new BlockState[] {doubled, ModCities.CRUMBLED_PURPUR_STAIRS.get().defaultBlockState(), ModCities.CRUMBLED_PURPUR_PILLAR.get().defaultBlockState()}) {
            List<ItemStack> drops = Block.getDrops(s, level, at, null, null, pick);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(s.getBlock().asItem()) && drops.get(0).getCount() == (s == doubled ? 2 : 1), s + " dropped " + drops);
            h.assertTrue(s.is(BlockTags.MINEABLE_WITH_PICKAXE) && s.requiresCorrectToolForDrops(), s + " is not a pickaxe's block");
        }
        h.assertTrue(ModCities.CRUMBLED_PURPUR_SLAB.get().defaultBlockState().is(BlockTags.SLABS) && ModCities.CRUMBLED_PURPUR_STAIRS.get().defaultBlockState().is(BlockTags.STAIRS),
                "the slab and stairs are not tagged as such");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aDecayingCityWearsStairsSlabsAndPillarsIntoTheirCrumbledShapes(GameTestHelper h) {
        // Everything crumbles, no holes, no First growth: each purpur shape becomes its crumbled twin, facing as it did.
        var p = new CityDecayProcessor(42L, 1f, 0f, 0f, 0f, 0f, 0f, false, 0f);
        var settings = new StructurePlaceSettings();
        BlockPos at = new BlockPos(3, 70, 3);
        BlockState stair = Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.TOP);
        BlockState slab = Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState pillar = Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState s = out(h, p, settings, at, stair);
        h.assertTrue(s.is(ModCities.CRUMBLED_PURPUR_STAIRS.get()) && s.getValue(StairBlock.FACING) == Direction.EAST && s.getValue(StairBlock.HALF) == Half.TOP, "a purpur stair crumbled into " + s);
        s = out(h, p, settings, at, slab);
        h.assertTrue(s.is(ModCities.CRUMBLED_PURPUR_SLAB.get()) && s.getValue(SlabBlock.TYPE) == SlabType.TOP, "a purpur slab crumbled into " + s);
        s = out(h, p, settings, at, pillar);
        h.assertTrue(s.is(ModCities.CRUMBLED_PURPUR_PILLAR.get()) && s.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "a purpur pillar crumbled into " + s);
        s = out(h, p, settings, at, Blocks.PURPUR_BLOCK.defaultBlockState());
        h.assertTrue(s.is(ModCities.CRUMBLED_PURPUR.get()), "a purpur block crumbled into " + s);
        // Nothing crumbles at crumble 0.
        var whole = new CityDecayProcessor(42L, 0f, 0f, 0f, 0f, 0f, 0f, false, 0f);
        h.assertTrue(out(h, whole, settings, at, stair) == stair, "a stair crumbled in a city that does not decay");
        // The First build over the crumbled shapes as they do over purpur's.
        BlockState grown = FirstGrowth.over(ModCities.CRUMBLED_PURPUR_STAIRS.get().withPropertiesOf(stair), 42L, 0, 0, 0, 0.3, 0.05);
        h.assertTrue(grown != null && grown.is(Blocks.END_STONE_BRICK_STAIRS) && grown.getValue(StairBlock.FACING) == Direction.EAST, "crumbled stairs grown over became " + grown);
        h.assertTrue(FirstGrowth.over(ModCities.CRUMBLED_PURPUR_PILLAR.get().defaultBlockState(), 42L, 0, 0, 0, 0.3, 0.05) != null, "a crumbled pillar isn't grown over");
        for (BlockState c : new BlockState[] {ModCities.CRUMBLED_PURPUR_STAIRS.get().defaultBlockState(), ModCities.CRUMBLED_PURPUR_SLAB.get().defaultBlockState(),
                ModCities.CRUMBLED_PURPUR_PILLAR.get().defaultBlockState(), ModCities.CRUMBLED_PURPUR.get().defaultBlockState()})
            h.assertTrue(ModCities.isCrumbled(c), c + " does not count as crumbled");
        h.succeed();
    }

    /** Rowen 2026-12-22: no Overworld ladders in End Cities, in either state. */
    @GameTest(template = "empty")
    public static void cityLaddersAreChorusLadders(GameTestHelper h) {
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.WEST);
        for (boolean living : new boolean[] {true, false}) {
            BlockState s = out(h, new CityDecayProcessor(42L, 0f, 0f, 0f, 0f, 0f, 0f, living, 0f), new StructurePlaceSettings(), new BlockPos(3, 70, 3), ladder);
            h.assertTrue(s.is(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_LADDER.get()) && s.getValue(net.minecraft.world.level.block.LadderBlock.FACING) == Direction.WEST,
                    "a city's ladder became " + s);
        }
        h.succeed();
    }

    private static BlockState out(GameTestHelper h, CityDecayProcessor p, StructurePlaceSettings settings, BlockPos at, BlockState in) {
        var info = new StructureBlockInfo(at, in, null);
        return p.processBlock(h.getLevel(), BlockPos.ZERO, BlockPos.ZERO, info, info, settings).state();
    }
}
