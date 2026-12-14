package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.shelf.CrystalShelfFeature;
import io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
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

    public static final DeferredBlock<TooltipBlock> SHELF_CRYSTAL = BLOCKS.register("shelf_crystal",
            () -> new TooltipBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5F, 6.0F)
                    .sound(SoundType.AMETHYST).lightLevel(s -> 4).requiresCorrectToolForDrops()));
    /** The heart of a low-gravity pocket: the field is a sphere around it, saved with its chunk as a point of interest. */
    public static final DeferredBlock<DriftCrystalBlock> DRIFT_CRYSTAL = BLOCKS.register("drift_crystal",
            () -> new DriftCrystalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5F, 6.0F)
                    .sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 10).noOcclusion().requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));

    public static final DeferredItem<BlockItem> SHELF_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem(SHELF_CRYSTAL);
    public static final DeferredItem<BlockItem> DRIFT_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem(DRIFT_CRYSTAL);

    public static final ResourceKey<PoiType> DRIFT_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.id("drift_crystal"));
    public static final DeferredHolder<PoiType, PoiType> DRIFT_POI_TYPE = POI_TYPES.register("drift_crystal",
            () -> new PoiType(ImmutableSet.of(DRIFT_CRYSTAL.get().defaultBlockState().setValue(DriftCrystalBlock.NATURAL, true)), 0, 1));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CRYSTAL_SHELF_FEATURE = FEATURES.register("crystal_shelf", CrystalShelfFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        POI_TYPES.register(bus);
        DriftFields.register();
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
                e.accept(SHELF_CRYSTAL_ITEM.get());
                e.accept(DRIFT_CRYSTAL_ITEM.get());
            }
        });
    }
}
