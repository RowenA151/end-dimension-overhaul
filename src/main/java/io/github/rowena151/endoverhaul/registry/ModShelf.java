package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.shelf.CrystalShelfFeature;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import io.github.rowena151.endoverhaul.shelf.ShelfCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.ShelfCrystalBudBlock;
import io.github.rowena151.endoverhaul.shelf.SuspendedEndStoneBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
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

/** The Crystal Shelf (docs/11): an outer-Wastes biome of crystal spires with low-gravity pockets around Drift Crystals. */
public final class ModShelf {
    private ModShelf() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<ShelfCrystalBlock> SHELF_CRYSTAL = BLOCKS.register("shelf_crystal",
            () -> new ShelfCrystalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5F, 6.0F)
                    .sound(SoundType.AMETHYST).lightLevel(ShelfCrystalBlock::light).requiresCorrectToolForDrops()));
    /** The heart of a low-gravity pocket: the field is a sphere around it, saved with its chunk as a point of interest. */
    public static final DeferredBlock<DriftCrystalBlock> DRIFT_CRYSTAL = BLOCKS.register("drift_crystal",
            () -> new DriftCrystalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5F, 6.0F)
                    .sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 10).noOcclusion().requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));

    private static BlockBehaviour.Properties bud(int light, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).forceSolidOn().noOcclusion().strength(1.5F)
                .sound(sound).lightLevel(s -> light).pushReaction(PushReaction.DESTROY);
    }

    /** Shelf Crystal Buds: grow one stage at a time inside a natural Drift field, cluster last. */
    public static final DeferredBlock<ShelfCrystalBudBlock> SHELF_CRYSTAL_CLUSTER = BLOCKS.register("shelf_crystal_cluster",
            () -> new ShelfCrystalBudBlock(7.0F, 3.0F, null, bud(5, SoundType.AMETHYST_CLUSTER)));
    public static final DeferredBlock<ShelfCrystalBudBlock> LARGE_SHELF_CRYSTAL_BUD = BLOCKS.register("large_shelf_crystal_bud",
            () -> new ShelfCrystalBudBlock(5.0F, 3.0F, SHELF_CRYSTAL_CLUSTER, bud(4, SoundType.LARGE_AMETHYST_BUD)));
    public static final DeferredBlock<ShelfCrystalBudBlock> MEDIUM_SHELF_CRYSTAL_BUD = BLOCKS.register("medium_shelf_crystal_bud",
            () -> new ShelfCrystalBudBlock(4.0F, 3.0F, LARGE_SHELF_CRYSTAL_BUD, bud(2, SoundType.MEDIUM_AMETHYST_BUD)));
    public static final DeferredBlock<ShelfCrystalBudBlock> SMALL_SHELF_CRYSTAL_BUD = BLOCKS.register("small_shelf_crystal_bud",
            () -> new ShelfCrystalBudBlock(3.0F, 4.0F, MEDIUM_SHELF_CRYSTAL_BUD, bud(1, SoundType.SMALL_AMETHYST_BUD)));
    /** Suspended End Stone: stays put inside a natural Drift field, falls like sand elsewhere. */
    public static final DeferredBlock<SuspendedEndStoneBlock> SUSPENDED_END_STONE = BLOCKS.register("suspended_end_stone",
            () -> new SuspendedEndStoneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(3.0F, 9.0F)
                    .requiresCorrectToolForDrops().lightLevel(s -> 2)));

    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    /** A Drift Crystal's XP store (a placed one holds its field on it outside a Heart's zone). */
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity>> DRIFT_CRYSTAL_BE =
            BLOCK_ENTITIES.register("drift_crystal", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity::new, DRIFT_CRYSTAL.get()).build(null));

    public static final DeferredItem<BlockItem> SHELF_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem(SHELF_CRYSTAL);
    public static final DeferredItem<BlockItem> SMALL_SHELF_CRYSTAL_BUD_ITEM = ITEMS.registerSimpleBlockItem(SMALL_SHELF_CRYSTAL_BUD);
    public static final DeferredItem<BlockItem> MEDIUM_SHELF_CRYSTAL_BUD_ITEM = ITEMS.registerSimpleBlockItem(MEDIUM_SHELF_CRYSTAL_BUD);
    public static final DeferredItem<BlockItem> LARGE_SHELF_CRYSTAL_BUD_ITEM = ITEMS.registerSimpleBlockItem(LARGE_SHELF_CRYSTAL_BUD);
    public static final DeferredItem<BlockItem> SHELF_CRYSTAL_CLUSTER_ITEM = ITEMS.registerSimpleBlockItem(SHELF_CRYSTAL_CLUSTER);
    public static final DeferredItem<BlockItem> SUSPENDED_END_STONE_ITEM = ITEMS.registerSimpleBlockItem(SUSPENDED_END_STONE);
    public static final DeferredItem<BlockItem> DRIFT_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem(DRIFT_CRYSTAL);

    public static final ResourceKey<PoiType> DRIFT_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.id("drift_crystal"));
    public static final DeferredHolder<PoiType, PoiType> DRIFT_POI_TYPE = POI_TYPES.register("drift_crystal",
            () -> new PoiType(ImmutableSet.copyOf(DRIFT_CRYSTAL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CRYSTAL_SHELF_FEATURE = FEATURES.register("crystal_shelf", CrystalShelfFeature::new);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CRYSTAL_CATHEDRAL_FEATURE = FEATURES.register("crystal_cathedral", io.github.rowena151.endoverhaul.shelf.CrystalCathedralFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        POI_TYPES.register(bus);
        BLOCK_ENTITIES.register(bus);
        DriftFields.register(bus);
    }
}
