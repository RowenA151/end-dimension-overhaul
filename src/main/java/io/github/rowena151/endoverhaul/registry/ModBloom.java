package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.bloom.BreathbloomFeature;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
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

    /** What a bloom or a Grove Sprout roots in: Breath Moss only (Rowen, 2026-12-16). */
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

    // The living domain's floor: Breath Moss and Grove Sprouts, and the lushness that thins grove flora to the edge.
    public static final DeferredRegister<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>> PLACEMENT_MODIFIERS =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>,
            net.minecraft.world.level.levelgen.placement.PlacementModifierType<io.github.rowena151.endoverhaul.bloom.DomainLushnessFilter>> DOMAIN_LUSHNESS =
            PLACEMENT_MODIFIERS.register("domain_lushness", () -> () -> io.github.rowena151.endoverhaul.bloom.DomainLushnessFilter.CODEC);
    /** T13: no chorus in a perch's nest or under the Eyrie Spire. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>,
            net.minecraft.world.level.levelgen.placement.PlacementModifierType<io.github.rowena151.endoverhaul.worldgen.EyrieClearFilter>> EYRIE_CLEAR =
            PLACEMENT_MODIFIERS.register("eyrie_clear", () -> () -> io.github.rowena151.endoverhaul.worldgen.EyrieClearFilter.CODEC);
    /** Nothing on a First well: the Margin's chorus and floating islets stay off it. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>,
            net.minecraft.world.level.levelgen.placement.PlacementModifierType<io.github.rowena151.endoverhaul.worldgen.WellClearFilter>> WELL_CLEAR =
            PLACEMENT_MODIFIERS.register("well_clear", () -> () -> io.github.rowena151.endoverhaul.worldgen.WellClearFilter.CODEC);
    /** No geode in a cave biome's room or way in. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>,
            net.minecraft.world.level.levelgen.placement.PlacementModifierType<io.github.rowena151.endoverhaul.worldgen.CaveClearFilter>> CAVE_CLEAR =
            PLACEMENT_MODIFIERS.register("cave_clear", () -> () -> io.github.rowena151.endoverhaul.worldgen.CaveClearFilter.CODEC);
    /** The biome filter for a feature that finds its own height: asked at the ground, not at the world's floor. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>,
            net.minecraft.world.level.levelgen.placement.PlacementModifierType<io.github.rowena151.endoverhaul.worldgen.SurfaceBiomeFilter>> SURFACE_BIOME =
            PLACEMENT_MODIFIERS.register("surface_biome", () -> () -> io.github.rowena151.endoverhaul.worldgen.SurfaceBiomeFilter.CODEC);
    /** Breath Moss: a full block of glowing moss, the only ground blooms and sprouts root in (see BreathMossBlock). */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.ground.BreathMossBlock> BREATH_MOSS = BLOCKS.register("breath_moss",
            () -> new io.github.rowena151.endoverhaul.ground.BreathMossBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.1F)
                    .sound(SoundType.MOSS).pushReaction(PushReaction.DESTROY)
                    .lightLevel(s -> io.github.rowena151.endoverhaul.config.EndOverhaulConfig.breathMossLight())));
    public static final DeferredItem<BlockItem> BREATH_MOSS_ITEM = ITEMS.register("breath_moss",
            () -> new TooltipBlockItem(BREATH_MOSS.get(), new Item.Properties()));
    /** The plain Grove Sprout (T7: each chorus type has its own; see ModChorus). */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.chorus.GroveSproutBlock> GROVE_SPROUT = BLOCKS.register("grove_sprout",
            () -> new io.github.rowena151.endoverhaul.chorus.GroveSproutBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).noCollission()
                    .instabreak().noOcclusion().replaceable().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY),
                    net.minecraft.world.level.block.Block.box(3, 0, 3, 13, 10, 13), BREATHBLOOM_SOIL,
                    () -> io.github.rowena151.endoverhaul.chorus.ChorusType.PLAIN));
    public static final DeferredItem<BlockItem> GROVE_SPROUT_ITEM = ITEMS.register("grove_sprout",
            () -> new TooltipBlockItem(GROVE_SPROUT.get(), new Item.Properties()));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> GROVE_COVER_FEATURE =
            FEATURES.register("grove_cover", io.github.rowena151.endoverhaul.bloom.GroveCoverFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        POI_TYPES.register(bus);
        PLACEMENT_MODIFIERS.register(bus);
    }
}
