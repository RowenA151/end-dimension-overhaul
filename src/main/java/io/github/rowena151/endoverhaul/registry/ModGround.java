package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.bloom.GroveFloorBlock;
import io.github.rowena151.endoverhaul.ground.GroveSoilBlock;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The End's ground blocks (ecosystem, Chorus Grove; Rowen 2026-12-16): the Grove's soils (Chorus Loam, Pebbled Loam,
 * Crusted End Stone), Void Slate and its stone set, Scorched End Stone and its bricks, and the Breath Moss Carpet.
 * Breath Moss itself stays in {@link ModBloom} (its id is older than this set).
 */
public final class ModGround {
    private ModGround() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    /** What Breath Moss spreads onto: End Stone and the Grove's soils. */
    public static final TagKey<Block> BREATH_MOSS_REPLACEABLE = TagKey.create(Registries.BLOCK, EndOverhaul.id("breath_moss_replaceable"));
    /** End Stone and the Grove's soils: ground the Grove's world gen treats as End Stone. */
    public static final TagKey<Block> END_GROUND = TagKey.create(Registries.BLOCK, EndOverhaul.id("end_ground"));

    /** Natural ground a Chain Post stands on: End Stone, the Grove's soils, Breath Moss, or the scorched rings round a perch. */
    public static boolean postGround(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(END_GROUND) || s.is(SCORCHED_END_STONE.get()) || s.is(ModBloom.BREATH_MOSS.get());
    }

    /** Every block item of this set, in creative-tab order. */
    public static final List<DeferredItem<BlockItem>> ALL = new ArrayList<>();

    private static <B extends Block> DeferredBlock<B> block(String id, Supplier<B> make) {
        DeferredBlock<B> b = BLOCKS.register(id, make);
        ALL.add(ITEMS.register(id, () -> new TooltipBlockItem(b.get(), new Item.Properties())));
        return b;
    }

    // ---- the Grove's soils
    public static final DeferredBlock<GroveSoilBlock> CHORUS_LOAM = block("chorus_loam", () -> new GroveSoilBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.6F).sound(ModSounds.CHORUS_LOAM)));
    public static final DeferredBlock<GroveSoilBlock> PEBBLED_LOAM = block("pebbled_loam", () -> new GroveSoilBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.8F).sound(ModSounds.CHORUS_LOAM)));
    public static final DeferredBlock<GroveSoilBlock> CRUSTED_END_STONE = block("crusted_end_stone", () -> new GroveSoilBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.SAND).strength(1.5F, 9.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    // ---- Breath Moss Carpet (2 Breath Moss -> 3)
    public static final DeferredBlock<GroveFloorBlock> BREATH_MOSS_CARPET = block("breath_moss_carpet",
            () -> new GroveFloorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.1F).noOcclusion()
                    .sound(SoundType.MOSS_CARPET).pushReaction(PushReaction.DESTROY)
                    .lightLevel(s -> io.github.rowena151.endoverhaul.config.EndOverhaulConfig.breathMossLight()),
                    Block.box(0, 0, 0, 16, 1, 16), null));

    // ---- Void Slate, the End's deepslate
    private static BlockBehaviour.Properties slate(Block like) {
        // Deepslate's sounds, pitched down (T19): raw and cobbled, polished, bricks and tiles each keep their own.
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(like).getPath();
        SoundType sound = id.startsWith("polished") ? ModSounds.POLISHED_VOID_SLATE : id.startsWith("deepslate_brick") ? ModSounds.VOID_SLATE_BRICKS
                : id.startsWith("deepslate_tile") ? ModSounds.VOID_SLATE_TILES : ModSounds.VOID_SLATE;
        return BlockBehaviour.Properties.ofFullCopy(like).mapColor(MapColor.COLOR_BLACK).sound(sound);
    }

    public static final DeferredBlock<RotatedPillarBlock> VOID_SLATE = block("void_slate", () -> new RotatedPillarBlock(slate(Blocks.DEEPSLATE)));
    public static final DeferredBlock<Block> COBBLED_VOID_SLATE = block("cobbled_void_slate", () -> new Block(slate(Blocks.COBBLED_DEEPSLATE)));
    public static final DeferredBlock<StairBlock> COBBLED_VOID_SLATE_STAIRS = block("cobbled_void_slate_stairs",
            () -> new StairBlock(COBBLED_VOID_SLATE.get().defaultBlockState(), slate(Blocks.COBBLED_DEEPSLATE_STAIRS)));
    public static final DeferredBlock<SlabBlock> COBBLED_VOID_SLATE_SLAB = block("cobbled_void_slate_slab", () -> new SlabBlock(slate(Blocks.COBBLED_DEEPSLATE_SLAB)));
    public static final DeferredBlock<WallBlock> COBBLED_VOID_SLATE_WALL = block("cobbled_void_slate_wall", () -> new WallBlock(slate(Blocks.COBBLED_DEEPSLATE_WALL)));
    public static final DeferredBlock<Block> POLISHED_VOID_SLATE = block("polished_void_slate", () -> new Block(slate(Blocks.POLISHED_DEEPSLATE)));
    public static final DeferredBlock<StairBlock> POLISHED_VOID_SLATE_STAIRS = block("polished_void_slate_stairs",
            () -> new StairBlock(POLISHED_VOID_SLATE.get().defaultBlockState(), slate(Blocks.POLISHED_DEEPSLATE_STAIRS)));
    public static final DeferredBlock<SlabBlock> POLISHED_VOID_SLATE_SLAB = block("polished_void_slate_slab", () -> new SlabBlock(slate(Blocks.POLISHED_DEEPSLATE_SLAB)));
    public static final DeferredBlock<WallBlock> POLISHED_VOID_SLATE_WALL = block("polished_void_slate_wall", () -> new WallBlock(slate(Blocks.POLISHED_DEEPSLATE_WALL)));
    public static final DeferredBlock<Block> VOID_SLATE_BRICKS = block("void_slate_bricks", () -> new Block(slate(Blocks.DEEPSLATE_BRICKS)));
    public static final DeferredBlock<StairBlock> VOID_SLATE_BRICK_STAIRS = block("void_slate_brick_stairs",
            () -> new StairBlock(VOID_SLATE_BRICKS.get().defaultBlockState(), slate(Blocks.DEEPSLATE_BRICK_STAIRS)));
    public static final DeferredBlock<SlabBlock> VOID_SLATE_BRICK_SLAB = block("void_slate_brick_slab", () -> new SlabBlock(slate(Blocks.DEEPSLATE_BRICK_SLAB)));
    public static final DeferredBlock<WallBlock> VOID_SLATE_BRICK_WALL = block("void_slate_brick_wall", () -> new WallBlock(slate(Blocks.DEEPSLATE_BRICK_WALL)));
    public static final DeferredBlock<Block> VOID_SLATE_TILES = block("void_slate_tiles", () -> new Block(slate(Blocks.DEEPSLATE_TILES)));
    public static final DeferredBlock<StairBlock> VOID_SLATE_TILE_STAIRS = block("void_slate_tile_stairs",
            () -> new StairBlock(VOID_SLATE_TILES.get().defaultBlockState(), slate(Blocks.DEEPSLATE_TILE_STAIRS)));
    public static final DeferredBlock<SlabBlock> VOID_SLATE_TILE_SLAB = block("void_slate_tile_slab", () -> new SlabBlock(slate(Blocks.DEEPSLATE_TILE_SLAB)));
    public static final DeferredBlock<WallBlock> VOID_SLATE_TILE_WALL = block("void_slate_tile_wall", () -> new WallBlock(slate(Blocks.DEEPSLATE_TILE_WALL)));

    // ---- Scorched End Stone: End Stone blackened by dragon fire
    private static BlockBehaviour.Properties scorched(Block like) {
        return BlockBehaviour.Properties.ofFullCopy(like).mapColor(MapColor.COLOR_BLACK).sound(ModSounds.SCORCHED_END_STONE);
    }

    public static final DeferredBlock<Block> SCORCHED_END_STONE = block("scorched_end_stone", () -> new Block(scorched(Blocks.END_STONE)));
    public static final DeferredBlock<Block> SCORCHED_END_STONE_BRICKS = block("scorched_end_stone_bricks", () -> new Block(scorched(Blocks.END_STONE_BRICKS)));
    public static final DeferredBlock<StairBlock> SCORCHED_END_STONE_BRICK_STAIRS = block("scorched_end_stone_brick_stairs",
            () -> new StairBlock(SCORCHED_END_STONE_BRICKS.get().defaultBlockState(), scorched(Blocks.END_STONE_BRICK_STAIRS)));
    public static final DeferredBlock<SlabBlock> SCORCHED_END_STONE_BRICK_SLAB = block("scorched_end_stone_brick_slab",
            () -> new SlabBlock(scorched(Blocks.END_STONE_BRICK_SLAB)));
    public static final DeferredBlock<WallBlock> SCORCHED_END_STONE_BRICK_WALL = block("scorched_end_stone_brick_wall",
            () -> new WallBlock(scorched(Blocks.END_STONE_BRICK_WALL)));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> VOID_SLATE_FEATURE =
            FEATURES.register("void_slate", io.github.rowena151.endoverhaul.ground.VoidSlateFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        io.github.rowena151.endoverhaul.ground.Scorching.register();
    }
}
