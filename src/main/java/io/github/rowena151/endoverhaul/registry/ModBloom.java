package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.bloom.BreathbloomFeature;
import io.github.rowena151.endoverhaul.bloom.Breathblooms;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Breathbloom (ecosystem v2, Chorus Grove): the block, its item, its point of interest and its world-gen patch. */
public final class ModBloom {
    private ModBloom() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.MODID);

    /** What a bloom roots in: End Stone and Worn End Stone. */
    public static final TagKey<Block> BREATHBLOOM_SOIL = TagKey.create(Registries.BLOCK, EndOverhaul.id("breathbloom_soil"));

    public static final DeferredBlock<BreathbloomBlock> BREATHBLOOM = BLOCKS.register("breathbloom",
            () -> new BreathbloomBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission().instabreak().noOcclusion()
                    .sound(SoundType.SPORE_BLOSSOM).pushReaction(PushReaction.DESTROY).randomTicks()
                    .lightLevel(s -> s.getValue(BreathbloomBlock.OPEN) ? io.github.rowena151.endoverhaul.config.EndOverhaulConfig.bloomLight() : 0)));
    public static final DeferredItem<BlockItem> BREATHBLOOM_ITEM = ITEMS.register("breathbloom",
            () -> new TooltipBlockItem(BREATHBLOOM.get(), new Item.Properties()));

    public static final ResourceKey<PoiType> BREATHBLOOM_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.id("breathbloom"));
    public static final DeferredHolder<PoiType, PoiType> BREATHBLOOM_POI_TYPE = POI_TYPES.register("breathbloom",
            () -> new PoiType(ImmutableSet.copyOf(BREATHBLOOM.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> BREATHBLOOM_FEATURE = FEATURES.register("breathbloom", BreathbloomFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        POI_TYPES.register(bus);
        NeoForge.EVENT_BUS.addListener(Breathblooms::onLevelTick);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) e.accept(BREATHBLOOM_ITEM.get());
        });
    }
}
