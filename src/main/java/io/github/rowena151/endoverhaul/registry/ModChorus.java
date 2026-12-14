package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFeature;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusPlantBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Stabilised Chorus (placed features): its stem, its flower and the world-gen plant. */
public final class ModChorus {
    private ModChorus() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    public static final DeferredBlock<StabilisedChorusPlantBlock> STABILISED_CHORUS_PLANT = BLOCKS.register("stabilised_chorus_plant",
            () -> new StabilisedChorusPlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHORUS_PLANT).mapColor(MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<StabilisedChorusFlowerBlock> STABILISED_CHORUS_FLOWER = BLOCKS.register("stabilised_chorus_flower",
            () -> new StabilisedChorusFlowerBlock(STABILISED_CHORUS_PLANT.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.CHORUS_FLOWER).mapColor(MapColor.COLOR_LIGHT_BLUE)));

    public static final DeferredItem<BlockItem> STABILISED_CHORUS_PLANT_ITEM = ITEMS.registerSimpleBlockItem(STABILISED_CHORUS_PLANT);
    public static final DeferredItem<BlockItem> STABILISED_CHORUS_FLOWER_ITEM = ITEMS.registerSimpleBlockItem(STABILISED_CHORUS_FLOWER);

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> STABILISED_CHORUS_FEATURE =
            FEATURES.register("stabilised_chorus", StabilisedChorusFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        NeoForge.EVENT_BUS.addListener(StabilisedChorusFlowerBlock::onCropGrow);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
                e.accept(STABILISED_CHORUS_PLANT_ITEM.get());
                e.accept(STABILISED_CHORUS_FLOWER_ITEM.get());
            }
        });
    }
}
